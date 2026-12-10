package org.examples.startcode_v2.controllers;

import org.examples.startcode_v2.ApiController;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping(path="/snomed")
public class SNOMEDController extends ApiController {
    private static final String SEARCH_URL_DESCRIPTIONS = "https://snowstorm.mi-x.nl/MAIN/concepts?activeFilter=true&term=";
    private static final String SEARCH_URL_CONCEPTS = "https://snowstorm.mi-x.nl/MAIN/concepts/";
    // Klinische bevindingen, met aandoeningen uitgesloten.
    // SNOMED heeft geen aparte hiërarchietak die uitsluitend symptomen bevat;
    // deze filter beperkt de zoekresultaten tot niet-aandoening-bevindingen.
    private static final String ECL = "<< 404684003 |Clinical finding (finding)| MINUS << 64572001 |Disease (disorder)|";

    @GetMapping("/symptoms")
    public ResponseEntity<String> searchSymptoms(@RequestParam("search") String searchString) {
        String encodedSearch = URLEncoder.encode(searchString.trim(), StandardCharsets.UTF_8);
        String url = SEARCH_URL_DESCRIPTIONS + encodedSearch
                + "&language=nl&active=true&conceptActive=true&limit=20&ecl="
                + URLEncoder.encode(ECL, StandardCharsets.UTF_8);
        return sendGetRequest(url, false);
    }

    @GetMapping("/searchDescription/{searchString}")
    public ResponseEntity<String> searchByDescription(@PathVariable("searchString") String searchString) {
        return searchSymptoms(searchString);
    }

    @GetMapping("/searchConcept/{concept}")
    public ResponseEntity<String> searchByConceptID(@PathVariable String concept){
        return sendGetRequest(SEARCH_URL_CONCEPTS + concept, false);
    }
}
