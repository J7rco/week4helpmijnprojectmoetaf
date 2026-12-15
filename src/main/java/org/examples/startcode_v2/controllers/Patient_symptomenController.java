package org.examples.startcode_v2.controllers;

import org.examples.startcode_v2.ApiController;
import org.examples.startcode_v2.services.ControllerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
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
        ResponseEntity<String> response = sendPostRequest(graphqlUrl, requestBody, false);
        if (!response.getStatusCode().is2xxSuccessful()) {
            return response;
        }
        try {
            JSONObject result = new JSONObject(response.getBody() == null ? "{}" : response.getBody());
            if (result.has("errors")) {
                return ResponseEntity.internalServerError().body(result.getJSONArray("errors").toString());
            }
        } catch (RuntimeException e) {
            return ResponseEntity.internalServerError().body("Ongeldig antwoord bij het ophalen van symptomen");
        }
        return response;
    }

    @PutMapping("/{patientId}/symptoms/{symptomId}")
    public ResponseEntity<String> updateSymptom(
            @PathVariable String patientId,
            @PathVariable String symptomId,
            @RequestBody String jsonInput) {
        final int patient;
        final int symptom;
        try {
            patient = Integer.parseInt(patientId);
            symptom = Integer.parseInt(symptomId);
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("Patient-ID en symptoom-ID moeten integers zijn");
        }

        final JSONObject input;
        try {
            input = new JSONObject(jsonInput);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body("Ongeldige JSON voor de symptoomwijziging");
        }
        String beloop = input.optString("beloop", "").trim();
        String ernst = input.optString("ernst", "").trim();
        String toelichting = input.optString("toelichting", "").trim();
        if (beloop.isEmpty() || ernst.isEmpty()) {
            return ResponseEntity.badRequest().body("Beloop en ernst zijn verplicht");
        }

        String mutation = "mutation WijzigSymptoom($patientId: Int!, $symptomId: Int!, "
                + "$beloop: String!, $ernst: String!, $toelichting: String!) { "
                + "update_symptoom(where: {symptoom_id: {_eq: $symptomId}, "
                + "public_p_heeft_s: {persoon_id: {_eq: $patientId}}}, "
                + "_set: {beloop: $beloop, ernst: $ernst, toelichting: $toelichting}) { "
                + "affected_rows returning { symptoom_id naam beloop ernst toelichting } } }";
        String body = new JSONObject().put("query", mutation)
                .put("variables", new JSONObject()
                        .put("patientId", patient)
                        .put("symptomId", symptom)
                        .put("beloop", beloop)
                        .put("ernst", ernst)
                        .put("toelichting", toelichting))
                .toString();
        ResponseEntity<String> response = sendPostRequest(graphqlUrl, body, false);
        if (!response.getStatusCode().is2xxSuccessful()) {
            return response;
        }

        try {
            JSONObject result = new JSONObject(response.getBody() == null ? "{}" : response.getBody());
            if (result.has("errors")) {
                return ResponseEntity.internalServerError().body(result.getJSONArray("errors").toString());
            }
            JSONObject updateResult = result.getJSONObject("data").getJSONObject("update_symptoom");
            if (updateResult.getInt("affected_rows") == 0) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(updateResult.toString());
        } catch (RuntimeException e) {
            return ResponseEntity.internalServerError().body("Ongeldig antwoord bij het aanpassen van het symptoom");
        }
    }

    @PostMapping("/{id}/symptoms")
    public ResponseEntity<String> addSymptom(
            @PathVariable String id,
            @RequestBody String jsonInput) {
        final int patientId;
        try {
            patientId = Integer.parseInt(id);
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("Patient-ID moet een integer zijn");
        }

        final JSONObject requestBody;
        try {
            requestBody = new JSONObject(jsonInput);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body("Ongeldige JSON voor het symptoom");
        }
        String naam = requestBody.optString("term", "").trim();
        String beloop = requestBody.optString("beloop", "").trim();
        String ernst = requestBody.optString("ernst", "").trim();
        if (naam.isEmpty() || beloop.isEmpty() || ernst.isEmpty()) {
            return ResponseEntity.badRequest().body("Naam, beloop en ernst zijn verplicht");
        }

        JSONObject endpointVariables = new JSONObject()
                .put("naam", naam)
                .put("beloop", beloop)
                .put("ernst", ernst)
                .put("toelichting", requestBody.optString("toelichting", "").trim());
        ResponseEntity<String> insertResponse = sendPostRequest(
                "/symptoomtoevoegen", endpointVariables.toString(), true);
        final int symptomId;
        try {
            JSONObject inserted = new JSONObject(insertResponse.getBody() == null ? "{}" : insertResponse.getBody());
            if (!insertResponse.getStatusCode().is2xxSuccessful() || inserted.has("errors")) {
                HttpStatusCode status = insertResponse.getStatusCode().is2xxSuccessful()
                        ? HttpStatusCode.valueOf(500) : insertResponse.getStatusCode();
                String detail = inserted.optJSONArray("errors") == null
                        ? insertResponse.getBody() : inserted.getJSONArray("errors").toString();
                return ResponseEntity.status(status).body("SymptoomToevoegen mislukt: " + detail);
            }
            JSONObject mutationData = inserted.optJSONObject("data");
            if (mutationData == null) {
                mutationData = inserted;
            }
            JSONObject insertedSymptom = mutationData.optJSONObject("insert_symptoom_one");
            if (insertedSymptom == null || insertedSymptom.isNull("symptoom_id")) {
                return ResponseEntity.internalServerError().body(
                        "SymptoomToevoegen gaf geen symptoom-ID terug. Antwoord: " + inserted);
            }
            symptomId = insertedSymptom.getInt("symptoom_id");
        } catch (RuntimeException e) {
            return ResponseEntity.internalServerError().body(
                    "SymptoomToevoegen gaf geen leesbaar symptoom-ID terug: " + e.getMessage());
        }

        String linkMutation = "mutation KoppelSymptoomAanPatient($persoonId: Int!, $symptoomId: Int!) { "
                + "insert_p_heeft_s_one(object: {persoon_id: $persoonId, symptoom_id: $symptoomId}) "
                + "{ persoon_id symptoom_id } }";
        String linkBody = new JSONObject().put("query", linkMutation)
                .put("variables", new JSONObject().put("persoonId", patientId)
                        .put("symptoomId", symptomId)).toString();
        ResponseEntity<String> linkResponse = sendPostRequest(graphqlUrl, linkBody, false);
        try {
            JSONObject linked = new JSONObject(linkResponse.getBody() == null ? "{}" : linkResponse.getBody());
            if (!linkResponse.getStatusCode().is2xxSuccessful() || linked.has("errors")) {
                verwijderLosSymptoom(symptomId);
                HttpStatusCode status = linkResponse.getStatusCode().is2xxSuccessful()
                        ? HttpStatusCode.valueOf(500) : linkResponse.getStatusCode();
                String detail = linked.optJSONArray("errors") == null
                        ? linkResponse.getBody() : linked.getJSONArray("errors").toString();
                return ResponseEntity.status(status).body("Koppelen aan patiënt via p_heeft_s mislukt: " + detail);
            }
            return ResponseEntity.ok(linked.getJSONObject("data").toString());
        } catch (RuntimeException e) {
            verwijderLosSymptoom(symptomId);
            return ResponseEntity.internalServerError().body(
                    "Koppelen aan patiënt via p_heeft_s gaf een onleesbaar antwoord: " + e.getMessage());
        }
    }

    @DeleteMapping("/{patientId}/symptoms/{symptomId}")
    public ResponseEntity<String> deleteSymptom(
            @PathVariable String patientId,
            @PathVariable String symptomId) {
        try {
            Integer.parseInt(patientId);
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("Patient-ID moet een integer zijn");
        }

        final int id;
        try {
            id = Integer.parseInt(symptomId);
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("Symptoom-ID moet een integer zijn");
        }

        ResponseEntity<String> response = sendDeleteRequest(
                "/symptoomverwijderen?id=" + id,
                true);
        if (!response.getStatusCode().is2xxSuccessful()) {
            return response;
        }

        try {
            JSONObject result = new JSONObject(response.getBody() == null ? "{}" : response.getBody());
            if (result.has("errors")) {
                return ResponseEntity.internalServerError().body(result.getJSONArray("errors").toString());
            }
        } catch (RuntimeException e) {
            return ResponseEntity.internalServerError().body("Ongeldig antwoord van SymptoomVerwijderen");
        }
        return response;
    }

    private void verwijderLosSymptoom(int symptomId) {
        String mutation = "mutation VerwijderLosSymptoom($id: Int!) { "
                + "delete_symptoom_by_pk(symptoom_id: $id) { symptoom_id } }";
        String body = new JSONObject().put("query", mutation)
                .put("variables", new JSONObject().put("id", symptomId)).toString();
        sendPostRequest(graphqlUrl, body, false);
    }
}
