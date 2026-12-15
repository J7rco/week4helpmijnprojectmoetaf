package org.examples.startcode_v2.services;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Tests voor het versleutelen van wachtwoorden. Heeft geen database nodig. */
class WachtwoordServiceTest {

    private final WachtwoordService service = new WachtwoordService();

    @Test
    void juistWachtwoordKlopt() {
        String hash = service.maakHash("Geheim123!");
        assertTrue(service.klopt("Geheim123!", hash));
    }

    @Test
    void foutWachtwoordKloptNiet() {
        String hash = service.maakHash("Geheim123!");
        assertFalse(service.klopt("geheim123!", hash), "Hoofdletters moeten uitmaken");
        assertFalse(service.klopt("", hash));
        assertFalse(service.klopt(null, hash));
    }

    @Test
    void hashBevatHetWachtwoordNiet() {
        String hash = service.maakHash("Geheim123!");
        assertFalse(hash.contains("Geheim123!"), "Het wachtwoord mag nooit leesbaar in de hash staan");
        assertTrue(hash.startsWith("pbkdf2_sha256$"));
    }

    @Test
    void zelfdeWachtwoordGeeftElkeKeerEenAndereHash() {
        // door de willekeurige salt
        assertNotEquals(service.maakHash("Geheim123!"), service.maakHash("Geheim123!"));
    }

    @Test
    void kapotteHashGeeftGeenToegang() {
        assertFalse(service.klopt("Geheim123!", null));
        assertFalse(service.klopt("Geheim123!", "onzin"));
        assertFalse(service.klopt("Geheim123!", "pbkdf2_sha256$abc$@@@$@@@"));
    }
}
