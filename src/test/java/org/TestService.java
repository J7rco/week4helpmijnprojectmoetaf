package org;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.examples.startcode_v2.DataExtractionParameterLists;
import org.examples.startcode_v2.services.ControllerService;
import org.json.JSONException;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Hulpmethodes voor de controllertests, overgenomen uit Mental_health_dagboekje en aangepast aan dit project.
 * Door @Service maakt Spring deze klasse aan, zodat je hem in een test met @Autowired kunt gebruiken.
 */
@Service
public class TestService {
    // Namen uit jullie database. Heten ze in de antwoorden van jullie Hasura anders, pas ze dan alleen hier aan.
    public static final String ID_KOLOM = "persoon_id";             // in Mental_health_dagboekje: "persoonid"
    public static final String PERSOON_RELATIE = "public_persoon";  // in Mental_health_dagboekje: "persoonByPersoonid"

    @Autowired
    ControllerService controllerService;

    public final MediaType APPLICATION_JSON_UTF8 = new MediaType(MediaType.APPLICATION_JSON.getType(), MediaType.APPLICATION_JSON.getSubtype(), StandardCharsets.UTF_8);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    // Testpatiënt met de velden van persoon én patient.
    // extractDataFromMap haalt er per tabel de velden uit die in DataExtractionParameterLists staan.
    public final Map<String, Object> PATIENT = Map.ofEntries(
            Map.entry("achternaam", "achternaam2"),
            Map.entry("initialen", "A.B.C.D.E."),
            Map.entry("roepnaam", "roepnaam2"),
            Map.entry("titels", "titels1"),
            Map.entry("voornamen", "voornamen2"),
            Map.entry("voorvoegsels", "voorvoegsels2"),
            Map.entry("systeemrol", "pat"),
            Map.entry("geboortedatum", "2021-01-31"),
            Map.entry("iq", 100)
    );

    /** Maakt via POST /patient/insert een testpatiënt aan en geeft het nieuwe id terug. */
    public int createPatient(MockMvc mvc) throws Exception {
        JSONObject persoon = controllerService.extractPersoonDataFromMap(PATIENT);
        JSONObject patient = controllerService.extractDataFromMap(PATIENT, DataExtractionParameterLists.PATIENT_LIST);
        patient.put("persoon", persoon);
        String jsonInputString = flatten(patient).toString();

        String result = mvc.perform(post("/patient/insert").contentType(APPLICATION_JSON_UTF8).content(jsonInputString))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        int insertedPatientId = readId(result);
        if (insertedPatientId <= 0) {
            throw new IllegalStateException("Could not persist patient: " + result);
        }
        return insertedPatientId;
    }

    /** Haalt via GET /patient/get/{id} één patiënt op. Geeft null terug als die niet bestaat. */
    public JSONObject getPatient(MockMvc mvc, int patientId) throws Exception {
        String result = mvc.perform(get("/patient/get/" + patientId))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        JsonNode patient = firstValue(result);        // {"patient": [ {...} ]}  of  {"patient_by_pk": {...}}
        if (patient.isArray()) {
            patient = patient.isEmpty() ? null : patient.get(0);
        }
        return (patient == null || patient.isNull()) ? null : new JSONObject(patient.toString());
    }

    public boolean deletePersoon(int persoonId, MockMvc mvc) throws Exception {
        String result = mvc.perform(delete("/persoon/delete/" + persoonId))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return isDeleted(result);
    }

    /** Verwijdert eerst de patiënt en daarna de persoon die erbij hoort. */
    public boolean deletePatient(int patientId, MockMvc mvc) throws Exception {
        String result = mvc.perform(delete("/patient/delete/" + patientId))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return isDeleted(result) && deletePersoon(patientId, mvc);
    }

    // ---------- Antwoorden van Hasura uitlezen ----------
    // Hasura zet het resultaat altijd onder één sleutel, bijv. {"insert_patient": ...}.
    // Deze methodes werken voor beide manieren om een endpoint in Hasura te maken:
    // insert_patient / update_patient / delete_patient  én  insert_patient_one / ..._by_pk.

    /** Leest het id uit het antwoord op een insert of update. */
    public int readId(String hasuraResponse) throws Exception {
        JsonNode result = firstValue(hasuraResponse);
        if (result.has("returning")) {
            result = result.get("returning").get(0);   // {"insert_patient":{"returning":[{"persoon_id":5}]}}
        }
        JsonNode id = result.get(ID_KOLOM);             // {"insert_patient_one":{"persoon_id":5}}
        if (id == null) {
            throw new IllegalStateException("Geen " + ID_KOLOM + " gevonden in het antwoord van Hasura: " + hasuraResponse);
        }
        return id.asInt();
    }

    /** Leest alle id's uit een lijst, bijv. het antwoord van /patient/all. */
    public List<Integer> readIds(String hasuraResponse) throws Exception {
        List<Integer> ids = new ArrayList<>();
        for (JsonNode rij : firstValue(hasuraResponse)) {
            ids.add(rij.path(ID_KOLOM).asInt());
        }
        return ids;
    }

    /** Geeft true als het antwoord op een delete laat zien dat er echt iets verwijderd is. */
    public boolean isDeleted(String hasuraResponse) throws Exception {
        JsonNode result = firstValue(hasuraResponse);
        if (result.has("affected_rows")) {
            return result.get("affected_rows").asInt() >= 1;   // {"delete_patient":{"affected_rows":1}}
        }
        return !result.isNull();                                // {"delete_patient_by_pk":{"persoon_id":5}}
    }

    private JsonNode firstValue(String hasuraResponse) throws Exception {
        return MAPPER.readTree(hasuraResponse).elements().next();
    }

    /** Maakt van geneste JSON één platte laag: {"a":1,"persoon":{"b":2}} wordt {"a":1,"b":2}. */
    public JSONObject flatten(JSONObject input) throws JSONException {
        JSONObject result = new JSONObject();
        Iterator<String> keys = input.keys();

        while (keys.hasNext()) {
            String key = keys.next();
            Object value = input.get(key);

            if (value instanceof JSONObject nested) {
                JSONObject flat = flatten(nested);
                Iterator<String> nestedKeys = flat.keys();

                while (nestedKeys.hasNext()) {
                    String nestedKey = nestedKeys.next();
                    result.put(nestedKey, flat.get(nestedKey));
                }
            } else {
                result.put(key, value);
            }
        }

        return result;
    }
}