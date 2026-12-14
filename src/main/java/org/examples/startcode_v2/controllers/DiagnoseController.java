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

@RestController
@RequestMapping(path = "/diagnose")
public class DiagnoseController extends ApiController {

    private final String REQUESTMAPPING = "/diagnose";
    private static final String ID_KOLOM = "diagnose_id";

    @Autowired
    private ControllerService controllerService;

    @GetMapping(value = "/all/{patientId}")
    public ResponseEntity<String> getDiagnosesByPatientId(@PathVariable String patientId) {
        return sendGetRequest(REQUESTMAPPING + "/all/" + patientId, true);
    }

    @GetMapping(value = "/get/{diagnoseId}")
    public ResponseEntity<String> getDiagnoseById(@PathVariable String diagnoseId) {
        return sendGetRequest(REQUESTMAPPING + "/get/" + diagnoseId, true);
    }

    @PostMapping(value = "/insert")
    public ResponseEntity<String> insertDiagnose(@RequestBody Map<String, Object> diagnose) {
        if (diagnose == null || diagnose.get("patient_id") == null || diagnose.get("diagnosenaam") == null) {
            return new ResponseEntity<>(FAILEDREQUEST, HttpStatusCode.valueOf(400));
        }

        JSONObject diagnoseObj = controllerService.extractDataFromMap(diagnose, DataExtractionParameterLists.DIAGNOSE_LIST);
        JSONObject superObj = new JSONObject();
        superObj.put("diagnose", diagnoseObj);

        return sendPostRequest(REQUESTMAPPING + "/insert", superObj.toString(), true);
    }

    @PostMapping(value = "/update")
    public ResponseEntity<String> updateDiagnose(@RequestBody Map<String, Object> diagnose) {
        Object id = haalId(diagnose);
        if (id == null) {
            return new ResponseEntity<>(FAILEDREQUEST, HttpStatusCode.valueOf(400));
        }

        JSONObject diagnoseObj = controllerService.extractDataFromMap(diagnose, DataExtractionParameterLists.DIAGNOSE_LIST);
        JSONObject superObj = new JSONObject();
        superObj.put("id", id);
        superObj.put("diagnose", diagnoseObj);

        return sendPostRequest(REQUESTMAPPING + "/update", superObj.toString(), true);
    }

    @DeleteMapping(value = "/delete/{diagnoseId}")
    public ResponseEntity<String> deleteDiagnose(@PathVariable String diagnoseId) {
        return sendDeleteRequest(REQUESTMAPPING + "/delete/" + diagnoseId, true);
    }

    private Object haalId(Map<String, Object> body) {
        for (String sleutel : new String[]{ID_KOLOM, "diagnoseid", "id"}) {
            if (body != null && body.get(sleutel) != null) {
                return body.get(sleutel);
            }
        }
        return null;
    }
}
