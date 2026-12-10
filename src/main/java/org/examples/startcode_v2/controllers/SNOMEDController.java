package org.examples.startcode_v2.controllers;

import org.examples.startcode_v2.services.ControllerService;
import org.examples.startcode_v2.ApiController;
import org.examples.startcode_v2.services.ControllerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping(path="/snomed")
public class SNOMEDController extends ApiController {
    @Autowired
    private ControllerService controllerService;

    private static final String SEARCH_URL_DESCRIPTIONS = "https://snowstorm.mi-x.nl/MAIN/concepts?activeFilter=true&term=";
    private static final String SEARCH_URL_CONCEPTS = "https://snowstorm.mi-x.nl/MAIN/concepts/";
    private static final String ECL = "<< 64572001 |Disease (disorder)|";

    @GetMapping("/searchDescription/{searchString}")
    public ResponseEntity<String> searchByDescription(@PathVariable("searchString") String searchString){
        String urlString = controllerService.stringToURL(searchString);
        return sendGetRequest(SEARCH_URL_DESCRIPTIONS + urlString + "&language=nl&active=true&conceptActive=true&ecl=" + URLEncoder.encode(ECL, StandardCharsets.UTF_8), false); // The ECL constraint makes sure only disorders are returned. Change this if, for example, medication is needed.
    }

    @GetMapping("/searchConcept/{concept}")
    public ResponseEntity<String> searchByConceptID(@PathVariable String concept){
        return sendGetRequest(SEARCH_URL_CONCEPTS + concept, false);
    }
}
