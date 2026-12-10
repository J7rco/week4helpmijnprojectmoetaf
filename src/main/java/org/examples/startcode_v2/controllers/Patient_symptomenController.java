package org.examples.startcode_v2.controllers;

import org.examples.startcode_v2.ApiController;
import org.examples.startcode_v2.services.ControllerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/patient")
public class Patient_symptomenController extends ApiController {

    @Autowired
    private ControllerService controllerService;
    @Autowired
    private PersoonController persoonController;

    @GetMapping("/{id}/symptoms")
    public ResponseEntity<String> getSymptoms(@PathVariable String id) {
        return sendGetRequest("/patient/" + id + "/symptoms", true);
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
