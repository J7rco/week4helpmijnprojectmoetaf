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

@RestController // This means that this class is a Controller
@RequestMapping(path="/patient")
public class PatientController extends ApiController {
    private final String REQUESTMAPPING = "/patient"; // this MUST equal the requestmapping in hasura!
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

    @GetMapping("/getByPersoonID/{persoonID}")
    public ResponseEntity<String> getPatientByPersoonID(@PathVariable String persoonID){
        return sendGetRequest(REQUESTMAPPING + "/getByPersoonID/" + persoonID, true);
    }

    @PostMapping(value = "/insert")
    public ResponseEntity<String> insertPatient(@RequestBody Map<String, Object> patient) throws JsonProcessingException {
        int insertedPersoonId = persoonController.forwardToInsertPersoon(patient);

        JSONObject obj = controllerService.extractDataFromMap(patient, DataExtractionParameterLists.PATIENT_LIST);
        obj.put("persoonid", insertedPersoonId);
        JSONObject superObj = new JSONObject();
        superObj.put("patient", obj);
        String jsonInputString = superObj.toString();

        return sendPostRequest(REQUESTMAPPING + "/insert", jsonInputString, true);
    }

    @PostMapping(value = "/update")
    public ResponseEntity<String> updatePatient(@RequestBody Map<String, Object> patient) throws JsonProcessingException {
        JSONObject obj = controllerService.extractDataFromMap(patient, DataExtractionParameterLists.PATIENT_LIST);
        JSONObject superObj = new JSONObject();
        superObj.put("patient", obj);
        superObj.put("patientID", patient.get("persoonid"));
        String jsonInputString = superObj.toString();

        if (Objects.equals(persoonController.updatePersoon(patient), FAILEDREQUEST)){
            return new ResponseEntity<>(FAILEDREQUEST, HttpStatusCode.valueOf(500)); // if updating the persoon data fails, forward the info and stop processing
        }
        return sendPostRequest(REQUESTMAPPING + "/update", jsonInputString, true);
    }

    @DeleteMapping(value = "/delete/{id}")
    public ResponseEntity<String> deletePatient(@PathVariable String id){
        return sendDeleteRequest(REQUESTMAPPING + "/delete/" + id, true);
    }
}
