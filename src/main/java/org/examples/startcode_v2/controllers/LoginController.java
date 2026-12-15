package org.examples.startcode_v2.controllers;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.examples.startcode_v2.ApiController;
import org.examples.startcode_v2.DataExtractionParameterLists;
import org.examples.startcode_v2.services.ControllerService;
import org.examples.startcode_v2.services.WachtwoordService;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Inloggen, zoals in het project van de docent (LoginController op /login).
 *
 *   POST /login/get      {"emailadres": "...", "wachtwoord": "<SHA-256 uit de browser>"}  -> inloggen
 *   POST /login/insert   {"persoonid": 4, "emailadres": "...", "wachtwoord": "<SHA-256>"}  -> login aanmaken
 *   GET  /login/logout                                                                    -> uitloggen
 *   GET  /login/sessie   -> wie is er ingelogd?  {"ingelogd": true, "persoonid": 4, "naam": "...", "patientid": null}
 *   POST /login/patient  {"patientid": 1}  -> patiënt kiezen (voor later: URL's zonder ?patientID=)
 *
 * Wachtwoord: de browser hasht het eerst met SHA-256 (zoals bij de docent: nooit een onversleuteld
 * wachtwoord versturen). Die hash versleutelen we op de server NOG een keer met PBKDF2 + salt
 * (WachtwoordService), zodat een gelekte database weinig waard is.
 *
 * Wie er ingelogd is, bewaren we in de sessie van die gebruiker (HttpSession), niet in een gedeeld veld.
 */
@RestController
@RequestMapping(path = "/login")
public class LoginController extends ApiController {

    public static final String SESSIE_ZORGVERLENER = "ingelogdeZorgverlenerId";
    public static final String SESSIE_NAAM = "ingelogdeZorgverlenerNaam";
    public static final String SESSIE_PATIENT = "geselecteerdePatientId";

    @Value("${hasura-graphqlURL}")
    private String graphqlUrl;

    @Autowired
    private ControllerService controllerService;
    @Autowired
    private WachtwoordService wachtwoordService;

    // Hash van een nep-wachtwoord: gebruikt als het e-mailadres niet bestaat, zodat inloggen dan
    // even lang duurt en je aan de tijd niet kunt zien welke e-mailadressen bestaan.
    private String nepHash;

    // ---------- Inloggen ----------

    @PostMapping("/get")
    public ResponseEntity<String> getLogin(@RequestBody Map<String, Object> loginDetails, HttpServletRequest request) {
        JSONObject obj = controllerService.extractDataFromMap(loginDetails, DataExtractionParameterLists.LOGIN_LIST_SHORT);
        String emailadres = obj.optString("emailadres", "").trim().toLowerCase();
        String wachtwoord = obj.optString("wachtwoord", "");
        if (emailadres.isEmpty() || wachtwoord.isEmpty()) {
            return new ResponseEntity<>("Vul je e-mailadres en wachtwoord in", HttpStatusCode.valueOf(400));
        }

        JSONObject data = stuurGraphql(
                "query ZoekLogin($email: String!) { "
                        + "login(where: {emailadres: {_eq: $email}, isactief: {_eq: true}}) { persoonid wachtwoord } }",
                new JSONObject().put("email", emailadres));
        if (data == null) {
            return new ResponseEntity<>(FAILEDREQUEST, HttpStatusCode.valueOf(500));
        }

        JSONArray logins = data.getJSONArray("login");
        if (logins.isEmpty()) {
            wachtwoordService.klopt(wachtwoord, nepHash());   // zelfde rekentijd als bij een bestaand account
            return new ResponseEntity<>("E-mailadres of wachtwoord onjuist", HttpStatusCode.valueOf(401));
        }
        JSONObject login = logins.getJSONObject(0);
        if (!wachtwoordService.klopt(wachtwoord, login.getString("wachtwoord"))) {
            return new ResponseEntity<>("E-mailadres of wachtwoord onjuist", HttpStatusCode.valueOf(401));
        }

        int persoonId = login.getInt("persoonid");
        String naam = haalNaamOp(persoonId);

        // Nieuwe sessie-id na inloggen, zodat een eventueel "gestolen" oude sessie-id niets meer waard is
        HttpSession sessie = request.getSession(true);
        request.changeSessionId();
        sessie.setAttribute(SESSIE_ZORGVERLENER, persoonId);
        sessie.setAttribute(SESSIE_NAAM, naam);
        sessie.removeAttribute(SESSIE_PATIENT);

        // Zelfde vorm als bij de docent: {"login": [{"persoonid": ...}]}  (zonder wachtwoord!)
        JSONObject antwoord = new JSONObject().put("login",
                new JSONArray().put(new JSONObject().put("persoonid", persoonId).put("naam", naam)));
        return new ResponseEntity<>(antwoord.toString(), HttpStatusCode.valueOf(200));
    }

    // ---------- Login aanmaken ----------

    @PostMapping("/insert")
    public ResponseEntity<String> insertLogin(@RequestBody Map<String, Object> loginDetails) {
        loginDetails.put("isactief", true);
        JSONObject obj = controllerService.extractDataFromMap(loginDetails, DataExtractionParameterLists.LOGIN_LIST_FULL);

        String emailadres = obj.optString("emailadres", "").trim().toLowerCase();
        String wachtwoord = obj.optString("wachtwoord", "");
        Integer persoonId = getal(obj.opt("persoonid"));
        if (persoonId == null || !emailadres.contains("@") || wachtwoord.isEmpty()) {
            return new ResponseEntity<>("persoonid, emailadres en wachtwoord zijn verplicht", HttpStatusCode.valueOf(400));
        }

        JSONObject nieuweLogin = new JSONObject()
                .put("persoonid", persoonId)
                .put("emailadres", emailadres)
                .put("wachtwoord", wachtwoordService.maakHash(wachtwoord))
                .put("isactief", true);

        // Eerst oude actieve logins van deze zorgverlener uitzetten, dan de nieuwe toevoegen.
        // Dit staat in één mutation, dus het gebeurt allebei of geen van beide (zoals checkExistingLogins bij de docent).
        JSONObject data = stuurGraphql(
                "mutation NieuweLogin($id: Int!, $login: login_insert_input!) { "
                        + "update_login(where: {persoonid: {_eq: $id}, isactief: {_eq: true}}, _set: {isactief: false}) { affected_rows } "
                        + "insert_login_one(object: $login) { loginid persoonid emailadres } }",
                new JSONObject().put("id", persoonId).put("login", nieuweLogin));
        if (data == null) {
            return new ResponseEntity<>(
                    "Login aanmaken mislukt. Is " + persoonId + " een zorgverlener, en is het e-mailadres nog vrij? Zie de IntelliJ-log.",
                    HttpStatusCode.valueOf(500));
        }
        return new ResponseEntity<>(data.getJSONObject("insert_login_one").toString(), HttpStatusCode.valueOf(200));
    }

    // ---------- Uitloggen ----------

    @GetMapping("/logout")
    public ResponseEntity<String> logout(HttpServletRequest request) {
        HttpSession sessie = request.getSession(false);
        if (sessie != null) {
            sessie.invalidate();
        }
        return new ResponseEntity<>(new JSONObject().put("ingelogd", false).toString(), HttpStatusCode.valueOf(200));
    }

    // ---------- Sessie ----------

    @GetMapping("/sessie")
    public ResponseEntity<String> getSessie(HttpSession sessie) {
        Object persoonId = sessie.getAttribute(SESSIE_ZORGVERLENER);
        if (persoonId == null) {
            return new ResponseEntity<>(new JSONObject().put("ingelogd", false).toString(), HttpStatusCode.valueOf(200));
        }
        Object patientId = sessie.getAttribute(SESSIE_PATIENT);
        JSONObject antwoord = new JSONObject()
                .put("ingelogd", true)
                .put("persoonid", persoonId)
                .put("naam", sessie.getAttribute(SESSIE_NAAM))
                .put("patientid", patientId == null ? JSONObject.NULL : patientId);
        return new ResponseEntity<>(antwoord.toString(), HttpStatusCode.valueOf(200));
    }

    @PostMapping("/patient")
    public ResponseEntity<String> kiesPatient(@RequestBody Map<String, Object> body, HttpSession sessie) {
        if (sessie.getAttribute(SESSIE_ZORGVERLENER) == null) {
            return new ResponseEntity<>("Niet ingelogd", HttpStatusCode.valueOf(401));
        }
        Integer patientId = getal(body.get("patientid"));
        if (patientId == null) {
            return new ResponseEntity<>("patientid moet een getal zijn", HttpStatusCode.valueOf(400));
        }
        sessie.setAttribute(SESSIE_PATIENT, patientId);
        return getSessie(sessie);
    }

    // ---------- Hulpfuncties ----------

    private String haalNaamOp(int persoonId) {
        JSONObject data = stuurGraphql(
                "query Naam($id: Int!) { persoon_by_pk(persoon_id: $id) { roepnaam voornamen voorvoegsels achternaam } }",
                new JSONObject().put("id", persoonId));
        if (data == null || data.isNull("persoon_by_pk")) return "Zorgverlener " + persoonId;

        JSONObject p = data.getJSONObject("persoon_by_pk");
        String voornaam = p.isNull("roepnaam") ? p.optString("voornamen", "") : p.optString("roepnaam", "");
        StringBuilder naam = new StringBuilder();
        for (String deel : new String[]{voornaam, p.isNull("voorvoegsels") ? "" : p.optString("voorvoegsels", ""),
                p.isNull("achternaam") ? "" : p.optString("achternaam", "")}) {
            if (!deel.isBlank()) {
                if (naam.length() > 0) naam.append(" ");
                naam.append(deel.trim());
            }
        }
        return naam.length() > 0 ? naam.toString() : "Zorgverlener " + persoonId;
    }

    private String nepHash() {
        if (nepHash == null) nepHash = wachtwoordService.maakHash("geen-echt-account");
        return nepHash;
    }

    // Stuurt een GraphQL-query naar Hasura. Geeft het stuk "data" terug, of null als het misging.
    private JSONObject stuurGraphql(String query, JSONObject variabelen) {
        String requestBody = new JSONObject().put("query", query).put("variables", variabelen).toString();
        ResponseEntity<String> antwoord = sendPostRequest(graphqlUrl, requestBody, false);
        String body = antwoord.getBody();
        if (!antwoord.getStatusCode().is2xxSuccessful() || body == null || body.equals(FAILEDREQUEST)) {
            System.err.println("Login: Hasura gaf status " + antwoord.getStatusCode());
            return null;
        }
        try {
            JSONObject json = new JSONObject(body);
            if (json.has("errors")) {
                System.err.println("GraphQL fout bij login: " + json.get("errors"));
                return null;
            }
            return json.getJSONObject("data");
        } catch (JSONException e) {
            System.err.println("Onverwacht antwoord van Hasura: " + body);
            return null;
        }
    }

    private Integer getal(Object waarde) {
        if (waarde == null || waarde == JSONObject.NULL) return null;
        try {
            return Integer.parseInt(String.valueOf(waarde).trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
