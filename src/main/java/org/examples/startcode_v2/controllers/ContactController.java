package org.examples.startcode_v2.controllers;

import org.examples.startcode_v2.ApiController;
import org.examples.startcode_v2.DataExtractionParameterLists;
import org.examples.startcode_v2.services.ControllerService;
import jakarta.servlet.http.HttpSession;
import org.json.JSONObject;
import org.json.JSONArray;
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

        Map<String, Object> verrichting = getVerrichting(contact);
        JSONObject superObj = new JSONObject();
        superObj.put("contact", controllerService.extractDataFromMap(contact, DataExtractionParameterLists.CONTACT_LIST));

        ResponseEntity<String> contactResponse = sendPostRequest(REQUESTMAPPING + "/insert", superObj.toString(), true);
        if (verrichting == null || !contactResponse.getStatusCode().is2xxSuccessful()) {
            return contactResponse;
        }

        Integer contactId = vindContactId(contactResponse.getBody());
        if (contactId == null) {
            return ResponseEntity.internalServerError().body(
                    "Contact is opgeslagen, maar de contact-ID kon niet uit het antwoord worden gelezen. "
                            + "Verrichting is niet toegevoegd.");
        }
        return voegVerrichtingToe(verrichting, contactId);
    }

    @PostMapping(value = "/update")
    public ResponseEntity<String> updateContact(@RequestBody Map<String, Object> contact) {
        Object id = contact.get(ID_KOLOM);
        if (id == null) {
            return new ResponseEntity<>(FAILEDREQUEST, HttpStatusCode.valueOf(400));
        }

        Map<String, Object> verrichting = getVerrichting(contact);
        JSONObject superObj = new JSONObject();
        superObj.put("id", id);
        superObj.put("contact", controllerService.extractDataFromMap(contact, DataExtractionParameterLists.CONTACT_LIST));

        ResponseEntity<String> contactResponse = sendPostRequest(REQUESTMAPPING + "/update", superObj.toString(), true);
        if (verrichting == null || !contactResponse.getStatusCode().is2xxSuccessful()) {
            return contactResponse;
        }
        return voegVerrichtingToe(verrichting, id);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> getVerrichting(Map<String, Object> contact) {
        Object value = contact.get("verrichting");
        return value instanceof Map ? (Map<String, Object>) value : null;
    }

    private ResponseEntity<String> voegVerrichtingToe(
            Map<String, Object> verrichting,
            Object contactId) {
        JSONObject variables = new JSONObject()
                .put("verrichting_toelichting", verrichting.get("verrichting_toelichting"))
                .put("verrichting_einddatum", verrichting.get("verrichting_einddatum"))
                .put("verrichting_startdatum", verrichting.get("verrichting_startdatum"))
                .put("verrichtingtype", verrichting.get("verrichtingtype"));
        try {
            int parsedContactId = Integer.parseInt(String.valueOf(contactId));
            variables.put("contact_id", parsedContactId);
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("Contact-ID moet een integer zijn; verrichting is niet toegevoegd.");
        }

        for (String required : new String[]{"verrichting_toelichting", "verrichting_einddatum", "verrichting_startdatum", "verrichtingtype"}) {
            if (variables.optString(required, "").trim().isEmpty()) {
                return ResponseEntity.badRequest().body("Alle verrichtingsvelden zijn verplicht.");
            }
        }

        ResponseEntity<String> verrichtingResponse = sendPostRequest(
                "/verrichtingtoevoegen", variables.toString(), true);
        if (!verrichtingResponse.getStatusCode().is2xxSuccessful()) {
            return ResponseEntity.status(verrichtingResponse.getStatusCode()).body(
                    "Contact is opgeslagen, maar de verrichting kon niet worden toegevoegd: "
                            + verrichtingResponse.getBody());
        }
        try {
            JSONObject result = new JSONObject(verrichtingResponse.getBody() == null ? "{}" : verrichtingResponse.getBody());
            if (result.has("errors")) {
                return ResponseEntity.internalServerError().body(
                        "Contact is opgeslagen, maar de verrichting kon niet worden toegevoegd: "
                                + result.getJSONArray("errors"));
            }
            JSONObject mutationData = result.optJSONObject("data");
            if (mutationData == null) {
                mutationData = result;
            }
            JSONObject inserted = mutationData.optJSONObject("insert_verrichting_one");
            if (inserted == null || inserted.isNull("verrichting_id")) {
                return ResponseEntity.internalServerError().body(
                        "Contact is opgeslagen, maar Hasura bevestigde de verrichting niet. Antwoord: " + result);
            }
            return ResponseEntity.ok(new JSONObject()
                    .put("contact_id", Integer.parseInt(String.valueOf(contactId)))
                    .put("verrichting_id", inserted.get("verrichting_id"))
                    .put("verrichting_toegevoegd", true)
                    .toString());
        } catch (RuntimeException e) {
            return ResponseEntity.internalServerError().body(
                    "Contact is opgeslagen, maar het antwoord van VerrichtingToevoegen was ongeldig.");
        }
    }

    private Integer vindContactId(String responseBody) {
        if (responseBody == null) {
            return null;
        }
        try {
            return vindContactId(new JSONObject(responseBody));
        } catch (RuntimeException e) {
            return null;
        }
    }

    private Integer vindContactId(Object value) {
        if (value instanceof JSONObject object) {
            Object id = object.opt("contact_id");
            if (id instanceof Number number) {
                return number.intValue();
            }
            if (id != null && id != JSONObject.NULL) {
                try {
                    return Integer.parseInt(String.valueOf(id));
                } catch (NumberFormatException ignored) {
                    return null;
                }
            }
            for (String key : object.keySet()) {
                Integer found = vindContactId(object.opt(key));
                if (found != null) {
                    return found;
                }
            }
        } else if (value instanceof JSONArray array) {
            for (int i = 0; i < array.length(); i++) {
                Integer found = vindContactId(array.opt(i));
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    @GetMapping("/verrichtingen/{contactId}")
    public ResponseEntity<String> getVerrichtingen(@PathVariable String contactId) {
        final int id;
        try {
            id = Integer.parseInt(contactId);
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("Contact-ID moet een integer zijn");
        }
        return controleerHasuraResponse(
                sendGetRequest("/verrichtingenophalen?contact_id=" + id, true),
                "Verrichtingen konden niet worden opgehaald");
    }

    @PutMapping("/verrichting/{verrichtingId}")
    public ResponseEntity<String> updateVerrichting(
            @PathVariable String verrichtingId,
            @RequestBody String jsonInput) {
        final int id;
        try {
            id = Integer.parseInt(verrichtingId);
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("Verrichting-ID moet een integer zijn");
        }
        final JSONObject input;
        try {
            input = new JSONObject(jsonInput);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body("Ongeldige JSON voor de verrichting");
        }

        String toelichting = input.optString("toelichting", "").trim();
        String startdatum = input.optString("startdatum", "").trim();
        String einddatum = input.optString("einddatum", "").trim();
        String type = input.optString("type", "").trim();
        if (toelichting.isEmpty() || startdatum.isEmpty() || einddatum.isEmpty() || type.isEmpty()) {
            return ResponseEntity.badRequest().body("Alle verrichtingsvelden zijn verplicht");
        }

        JSONObject variables = new JSONObject()
                .put("id", id)
                .put("toelichting", toelichting)
                .put("startdatum", startdatum)
                .put("einddatum", einddatum)
                .put("type", type);
        return controleerHasuraMutation(
                sendPostRequest("/verrichtingaanpassen", variables.toString(), true),
                "update_verrichting_by_pk", "Verrichting kon niet worden aangepast");
    }

    @DeleteMapping("/verrichting/{verrichtingId}")
    public ResponseEntity<String> deleteVerrichting(@PathVariable String verrichtingId) {
        final int id;
        try {
            id = Integer.parseInt(verrichtingId);
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("Verrichting-ID moet een integer zijn");
        }
        String variables = new JSONObject().put("id", id).toString();
        return controleerHasuraMutation(
                sendPostRequest("/verrichtingverwijderen", variables, true),
                "delete_verrichting_by_pk", "Verrichting kon niet worden verwijderd");
    }

    private ResponseEntity<String> controleerHasuraResponse(
            ResponseEntity<String> response,
            String foutmelding) {
        if (!response.getStatusCode().is2xxSuccessful()) {
            return response;
        }
        try {
            JSONObject result = new JSONObject(response.getBody() == null ? "{}" : response.getBody());
            if (result.has("errors")) {
                return ResponseEntity.internalServerError().body(
                        foutmelding + ": " + result.getJSONArray("errors"));
            }
            return response;
        } catch (RuntimeException e) {
            return ResponseEntity.internalServerError().body("Ongeldig antwoord van Hasura: " + foutmelding);
        }
    }

    private ResponseEntity<String> controleerHasuraMutation(
            ResponseEntity<String> response,
            String mutationField,
            String foutmelding) {
        ResponseEntity<String> checked = controleerHasuraResponse(response, foutmelding);
        if (!checked.getStatusCode().is2xxSuccessful()) {
            return checked;
        }
        try {
            JSONObject result = new JSONObject(checked.getBody() == null ? "{}" : checked.getBody());
            JSONObject data = result.optJSONObject("data");
            if (data == null) {
                data = result;
            }
            if (!data.has(mutationField) || data.isNull(mutationField)) {
                return ResponseEntity.notFound().build();
            }
            return checked;
        } catch (RuntimeException e) {
            return ResponseEntity.internalServerError().body("Ongeldig antwoord van Hasura: " + foutmelding);
        }
    }

    @DeleteMapping(value = "/delete/{id}")
    public ResponseEntity<String> deleteContact(@PathVariable String id) {
        return sendDeleteRequest(REQUESTMAPPING + "/delete/" + id, true);
    }
}
