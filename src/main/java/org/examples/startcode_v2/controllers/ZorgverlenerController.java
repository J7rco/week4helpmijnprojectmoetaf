package org.examples.startcode_v2.controllers;

import com.fasterxml.jackson.core.JsonProcessingException;

import org.examples.startcode_v2.ApiController;
import org.examples.startcode_v2.DataExtractionParameterLists;
import org.examples.startcode_v2.services.ControllerService;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * Backend voor de zorgverlener (arts).
 *
 * Werkt precies zoals PatientController: de frontend praat met DEZE controller,
 * en deze controller stuurt het verzoek door naar Hasura (de database).
 *
 *   frontend  --->  /zorgverlener/...  (Spring, deze klasse)  --->  Hasura REST /zorgverlener/...  --->  database
 *
 * Een zorgverlener is ook een persoon. Daarom wordt bij insert/update eerst de persoon
 * opgeslagen (via PersoonController) en daarna de rij in de tabel zorgverlener.
 */
@RestController
@RequestMapping(path = "/zorgverlener")
public class ZorgverlenerController extends ApiController {
    // Moet gelijk zijn aan het pad van de REST-endpoints in Hasura!
    private final String REQUESTMAPPING = "/zorgverlener";

    // Naam van de id-kolom in de tabel zorgverlener.
    private static final String ID_KOLOM = "persoon_id";

    @Autowired
    private ControllerService controllerService;
    @Autowired
    private PersoonController persoonController;

    // ---------- Ophalen (GET) ----------

    /** Alle zorgverleners. */
    @GetMapping(value = "/all")
    public ResponseEntity<String> getAll() {
        return sendGetRequest(REQUESTMAPPING + "/all", true);
    }

    /** Eén zorgverlener op id. */
    @GetMapping(value = "/get/{id}")
    public ResponseEntity<String> getZorgverlenerById(@PathVariable String id) {
        return sendGetRequest(REQUESTMAPPING + "/get/" + id, true);
    }

    // ---------- Toevoegen / wijzigen (POST) ----------

    /**
     * Nieuwe zorgverlener. De frontend stuurt één plat JSON-object met persoonvelden én zorgverlenervelden, bijv.
     * {"roepnaam": "Jan", "achternaam": "Jansen", "systeemrol": "arts", "specialisme": "psychiater"}
     */
    @PostMapping(value = "/insert")
    public ResponseEntity<String> insertZorgverlener(@RequestBody Map<String, Object> zorgverlener) throws JsonProcessingException {

        int insertedPersoonId = persoonController.forwardToInsertPersoon(zorgverlener);

        JSONObject obj = controllerService.extractDataFromMap(zorgverlener, DataExtractionParameterLists.ZORGVERLENER_LIST);
        obj.put(ID_KOLOM, insertedPersoonId);

        JSONObject superObj = new JSONObject();
        superObj.put("zorgverlener", obj);

        return sendPostRequest(REQUESTMAPPING + "/insert", superObj.toString(), true);
    }

    /** Zorgverlener wijzigen. Het id moet in de body staan als "persoon_id" of "persoonid". */
    @PostMapping(value = "/update")
    public ResponseEntity<String> updateZorgverlener(@RequestBody Map<String, Object> zorgverlener) {
        Object id = haalId(zorgverlener);
        if (id == null) {
            return new ResponseEntity<>(FAILEDREQUEST, HttpStatusCode.valueOf(400));
        }

        Map<String, Object> persoon = new HashMap<>(zorgverlener);
        persoon.put("persoonid", id);
        ResponseEntity<String> persoonResultaat = persoonController.updatePersoon(persoon);
        if (!persoonResultaat.getStatusCode().is2xxSuccessful()) {
            return controllerService.get500Response(FAILEDREQUEST);
        }

        JSONObject superObj = new JSONObject();
        superObj.put("id", id);
        superObj.put("zorgverlener", controllerService.extractDataFromMap(zorgverlener, DataExtractionParameterLists.ZORGVERLENER_LIST));

        return sendPostRequest(REQUESTMAPPING + "/update", superObj.toString(), true);
    }




    @DeleteMapping(value = "/delete/{id}")
    public ResponseEntity<String> deleteZorgverlener(@PathVariable String id) {
        return sendDeleteRequest(REQUESTMAPPING + "/delete/" + id, true);
    }

    private Object haalId(Map<String, Object> body) {
        for (String sleutel : new String[]{ID_KOLOM, "persoonid"}) {
            if (body.get(sleutel) != null) {
                return body.get(sleutel);
            }
        }
        return null;
    }
}