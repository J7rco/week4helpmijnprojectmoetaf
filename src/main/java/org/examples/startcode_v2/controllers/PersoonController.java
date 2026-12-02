package org.examples.startcode_v2.controllers;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;

import org.examples.startcode_v2.ApiController;
import org.examples.startcode_v2.services.ControllerService;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController // This means that this class is a Controller
@RequestMapping(path="/persoon")
public class PersoonController extends ApiController {
    private final String REQUESTMAPPING = "/persoon"; // this MUST equal the requestmapping in hasura!
    @Autowired
    private ControllerService controllerService;

    @GetMapping(path = "/all")
    public ResponseEntity<String> getAll(){
        return sendGetRequest(REQUESTMAPPING + "/all", true);
    }

    @GetMapping(path = "/get/{id}")
    public ResponseEntity<String> getPersoon(@PathVariable String id){
        return sendGetRequest(REQUESTMAPPING + "/get/" + id, true);
    }

    @PostMapping(path = "/insert")
    public ResponseEntity<String> insertPersoon(@RequestBody Map<String, Object> persoon){
        JSONObject superObj = new JSONObject();
        superObj.put("persoon", controllerService.extractPersoonDataFromMap(persoon));
        String jsonInputString = superObj.toString();
        return sendPostRequest(REQUESTMAPPING + "/insert", jsonInputString, true);
    }

    @PostMapping(path = "/update")
    public ResponseEntity<String> updatePersoon(@RequestBody Map<String, Object> persoon){
        JSONObject obj = new JSONObject();
        obj.put("persoonid", persoon.get("persoonid"));
        obj.put("persoon", controllerService.extractPersoonDataFromMap(persoon));
        String jsonInputString = obj.toString();
        return sendPostRequest(REQUESTMAPPING + "/update", jsonInputString, true);
    }

    @DeleteMapping(path = "/delete/{id}")
    public ResponseEntity<String> deletePersoon(@PathVariable String id){
        return sendDeleteRequest(REQUESTMAPPING + "/delete/" + id, true);
    }

    public int forwardToInsertPersoon(Map<String, Object> persoon) throws JsonProcessingException {
        String resultInsertPersoon = this.insertPersoon(persoon).getBody();
        ObjectMapper mapper = new ObjectMapper();
        JsonNode node = mapper.readTree(resultInsertPersoon);
        return Integer.parseInt(((ArrayNode) node.get("insert_persoon").get("returning")).get(0).get("persoonid").asText());
    }
}
