package org.examples.startcode_v2.controllers;

import jakarta.servlet.http.HttpSession;
import org.examples.startcode_v2.ApiController;
import org.examples.startcode_v2.DataExtractionParameterLists;
import org.examples.startcode_v2.services.ControllerService;
import org.json.JSONException;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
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

    @Value("${hasura-graphqlURL}")
    private String graphqlUrl;

    // Alle velden van een diagnose die we ophalen (één keer opgeschreven, twee keer gebruikt)
    private static final String DIAGNOSE_VELDEN = "diagnose_id patient_id zorgverlener_id diagnosenaam diagnosedatum "
            + "diagnosestatus aandoening_of_gesteldheid is_complicatie nadere_specificatie_diagnosenaam "
            + "wijze_van_vaststellen toelichting";

    // Alle diagnoses van één patiënt. Antwoord: {"diagnose": [ ... ]}
    @GetMapping(value = "/all/{patientId}")
    public ResponseEntity<String> getDiagnosesByPatientId(@PathVariable String patientId) {
        final int id;
        try {
            id = Integer.parseInt(patientId);
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("Patient-ID moet een integer zijn");
        }
        String query = "query DiagnosesVanPatient($id: Int!) { "
                + "diagnose(where: {patient_id: {_eq: $id}}, order_by: {diagnosedatum: desc}) { "
                + DIAGNOSE_VELDEN + " } }";
        return stuurGraphql(query, new JSONObject().put("id", id));
    }

    // Eén diagnose. Antwoord: {"diagnose_by_pk": { ... }}
    @GetMapping(value = "/get/{diagnoseId}")
    public ResponseEntity<String> getDiagnoseById(@PathVariable String diagnoseId) {
        final int id;
        try {
            id = Integer.parseInt(diagnoseId);
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("Diagnose-ID moet een integer zijn");
        }
        String query = "query DiagnoseOphalen($id: Int!) { "
                + "diagnose_by_pk(diagnose_id: $id) { " + DIAGNOSE_VELDEN + " } }";
        return stuurGraphql(query, new JSONObject().put("id", id));
    }


    private ResponseEntity<String> stuurGraphql(String query, JSONObject variabelen) {
        String requestBody = new JSONObject()
                .put("query", query)
                .put("variables", variabelen)
                .toString();
        ResponseEntity<String> antwoord = sendPostRequest(graphqlUrl, requestBody, false);

        String body = antwoord.getBody();
        if (!antwoord.getStatusCode().is2xxSuccessful() || body == null || body.equals(FAILEDREQUEST)) {
            return antwoord;
        }
        try {
            JSONObject json = new JSONObject(body);
            // Let op: GraphQL geeft bij een fout tóch status 200, met "errors" in het antwoord
            if (json.has("errors")) {
                System.err.println("GraphQL fout bij diagnose: " + json.get("errors"));
                return ResponseEntity.status(500).body(json.get("errors").toString());
            }
            return ResponseEntity.ok(json.getJSONObject("data").toString());
        } catch (JSONException e) {
            System.err.println("Onverwacht antwoord van Hasura: " + body);
            return ResponseEntity.status(500).body(body);
        }
    }

    @PostMapping(value = "/insert")
    public ResponseEntity<String> insertDiagnose(@RequestBody Map<String, Object> diagnose, HttpSession sessie) {
        if (diagnose == null || diagnose.get("patient_id") == null || diagnose.get("diagnosenaam") == null) {
            return new ResponseEntity<>(FAILEDREQUEST, HttpStatusCode.valueOf(400));
        }

        // De zorgverlener van een nieuwe diagnose is altijd de ingelogde zorgverlener (uit de sessie).
        // Zonder sessie (bijv. in de JUnit-tests) blijft de meegestuurde waarde staan.
        Object ingelogdeZorgverlener = sessie.getAttribute(LoginController.SESSIE_ZORGVERLENER);
        if (ingelogdeZorgverlener != null) {
            diagnose.put("zorgverlener_id", ingelogdeZorgverlener);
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
        final int id;
        try {
            id = Integer.parseInt(diagnoseId);
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("Diagnose-ID moet een integer zijn");
        }
        String mutation = "mutation DiagnoseVerwijderen($id: Int!) { "
                + "delete_diagnose_by_pk(diagnose_id: $id) { diagnose_id } }";
        return stuurGraphql(mutation, new JSONObject().put("id", id));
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
