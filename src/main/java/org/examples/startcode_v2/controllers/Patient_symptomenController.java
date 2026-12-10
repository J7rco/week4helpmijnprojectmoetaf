package org.examples.startcode_v2.controllers;

import org.examples.startcode_v2.ApiController;
import org.examples.startcode_v2.services.ControllerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.json.JSONObject;

@RestController
@RequestMapping("/patient")
public class Patient_symptomenController extends ApiController {

    @Value("${hasura-graphqlURL}")
    private String graphqlUrl;

    @Autowired
    private ControllerService controllerService;
    @Autowired
    private PersoonController persoonController;

    @GetMapping("/{id}/symptoms")
    public ResponseEntity<String> getSymptoms(@PathVariable String id) {
        final int patientId;
        try {
            patientId = Integer.parseInt(id);
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("Patient-ID moet een integer zijn");
        }

        String query = "query SymptomenVanPatient($id: Int!) { "
                + "symptoom(where: {public_p_heeft_s: {persoon_id: {_eq: $id}}}) { "
                + "symptoom_id naam beloop ernst toelichting } }";
        String requestBody = new JSONObject()
                .put("query", query)
                .put("variables", new JSONObject().put("id", patientId))
                .toString();
        return sendPostRequest(graphqlUrl, requestBody, false);
    }

    @PostMapping("/{id}/symptoms")
    public ResponseEntity<String> addSymptom(
            @PathVariable String id,
            @RequestBody String jsonInput) {
        return sendPostRequest(
                "/patient/" + id + "/symptoms",
                jsonInput,
                true
        );
    }
}
