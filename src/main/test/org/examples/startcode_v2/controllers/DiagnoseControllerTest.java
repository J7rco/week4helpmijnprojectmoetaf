package org.examples.startcode_v2.controllers;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DiagnoseControllerTest {

    private static final String ID_VELD = "diagnose_id";

    @Autowired
    private MockMvc mvc;

    private final ObjectMapper mapper = new ObjectMapper();

    // ---------- Hulpmethodes ----------

    private JsonNode doeGet(String url) throws Exception {
        String body = mvc.perform(get(url))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return mapper.readTree(body);
    }

    private JsonNode haalResultaat(JsonNode antwoord) {
        assertTrue(antwoord.isObject(), "Antwoord is geen JSON-object: " + antwoord);
        assertTrue(antwoord.size() > 0, "Antwoord is leeg");
        return antwoord.elements().next();
    }

    private JsonNode eersteDiagnose(JsonNode resultaat) {
        if (resultaat == null || resultaat.isNull()) {
            return null;
        }
        if (resultaat.isArray()) {
            return resultaat.isEmpty() ? null : resultaat.get(0);
        }
        return resultaat;
    }

    private int haalBestaandePatientId() throws Exception {
        JsonNode patienten = haalResultaat(doeGet("/patient/all"));
        assertTrue(patienten.isArray() && !patienten.isEmpty(),
                "Er moet minstens één patiënt in de database staan");
        return patienten.get(0).get("persoon_id").asInt();
    }

    private int haalBestaandeZorgverlenerId(int fallbackPatientId) throws Exception {
        String body = mvc.perform(get("/zorgverlener/all"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        if (body != null && !body.isBlank() && !body.equals("FAIL")) {
            JsonNode root = mapper.readTree(body);
            if (root.isObject() && root.size() > 0) {
                JsonNode lijst = root.elements().next();
                if (lijst.isArray() && !lijst.isEmpty() && lijst.get(0).has("persoon_id")) {
                    return lijst.get(0).get("persoon_id").asInt();
                }
            }
        }
        return fallbackPatientId;
    }

    private int maakTestDiagnose(int patientId, int zorgverlenerId) throws Exception {
        JSONObject payload = new JSONObject();
        payload.put("diagnosenaam", "Depressieve stoornis");
        payload.put("diagnosedatum", "2026-01-15");
        payload.put("diagnosestatus", "Voorlopig");
        payload.put("aandoening_of_gesteldheid", "Aandoening");
        payload.put("is_complicatie", false);
        payload.put("nadere_specificatie_diagnosenaam", "Geen nadere specificatie");
        payload.put("wijze_van_vaststellen", "Anamnese");
        payload.put("toelichting", "Testdiagnose");
        payload.put("patient_id", patientId);
        payload.put("zorgverlener_id", zorgverlenerId);

        String body = mvc.perform(post("/diagnose/insert")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.toString()))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode res = haalResultaat(mapper.readTree(body));
        int id = res.path(ID_VELD).asInt();
        if (id == 0 && res.has("returning")) {
            id = res.get("returning").get(0).path(ID_VELD).asInt();
        }
        assertTrue(id > 0, "Geen geldig diagnose_id ontvangen na insert: " + body);
        return id;
    }

    private void verwijderDiagnoseOpId(int diagnoseId) throws Exception {
        mvc.perform(delete("/diagnose/delete/" + diagnoseId))
                .andExpect(status().isOk());
    }

    // ---------- Losse CRUD-tests ----------

    @Test
    void insertMaaktNieuweDiagnoseAan() throws Exception {
        int patientId = haalBestaandePatientId();
        int zorgverlenerId = haalBestaandeZorgverlenerId(patientId);
        int diagnoseId = maakTestDiagnose(patientId, zorgverlenerId);

        try {
            JsonNode diagnose = eersteDiagnose(haalResultaat(doeGet("/diagnose/get/" + diagnoseId)));
            assertNotNull(diagnose, "Nieuw aangemaakte diagnose moet opvraagbaar zijn");
            assertEquals(diagnoseId, diagnose.get(ID_VELD).asInt());
        } finally {
            verwijderDiagnoseOpId(diagnoseId);
        }
    }

    @Test
    void getByIdGeeftDeJuisteDiagnose() throws Exception {
        int patientId = haalBestaandePatientId();
        int zorgverlenerId = haalBestaandeZorgverlenerId(patientId);
        int diagnoseId = maakTestDiagnose(patientId, zorgverlenerId);

        try {
            JsonNode diagnose = eersteDiagnose(haalResultaat(doeGet("/diagnose/get/" + diagnoseId)));
            assertNotNull(diagnose, "Diagnose met id " + diagnoseId + " niet gevonden");
            assertEquals(diagnoseId, diagnose.get(ID_VELD).asInt());
            assertEquals(patientId, diagnose.get("patient_id").asInt());
        } finally {
            verwijderDiagnoseOpId(diagnoseId);
        }
    }

    @Test
    void getByOnbekendIdGeeftGeenDiagnose() throws Exception {
        JsonNode diagnose = eersteDiagnose(haalResultaat(doeGet("/diagnose/get/-1")));
        assertNull(diagnose, "Voor een onbekend id hoort geen diagnose terug te komen");
    }

    @Test
    void getAllVoorPatientGeeftLijstMetDiagnoses() throws Exception {
        int patientId = haalBestaandePatientId();
        int zorgverlenerId = haalBestaandeZorgverlenerId(patientId);
        int diagnoseId = maakTestDiagnose(patientId, zorgverlenerId);

        try {
            JsonNode lijst = haalResultaat(doeGet("/diagnose/all/" + patientId));
            assertTrue(lijst.isArray(), "/diagnose/all/{patientId} moet een lijst teruggeven");
            assertFalse(lijst.isEmpty(), "Lijst voor patiënt " + patientId + " mag niet leeg zijn");
        } finally {
            verwijderDiagnoseOpId(diagnoseId);
        }
    }

    @Test
    void updateWijzigtBestaandeDiagnose() throws Exception {
        int patientId = haalBestaandePatientId();
        int zorgverlenerId = haalBestaandeZorgverlenerId(patientId);
        int diagnoseId = maakTestDiagnose(patientId, zorgverlenerId);

        try {
            JSONObject updatePayload = new JSONObject();
            updatePayload.put("diagnose_id", diagnoseId);
            updatePayload.put("diagnosenaam", "Autismespectrumstoornis");
            updatePayload.put("diagnosedatum", "2026-02-01");
            updatePayload.put("diagnosestatus", "Definitief");
            updatePayload.put("aandoening_of_gesteldheid", "Aandoening");
            updatePayload.put("is_complicatie", false);
            updatePayload.put("nadere_specificatie_diagnosenaam", "Bijgewerkt in test");
            updatePayload.put("wijze_van_vaststellen", "Observatie");
            updatePayload.put("toelichting", "Aangepaste toelichting");
            updatePayload.put("patient_id", patientId);
            updatePayload.put("zorgverlener_id", zorgverlenerId);

            mvc.perform(post("/diagnose/update")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(updatePayload.toString()))
                    .andExpect(status().isOk());

            JsonNode bijgewerkt = eersteDiagnose(haalResultaat(doeGet("/diagnose/get/" + diagnoseId)));
            assertNotNull(bijgewerkt);
            assertEquals("Autismespectrumstoornis", bijgewerkt.get("diagnosenaam").asText());
            assertEquals("Definitief", bijgewerkt.get("diagnosestatus").asText());
        } finally {
            verwijderDiagnoseOpId(diagnoseId);
        }
    }

    @Test
    void updateZonderIdGeeftFout() throws Exception {
        mvc.perform(post("/diagnose/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"diagnosenaam\": \"Zonder id\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteVerwijdertBestaandeDiagnose() throws Exception {
        int patientId = haalBestaandePatientId();
        int zorgverlenerId = haalBestaandeZorgverlenerId(patientId);
        int diagnoseId = maakTestDiagnose(patientId, zorgverlenerId);

        mvc.perform(delete("/diagnose/delete/" + diagnoseId))
                .andExpect(status().isOk());

        JsonNode naDelete = eersteDiagnose(haalResultaat(doeGet("/diagnose/get/" + diagnoseId)));
        assertNull(naDelete, "Verwijderde diagnose hoort niet meer te bestaan");
    }
}
