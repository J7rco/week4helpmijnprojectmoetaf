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





@Service
public class TestService {

    public static final String ID_KOLOM = "persoon_id";
    public static final String PERSOON_RELATIE = "public_persoon";

    @Autowired
    ControllerService controllerService;

    public final MediaType APPLICATION_JSON_UTF8 = new MediaType(MediaType.APPLICATION_JSON.getType(), MediaType.APPLICATION_JSON.getSubtype(), StandardCharsets.UTF_8);
    private static final ObjectMapper MAPPER = new ObjectMapper();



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


    public JSONObject getPatient(MockMvc mvc, int patientId) throws Exception {
        String result = mvc.perform(get("/patient/get/" + patientId))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        JsonNode patient = firstValue(result);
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


    public boolean deletePatient(int patientId, MockMvc mvc) throws Exception {
        String result = mvc.perform(delete("/patient/delete/" + patientId))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return isDeleted(result) && deletePersoon(patientId, mvc);
    }







    public int readId(String hasuraResponse) throws Exception {
        JsonNode result = firstValue(hasuraResponse);
        if (result.has("returning")) {
            result = result.get("returning").get(0);
        }
        JsonNode id = result.get(ID_KOLOM);
        if (id == null) {
            throw new IllegalStateException("Geen " + ID_KOLOM + " gevonden in het antwoord van Hasura: " + hasuraResponse);
        }
        return id.asInt();
    }


    public List<Integer> readIds(String hasuraResponse) throws Exception {
        List<Integer> ids = new ArrayList<>();
        for (JsonNode rij : firstValue(hasuraResponse)) {
            ids.add(rij.path(ID_KOLOM).asInt());
        }
        return ids;
    }


    public boolean isDeleted(String hasuraResponse) throws Exception {
        JsonNode result = firstValue(hasuraResponse);
        if (result.has("affected_rows")) {
            return result.get("affected_rows").asInt() >= 1;
        }
        return !result.isNull();
    }

    private JsonNode firstValue(String hasuraResponse) throws Exception {
        return MAPPER.readTree(hasuraResponse).elements().next();
    }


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