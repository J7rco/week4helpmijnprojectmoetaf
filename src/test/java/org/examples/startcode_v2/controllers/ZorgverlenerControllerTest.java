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

/** Zelfde opzet als PatientControllerTest, maar dan voor /zorgverlener. */
@SpringBootTest
@AutoConfigureMockMvc
class ZorgverlenerControllerTest {

    private static final String ID_VELD = "persoon_id";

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

    /** Hasura zet het resultaat onder één sleutel, bijv. {"zorgverlener": [...]}. */
    private JsonNode haalResultaat(JsonNode antwoord) {
        assertTrue(antwoord.isObject(), "Hasura gaf geen JSON-object terug: " + antwoord);
        assertTrue(antwoord.size() > 0, "Het antwoord van Hasura is leeg");
        return antwoord.elements().next();
    }

    private JsonNode eersteZorgverlener(JsonNode resultaat) {
        if (resultaat == null || resultaat.isNull()) {
            return null;
        }
        if (resultaat.isArray()) {
            return resultaat.isEmpty() ? null : resultaat.get(0);
        }
        return resultaat;
    }

    // ---------- Tests ----------

    @Test
    void getAllGeeftLijstMetZorgverleners() throws Exception {
        JsonNode lijst = haalResultaat(doeGet("/zorgverlener/all"));

        assertTrue(lijst.isArray(), "/zorgverlener/all moet een lijst teruggeven");
        assertFalse(lijst.isEmpty(), "Er staan geen zorgverleners in de database");
        for (JsonNode zorgverlener : lijst) {
            assertTrue(zorgverlener.has(ID_VELD), "Elke zorgverlener moet een " + ID_VELD + " hebben");
        }
    }

    @Test
    void getByIdGeeftDeJuisteZorgverlener() throws Exception {
        JsonNode lijst = haalResultaat(doeGet("/zorgverlener/all"));
        assertFalse(lijst.isEmpty(), "Er staan geen zorgverleners in de database om mee te testen");
        int id = lijst.get(0).get(ID_VELD).asInt();

        JsonNode zorgverlener = eersteZorgverlener(haalResultaat(doeGet("/zorgverlener/get/" + id)));

        assertNotNull(zorgverlener, "Zorgverlener met id " + id + " werd niet gevonden");
        assertEquals(id, zorgverlener.get(ID_VELD).asInt(), "Er kwam een andere zorgverlener terug dan gevraagd");
    }

    @Test
    void getByOnbekendIdGeeftGeenZorgverlener() throws Exception {
        JsonNode zorgverlener = eersteZorgverlener(haalResultaat(doeGet("/zorgverlener/get/-1")));

        assertNull(zorgverlener, "Voor een onbekend id hoort er geen zorgverlener terug te komen");
    }
}