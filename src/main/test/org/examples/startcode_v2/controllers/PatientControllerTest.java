package org.examples.startcode_v2.controllers;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@SpringBootTest
@AutoConfigureMockMvc
class PatientControllerTest {

    private static final String ID_VELD = "persoon_id";

    @Autowired
    private MockMvc mvc;

    private final ObjectMapper mapper = new ObjectMapper();

    // ---------- Hulpmethodes ----------

    /** Doet een GET-verzoek naar onze controller, checkt dat het 200 OK is en geeft de JSON terug. */
    private JsonNode doeGet(String url) throws Exception {
        String body = mvc.perform(get(url))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return mapper.readTree(body);
    }

    /** Hasura zet het resultaat onder één sleutel, bijv. {"patient": [...]}. Deze methode haalt dat resultaat eruit. */
    private JsonNode haalResultaat(JsonNode antwoord) {
        assertTrue(antwoord.isObject(), "Hasura gaf geen JSON-object terug: " + antwoord);
        assertTrue(antwoord.size() > 0, "Het antwoord van Hasura is leeg");
        return antwoord.elements().next();
    }

    /** Geeft de eerste patiënt uit het resultaat, of null als er geen patiënt is gevonden. */
    private JsonNode eerstePatient(JsonNode resultaat) {
        if (resultaat == null || resultaat.isNull()) {
            return null;                                   // bijv. {"patient_by_pk": null}
        }
        if (resultaat.isArray()) {
            return resultaat.isEmpty() ? null : resultaat.get(0); // bijv. {"patient": [ ... ]}
        }
        return resultaat;                                  // bijv. {"patient_by_pk": { ... }}
    }

    // ---------- Tests ----------

    @Test
    void getAllGeeftLijstMetPatienten() throws Exception {
        JsonNode lijst = haalResultaat(doeGet("/patient/all"));

        assertTrue(lijst.isArray(), "/patient/all moet een lijst teruggeven");
        assertFalse(lijst.isEmpty(), "Er staan geen patiënten in de database");
        for (JsonNode patient : lijst) {
            assertTrue(patient.has(ID_VELD), "Elke patiënt moet een " + ID_VELD + " hebben");
        }
    }

    @Test
    void getByIdGeeftDeJuistePatient() throws Exception {

        JsonNode lijst = haalResultaat(doeGet("/patient/all"));
        assertFalse(lijst.isEmpty(), "Er staan geen patiënten in de database om mee te testen");
        int id = lijst.get(0).get(ID_VELD).asInt();

        // Vraag precies die patiënt op
        JsonNode patient = eerstePatient(haalResultaat(doeGet("/patient/get/" + id)));

        assertNotNull(patient, "Patiënt met id " + id + " werd niet gevonden");
        assertEquals(id, patient.get(ID_VELD).asInt(), "Er kwam een andere patiënt terug dan gevraagd");
    }

    @Test
    void getByOnbekendIdGeeftGeenPatient() throws Exception {
        JsonNode patient = eerstePatient(haalResultaat(doeGet("/patient/get/-1")));

        assertNull(patient, "Voor een onbekend id hoort er geen patiënt terug te komen");
    }
}