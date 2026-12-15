package org.examples.startcode_v2.controllers;

import org.examples.startcode_v2.ApiController;
import org.examples.startcode_v2.DataExtractionParameterLists;
import org.examples.startcode_v2.services.ControllerService;
import jakarta.servlet.http.HttpSession;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;


@RestController
@RequestMapping(path = "/contact")
public class ContactController extends ApiController {

    private final String REQUESTMAPPING = "/contact";
    private static final String ID_KOLOM = "contact_id";

    @Autowired
    private ControllerService controllerService;


    @GetMapping(value = "/all")
    public ResponseEntity<String> getAll() {
        return sendGetRequest(REQUESTMAPPING + "/all", true);
    }

    @GetMapping(value = "/get/{id}")
    public ResponseEntity<String> getContactById(@PathVariable String id) {
        return sendGetRequest(REQUESTMAPPING + "/get/" + id, true);
    }


    @GetMapping(value = "/patient/{id}")
    public ResponseEntity<String> getContactenVanPatient(@PathVariable String id) {
        return sendGetRequest(REQUESTMAPPING + "/patient/" + id, true);
    }

    @PostMapping(value = "/insert")
    public ResponseEntity<String> insertContact(@RequestBody Map<String, Object> contact, HttpSession sessie) {
        // De zorgverlener van een nieuw contact is altijd de ingelogde zorgverlener (uit de sessie),
        // niet wat de browser meestuurt. Zonder sessie (bijv. in de JUnit-tests) blijft de meegestuurde waarde staan.
        Object ingelogdeZorgverlener = sessie.getAttribute(LoginController.SESSIE_ZORGVERLENER);
        if (ingelogdeZorgverlener != null) {
            contact.put("zorgverlener_persoon_id", ingelogdeZorgverlener);
        }

        JSONObject superObj = new JSONObject();
        superObj.put("contact", controllerService.extractDataFromMap(contact, DataExtractionParameterLists.CONTACT_LIST));

        return sendPostRequest(REQUESTMAPPING + "/insert", superObj.toString(), true);
    }

    @PostMapping(value = "/update")
    public ResponseEntity<String> updateContact(@RequestBody Map<String, Object> contact) {
        Object id = contact.get(ID_KOLOM);
        if (id == null) {
            return new ResponseEntity<>(FAILEDREQUEST, HttpStatusCode.valueOf(400));
        }

        JSONObject superObj = new JSONObject();
        superObj.put("id", id);
        superObj.put("contact", controllerService.extractDataFromMap(contact, DataExtractionParameterLists.CONTACT_LIST));

        return sendPostRequest(REQUESTMAPPING + "/update", superObj.toString(), true);
    }

    @DeleteMapping(value = "/delete/{id}")
    public ResponseEntity<String> deleteContact(@PathVariable String id) {
        return sendDeleteRequest(REQUESTMAPPING + "/delete/" + id, true);
    }
}
