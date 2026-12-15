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

import java.util.Arrays;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping(path="/patient")
public class PatientController extends ApiController {
    private final String REQUESTMAPPING = "/patient";
    @Autowired
    private ControllerService controllerService;
    @Autowired
    private PersoonController persoonController;

    @GetMapping(value = "/all")
    public ResponseEntity<String> getAll(){
        return sendGetRequest(REQUESTMAPPING + "/all", true);
    }

    @GetMapping(value = "/get/{id}")
    public ResponseEntity<String> getPatientById(@PathVariable String id){
        return sendGetRequest(REQUESTMAPPING + "/get/" + id, true);
    }
    @SuppressWarnings("unchecked")
    @PostMapping(value = "/insert")
    public ResponseEntity<String> insertPatient(@RequestBody Map<String, Object> body) {
        Map<String, Object> persoon = (Map<String, Object>) body.get("persoon");
        Map<String, Object> patient = (Map<String, Object>) body.get("patient");
        if (persoon == null || patient == null) {
            return new ResponseEntity<>(FAILEDREQUEST, HttpStatusCode.valueOf(400));
        }


        JSONObject persoonObj = new JSONObject(persoon);
        persoonObj.put("systeemrol", "pat");

        JSONObject persoonData = new JSONObject();
        persoonData.put("data", persoonObj);

        JSONObject patientObj = new JSONObject(patient);
        patientObj.put("public_persoon", persoonData);

        JSONObject superObj = new JSONObject();
        superObj.put("patient", patientObj);

        return sendPostRequest(REQUESTMAPPING + "/insert", superObj.toString(), true);
    }


    @PostMapping(value = "/update")
    public ResponseEntity<String> updatePatient(@RequestBody String jsonInputString) {
        ResponseEntity<String> response = sendPostRequest(REQUESTMAPPING + "/update", jsonInputString, true);
        if (!response.getStatusCode().is2xxSuccessful()) {
            return response;
        }
        try {
            JSONObject result = new JSONObject(response.getBody() == null ? "{}" : response.getBody());
            if (result.has("errors")) {
                return ResponseEntity.internalServerError().body(result.getJSONArray("errors").toString());
            }
        } catch (RuntimeException ignored) {
            // Een REST-endpoint kan ook een niet-GraphQL-JSON-antwoord teruggeven.
        }
        return response;
    }

    @DeleteMapping(value = "/delete/{id}")
    public ResponseEntity<String> deletePatient(@PathVariable String id){
        final int patientId;
        try {
            patientId = Integer.parseInt(id);
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("Patient-ID moet een integer zijn");
        }
        return sendDeleteRequest("/patientverwijderen?id=" + patientId, true);
    }
}
