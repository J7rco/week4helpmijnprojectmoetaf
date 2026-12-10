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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Zelfde opzet als ZorgverlenerControllerTest, maar dan voor /contact. */
@SpringBootTest
@AutoConfigureMockMvc
class ContactControllerTest {

    private static final String ID_VELD = "contact_id";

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

    /** Hasura zet het resultaat onder één sleutel, bijv. {"contact": [...]}. */
    private JsonNode haalResultaat(JsonNode antwoord) {
        assertTrue(antwoord.isObject(), "Hasura gaf geen JSON-object terug: " + antwoord);
        assertTrue(antwoord.size() > 0, "Het antwoord van Hasura is leeg");
        return antwoord.elements().next();
    }

    private JsonNode eersteContact(JsonNode resultaat) {
        if (resultaat == null || resultaat.isNull()) {
            return null;                                          // bijv. {"contact_by_pk": null}
        }
        if (resultaat.isArray()) {
            return resultaat.isEmpty() ? null : resultaat.get(0); // bijv. {"contact": [ ... ]}
        }
        return resultaat;                                         // bijv. {"contact_by_pk": { ... }}
    }

    // ---------- Tests ----------

    @Test
    void getAllGeeftLijstMetContacten() throws Exception {
        JsonNode lijst = haalResultaat(doeGet("/contact/all"));

        assertTrue(lijst.isArray(), "/contact/all moet een lijst teruggeven");
        assertFalse(lijst.isEmpty(), "Er staan geen contacten in de database");
        for (JsonNode contact : lijst) {
            assertTrue(contact.has(ID_VELD), "Elk contact moet een " + ID_VELD + " hebben");
        }
    }

    @Test
    void getByIdGeeftHetJuisteContact() throws Exception {
        JsonNode lijst = haalResultaat(doeGet("/contact/all"));
        assertFalse(lijst.isEmpty(), "Er staan geen contacten in de database om mee te testen");
        int id = lijst.get(0).get(ID_VELD).asInt();

        JsonNode contact = eersteContact(haalResultaat(doeGet("/contact/get/" + id)));

        assertNotNull(contact, "Contact met id " + id + " werd niet gevonden");
        assertEquals(id, contact.get(ID_VELD).asInt(), "Er kwam een ander contact terug dan gevraagd");
    }

    @Test
    void getByOnbekendIdGeeftGeenContact() throws Exception {
        JsonNode contact = eersteContact(haalResultaat(doeGet("/contact/get/-1")));

        assertNull(contact, "Voor een onbekend id hoort er geen contact terug te komen");
    }

    @Test
    void contactenVanPatientHorenAllemaalBijDiePatient() throws Exception {
        JsonNode lijst = haalResultaat(doeGet("/contact/all"));
        assertFalse(lijst.isEmpty(), "Er staan geen contacten in de database om mee te testen");
        int patientId = lijst.get(0).get("patient_persoon_id").asInt();

        JsonNode contacten = haalResultaat(doeGet("/contact/patient/" + patientId));

        assertTrue(contacten.isArray(), "/contact/patient/{id} moet een lijst teruggeven");
        assertFalse(contacten.isEmpty(), "Patiënt " + patientId + " heeft minstens één contact, maar er kwam niks terug");
        for (JsonNode contact : contacten) {
            assertEquals(patientId, contact.get("patient_persoon_id").asInt(),
                    "Er zit een contact van een andere patiënt tussen");
        }
    }

    @Test
    void updateZonderIdGeeftFout() throws Exception {
        mvc.perform(post("/contact/update")
                        .contentType("application/json")
                        .content("{\"soep_verslag\": \"test\"}"))
                .andExpect(status().isBadRequest());
    }
}