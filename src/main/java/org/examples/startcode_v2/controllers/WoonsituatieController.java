package org.examples.startcode_v2.controllers;

import org.examples.startcode_v2.ApiController;
import org.json.JSONException;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/*
 * CRUD voor woonsituaties. Een patiënt kan meerdere woonsituaties hebben.
 *
 *   GET    /woonsituatie/patient/{persoonId}  -> alle woonsituaties van een patiënt   {"woonsituatie": [...]}
 *   GET    /woonsituatie/get/{woonId}         -> één woonsituatie                     {"woonsituatie_by_pk": {...}}
 *   POST   /woonsituatie/insert               -> nieuwe woonsituatie                  {"insert_woonsituatie_one": {"woon_id": ..}}
 *   POST   /woonsituatie/update               -> bestaande woonsituatie wijzigen      {"update_woonsituatie_by_pk": {"woon_id": ..}}
 *   DELETE /woonsituatie/delete/{woonId}      -> woonsituatie verwijderen             {"delete_woonsituatie_by_pk": {"woon_id": ..}}
 *
 * De queries gaan direct naar Hasura's GraphQL-adres, dus je hoeft in Hasura geen REST-endpoints te maken.
 */
@RestController
@RequestMapping(path = "/woonsituatie")
public class WoonsituatieController extends ApiController {

    @Value("${hasura-graphqlURL}")
    private String graphqlUrl;

    // Alle kolommen die we ophalen
    private static final String VELDEN = "woon_id persoon_id datum woningtype woonomstandigheid woningaanpassing toelichting";

    // Kolommen die de frontend mag invullen (woon_id maakt de database zelf aan)
    private static final List<String> INVULBARE_VELDEN =
            List.of("datum", "woningtype", "woonomstandigheid", "woningaanpassing", "toelichting");

    // ---------- READ ----------

    @GetMapping("/patient/{persoonId}")
    public ResponseEntity<String> getVanPatient(@PathVariable String persoonId) {
        Integer id = naarGetal(persoonId);
        if (id == null) return ResponseEntity.badRequest().body("Persoon-ID moet een integer zijn");

        String query = "query WoonsituatiesVanPatient($id: Int!) { "
                + "woonsituatie(where: {persoon_id: {_eq: $id}}, order_by: [{datum: desc}, {woon_id: desc}]) { "
                + VELDEN + " } }";
        return stuurGraphql(query, new JSONObject().put("id", id));
    }

    @GetMapping("/get/{woonId}")
    public ResponseEntity<String> getEen(@PathVariable String woonId) {
        Integer id = naarGetal(woonId);
        if (id == null) return ResponseEntity.badRequest().body("Woon-ID moet een integer zijn");

        String query = "query WoonsituatieOphalen($id: Int!) { "
                + "woonsituatie_by_pk(woon_id: $id) { " + VELDEN + " } }";
        return stuurGraphql(query, new JSONObject().put("id", id));
    }

    // ---------- CREATE ----------
    // Verwacht: {"persoon_id": 1, "datum": "2026-12-17", "woningtype": "WOONB", ...}

    @PostMapping("/insert")
    public ResponseEntity<String> insert(@RequestBody Map<String, Object> body) {
        Integer persoonId = naarGetal(body.get("persoon_id"));
        if (persoonId == null) return ResponseEntity.badRequest().body("persoon_id is verplicht");
        if (body.get("datum") == null) return ResponseEntity.badRequest().body("datum is verplicht");

        JSONObject woonsituatie = alleenInvulbareVelden(body).put("persoon_id", persoonId);

        String mutation = "mutation WoonsituatieToevoegen($w: woonsituatie_insert_input!) { "
                + "insert_woonsituatie_one(object: $w) { woon_id } }";
        return stuurGraphql(mutation, new JSONObject().put("w", woonsituatie));
    }

    // ---------- UPDATE ----------
    // Verwacht: {"woon_id": 5, "datum": "...", "woningtype": "...", ...}

    @PostMapping("/update")
    public ResponseEntity<String> update(@RequestBody Map<String, Object> body) {
        Integer woonId = naarGetal(body.get("woon_id"));
        if (woonId == null) return ResponseEntity.badRequest().body("woon_id is verplicht");
        if (body.get("datum") == null) return ResponseEntity.badRequest().body("datum is verplicht");

        String mutation = "mutation WoonsituatieWijzigen($id: Int!, $w: woonsituatie_set_input!) { "
                + "update_woonsituatie_by_pk(pk_columns: {woon_id: $id}, _set: $w) { woon_id } }";
        return stuurGraphql(mutation, new JSONObject()
                .put("id", woonId)
                .put("w", alleenInvulbareVelden(body)));
    }

    // ---------- DELETE ----------

    @DeleteMapping("/delete/{woonId}")
    public ResponseEntity<String> delete(@PathVariable String woonId) {
        Integer id = naarGetal(woonId);
        if (id == null) return ResponseEntity.badRequest().body("Woon-ID moet een integer zijn");

        String mutation = "mutation WoonsituatieVerwijderen($id: Int!) { "
                + "delete_woonsituatie_by_pk(woon_id: $id) { woon_id } }";
        return stuurGraphql(mutation, new JSONObject().put("id", id));
    }

    // ---------- hulpfuncties ----------

    // Neemt alleen de kolommen over die mogen; lege velden worden NULL in de database
    private JSONObject alleenInvulbareVelden(Map<String, Object> body) {
        JSONObject obj = new JSONObject();
        for (String veld : INVULBARE_VELDEN) {
            Object waarde = body.get(veld);
            boolean leeg = waarde == null || (waarde instanceof String s && s.isBlank());
            obj.put(veld, leeg ? JSONObject.NULL : waarde);
        }
        return obj;
    }

    // "12" of 12 -> 12; iets anders -> null
    private Integer naarGetal(Object waarde) {
        if (waarde == null) return null;
        try {
            return Integer.parseInt(String.valueOf(waarde).trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // Stuurt een GraphQL-query of -mutation naar Hasura en geeft het stuk binnen "data" terug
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
            // GraphQL geeft bij een fout tóch status 200, met "errors" in het antwoord
            if (json.has("errors")) {
                System.err.println("GraphQL fout bij woonsituatie: " + json.get("errors"));
                return ResponseEntity.status(500).body(json.get("errors").toString());
            }
            return ResponseEntity.ok(json.getJSONObject("data").toString());
        } catch (JSONException e) {
            System.err.println("Onverwacht antwoord van Hasura: " + body);
            return ResponseEntity.status(500).body(body);
        }
    }
}
