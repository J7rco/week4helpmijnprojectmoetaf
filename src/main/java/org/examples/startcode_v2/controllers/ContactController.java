package org.examples.startcode_v2.controllers;

import org.examples.startcode_v2.ApiController;
import org.examples.startcode_v2.DataExtractionParameterLists;
import org.examples.startcode_v2.services.ControllerService;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Backend voor contacten (een bezoek/gesprek tussen een zorgverlener en een patiënt).
 *
 * Werkt zoals de andere controllers: de frontend praat met DEZE controller,
 * en deze controller stuurt het verzoek door naar Hasura (de database).
 *
 *   frontend  --->  /contact/...  (Spring, deze klasse)  --->  Hasura REST /contact/...  --->  database
 *
 * Een contact is geen persoon, dus (anders dan bij patient en zorgverlener)
 * hoeft er niet eerst iets via PersoonController opgeslagen te worden.
 */
@RestController
@RequestMapping(path = "/contact")
public class ContactController extends ApiController {
    // Moet gelijk zijn aan het pad van de REST-endpoints in Hasura!
    private final String REQUESTMAPPING = "/contact";

    // Naam van de id-kolom in de tabel contact.
    private static final String ID_KOLOM = "contact_id";

    @Autowired
    private ControllerService controllerService;

    // ---------- Ophalen (GET) ----------

    /** Alle contacten, nieuwste eerst. */
    @GetMapping(value = "/all")
    public ResponseEntity<String> getAll() {
        return sendGetRequest(REQUESTMAPPING + "/all", true);
    }

    /** Eén contact op id. */
    @GetMapping(value = "/get/{id}")
    public ResponseEntity<String> getContactById(@PathVariable String id) {
        return sendGetRequest(REQUESTMAPPING + "/get/" + id, true);
    }

    /** Alle contacten van één patiënt (id = persoon_id van de patiënt), nieuwste eerst. */
    @GetMapping(value = "/patient/{id}")
    public ResponseEntity<String> getContactenVanPatient(@PathVariable String id) {
        return sendGetRequest(REQUESTMAPPING + "/patient/" + id, true);
    }

    // ---------- Toevoegen / wijzigen (POST) ----------

    /**
     * Nieuw contact. De frontend stuurt één JSON-object, bijv.
     * {"datum_tijd": "2026-12-10T10:00:00", "contact_type": "huisbezoek", "patient_persoon_id": 3,
     *  "zorgverlener_persoon_id": 7, "soep_verslag": "..."}
     */
    @PostMapping(value = "/insert")
    public ResponseEntity<String> insertContact(@RequestBody Map<String, Object> contact) {
        // Alleen de velden uit CONTACT_LIST eruit halen en inpakken als {"contact": {...}},
        // want in Hasura heet de variabele $contact
        JSONObject superObj = new JSONObject();
        superObj.put("contact", controllerService.extractDataFromMap(contact, DataExtractionParameterLists.CONTACT_LIST));

        return sendPostRequest(REQUESTMAPPING + "/insert", superObj.toString(), true);
    }

    /** Contact wijzigen. Het id moet in de body staan als "contact_id". */
    @PostMapping(value = "/update")
    public ResponseEntity<String> updateContact(@RequestBody Map<String, Object> contact) {
        Object id = contact.get(ID_KOLOM);
        if (id == null) {
            return new ResponseEntity<>(FAILEDREQUEST, HttpStatusCode.valueOf(400)); // zonder id weten we niet welk contact we moeten wijzigen
        }

        // In Hasura heten de variabelen $id en $contact
        JSONObject superObj = new JSONObject();
        superObj.put("id", id);
        superObj.put("contact", controllerService.extractDataFromMap(contact, DataExtractionParameterLists.CONTACT_LIST));

        return sendPostRequest(REQUESTMAPPING + "/update", superObj.toString(), true);
    }

    // ---------- Verwijderen (DELETE) ----------

    /** Verwijdert één contact. */
    @DeleteMapping(value = "/delete/{id}")
    public ResponseEntity<String> deleteContact(@PathVariable String id) {
        return sendDeleteRequest(REQUESTMAPPING + "/delete/" + id, true);
    }
}
