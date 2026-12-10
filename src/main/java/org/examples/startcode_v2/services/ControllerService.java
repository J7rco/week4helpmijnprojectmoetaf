package org.examples.startcode_v2.services;


import org.examples.startcode_v2.DataExtractionParameter;
import org.examples.startcode_v2.DataExtractionParameterLists;
import org.json.JSONObject;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Service
public class ControllerService {
    public JSONObject extractPersoonDataFromMap(Map<String, Object> persoon) {
        return extractDataFromMap(persoon, DataExtractionParameterLists.PERSOON_LIST);
    }

    public JSONObject extractDataFromMap(Map<String, Object> map, List<DataExtractionParameter> parameters){
        JSONObject obj = new JSONObject();
        for (DataExtractionParameter param : parameters){
            if (map.get(param.getParameter()) == null && !param.getRequired()){
                // JSONObject does not allow null, so it has to be replaced with this constant. When stringified, it still presents as a regular null.
                obj.put(param.getParameter(), JSONObject.NULL); // do not do this for required parameters, Hasura does not like nulls for required columns
            } else {
                obj.put(param.getParameter(), map.get(param.getParameter()));
            }
        }
        return obj;
    }

    public String stringToURL(String input){
        return input.replace(" ", "%20");
    }

    public ResponseEntity<String> get200Response(String message){
        return new ResponseEntity<>(message, HttpStatusCode.valueOf(200));
    }

    public ResponseEntity<String> get404Response(String message){
        return new ResponseEntity<>(message, HttpStatusCode.valueOf(404));
    }

    public ResponseEntity<String> get500Response(String message){
        return new ResponseEntity<>(message, HttpStatusCode.valueOf(500));
    }

    public ResponseEntity<Integer> get200ResponseInt(Integer message){
        return new ResponseEntity<>(message, HttpStatusCode.valueOf(200));
    }

    public ResponseEntity<Integer> get404ResponseInt(Integer message){
        return new ResponseEntity<>(message, HttpStatusCode.valueOf(404));
    }

    public ResponseEntity<Integer> get500ResponseInt(Integer message){
        return new ResponseEntity<>(message, HttpStatusCode.valueOf(500));
    }

    public ResponseEntity<Boolean> get200ResponseBool(Boolean message){
        return new ResponseEntity<>(message, HttpStatusCode.valueOf(200));
    }

    public ResponseEntity<Boolean> get404ResponseBool(Boolean message){
        return new ResponseEntity<>(message, HttpStatusCode.valueOf(404));
    }

    public ResponseEntity<Boolean> get500ResponseBool(Boolean message){
        return new ResponseEntity<>(message, HttpStatusCode.valueOf(500));
    }

}
