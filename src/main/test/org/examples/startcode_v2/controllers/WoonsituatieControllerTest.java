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
class WoonsituatieControllerTest {

    private static final String ID_VELD = "woon_id";
    private static final String TEST_DATUM = "2099-01-01";
    private static final String TEST_TOELICHTING = "Testwoonsituatie (mag weg)";

    @Autowired
    private MockMvc mvc;

    private final ObjectMapper mapper = new ObjectMapper();



    private JsonNode doeGet(String url) throws Exception {
        String body = mvc.perform(get(url))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return mapper.readTree(body);
    }

    private JsonNode doePost(String url, JSONObject payload) throws Exception {
        String body = mvc.perform(post(url)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.toString()))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return mapper.readTree(body);
    }

    private int haalBestaandePatientId() throws Exception {
        JsonNode antwoord = doeGet("/patient/all");
        JsonNode patienten = antwoord.elements().next();
        assertTrue(patienten.isArray() && !patienten.isEmpty(),
                "Er moet minstens één patiënt in de database staan");
        return patienten.get(0).get("persoon_id").asInt();
    }

    private JSONObject testWoonsituatie(int patientId) {
        JSONObject payload = new JSONObject();
        payload.put("persoon_id", patientId);
        payload.put("datum", TEST_DATUM);
        payload.put("woningtype", "WOONB");
        payload.put("woonomstandigheid", "160708008");
        payload.put("woningaanpassing", "465153004");
        payload.put("toelichting", TEST_TOELICHTING);
        return payload;
    }

    private int maakTestWoonsituatie(int patientId) throws Exception {
        JsonNode antwoord = doePost("/woonsituatie/insert", testWoonsituatie(patientId));
        int id = antwoord.path("insert_woonsituatie_one").path(ID_VELD).asInt();
        assertTrue(id > 0, "Geen geldig woon_id ontvangen na insert: " + antwoord);
        return id;
    }

    private JsonNode haalWoonsituatie(int woonId) throws Exception {
        JsonNode w = doeGet("/woonsituatie/get/" + woonId).get("woonsituatie_by_pk");
        return (w == null || w.isNull()) ? null : w;
    }

    private void verwijderWoonsituatie(int woonId) throws Exception {
        mvc.perform(delete("/woonsituatie/delete/" + woonId))
                .andExpect(status().isOk());
    }



    @Test
    void insertMaaktNieuweWoonsituatieAan() throws Exception {
        int patientId = haalBestaandePatientId();
        int woonId = maakTestWoonsituatie(patientId);

        try {
            JsonNode w = haalWoonsituatie(woonId);
            assertNotNull(w, "Nieuwe woonsituatie moet opvraagbaar zijn");
            assertEquals(woonId, w.get(ID_VELD).asInt());
            assertEquals(patientId, w.get("persoon_id").asInt());
            assertEquals(TEST_DATUM, w.get("datum").asText());
            assertEquals("WOONB", w.get("woningtype").asText().trim());
            assertEquals(TEST_TOELICHTING, w.get("toelichting").asText());
        } finally {
            verwijderWoonsituatie(woonId);
        }
    }

    @Test
    void lijstVanPatientBevatDeNieuweWoonsituatie() throws Exception {
        int patientId = haalBestaandePatientId();
        int woonId = maakTestWoonsituatie(patientId);

        try {
            JsonNode lijst = doeGet("/woonsituatie/patient/" + patientId).get("woonsituatie");
            assertTrue(lijst != null && lijst.isArray(), "Antwoord moet een lijst 'woonsituatie' hebben");

            boolean gevonden = false;
            for (JsonNode w : lijst) {
                assertEquals(patientId, w.get("persoon_id").asInt(),
                        "De lijst mag alleen woonsituaties van deze patiënt bevatten");
                if (w.get(ID_VELD).asInt() == woonId) gevonden = true;
            }
            assertTrue(gevonden, "De nieuwe woonsituatie moet in de lijst van de patiënt staan");
        } finally {
            verwijderWoonsituatie(woonId);
        }
    }

    @Test
    void patientKanMeerdereWoonsituatiesHebben() throws Exception {
        int patientId = haalBestaandePatientId();
        int eerste = maakTestWoonsituatie(patientId);
        int tweede = maakTestWoonsituatie(patientId);

        try {
            assertNotEquals(eerste, tweede, "Twee inserts moeten twee verschillende woon_id's geven");
            JsonNode lijst = doeGet("/woonsituatie/patient/" + patientId).get("woonsituatie");
            int aantal = 0;
            for (JsonNode w : lijst) {
                int id = w.get(ID_VELD).asInt();
                if (id == eerste || id == tweede) aantal++;
            }
            assertEquals(2, aantal, "Beide woonsituaties moeten bij de patiënt staan");
        } finally {
            verwijderWoonsituatie(eerste);
            verwijderWoonsituatie(tweede);
        }
    }

    @Test
    void getMetOnbekendIdGeeftGeenWoonsituatie() throws Exception {
        assertNull(haalWoonsituatie(-1), "Voor een onbekend id hoort geen woonsituatie terug te komen");
    }



    @Test
    void updateWijzigtDeVelden() throws Exception {
        int patientId = haalBestaandePatientId();
        int woonId = maakTestWoonsituatie(patientId);

        try {
            JSONObject wijziging = testWoonsituatie(patientId);
            wijziging.put("woon_id", woonId);
            wijziging.put("datum", "2099-02-02");
            wijziging.put("woningtype", "FLATW");
            wijziging.put("toelichting", "Gewijzigd door test");
            doePost("/woonsituatie/update", wijziging);

            JsonNode w = haalWoonsituatie(woonId);
            assertNotNull(w);
            assertEquals("2099-02-02", w.get("datum").asText());
            assertEquals("FLATW", w.get("woningtype").asText().trim());
            assertEquals("Gewijzigd door test", w.get("toelichting").asText());
        } finally {
            verwijderWoonsituatie(woonId);
        }
    }

    @Test
    void updateMaaktGeenNieuweWoonsituatieAan() throws Exception {
        int patientId = haalBestaandePatientId();
        int woonId = maakTestWoonsituatie(patientId);

        try {
            int voor = doeGet("/woonsituatie/patient/" + patientId).get("woonsituatie").size();

            JSONObject wijziging = testWoonsituatie(patientId);
            wijziging.put("woon_id", woonId);
            wijziging.put("toelichting", "Nog een keer opgeslagen");
            doePost("/woonsituatie/update", wijziging);

            int na = doeGet("/woonsituatie/patient/" + patientId).get("woonsituatie").size();
            assertEquals(voor, na, "Opslaan van een bestaande woonsituatie mag geen extra rij maken");
        } finally {
            verwijderWoonsituatie(woonId);
        }
    }



    @Test
    void deleteVerwijdertDeWoonsituatie() throws Exception {
        int patientId = haalBestaandePatientId();
        int woonId = maakTestWoonsituatie(patientId);

        verwijderWoonsituatie(woonId);

        assertNull(haalWoonsituatie(woonId), "Na verwijderen mag de woonsituatie niet meer bestaan");
    }


    @Test
    void insertZonderDatumGeeft400() throws Exception {
        JSONObject payload = testWoonsituatie(haalBestaandePatientId());
        payload.remove("datum");
        mvc.perform(post("/woonsituatie/insert")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.toString()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void insertZonderPersoonIdGeeft400() throws Exception {
        JSONObject payload = testWoonsituatie(1);
        payload.remove("persoon_id");
        mvc.perform(post("/woonsituatie/insert")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.toString()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateZonderWoonIdGeeft400() throws Exception {
        mvc.perform(post("/woonsituatie/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(testWoonsituatie(1).toString()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getMetTekstAlsIdGeeft400() throws Exception {
        mvc.perform(get("/woonsituatie/get/abc")).andExpect(status().isBadRequest());
        mvc.perform(get("/woonsituatie/patient/abc")).andExpect(status().isBadRequest());
        mvc.perform(delete("/woonsituatie/delete/abc")).andExpect(status().isBadRequest());
    }
}
