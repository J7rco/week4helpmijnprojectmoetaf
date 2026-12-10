package org.examples.startcode_v2;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

@RestController
public abstract class ApiController {
    @Value("${hasura-baseURL}")
    private String BASE_URL;
    @Value("${hasura-secret}")
    private String SECRET;

    public String FAILEDREQUEST = "FAIL";

    private enum RequestType {
        POST("POST"),
        GET("GET"),
        DELETE("DELETE");

        public final String label;

        private RequestType(String label) {
            this.label = label;
        }
    }

    protected ResponseEntity<String> getApiCallResponse(HttpURLConnection con) {
        int code = 501;

        try {
            con.connect();
            code = con.getResponseCode();

            // Bij een fout (4xx/5xx) staat de uitleg van Hasura in de error stream
            InputStream stream = (code >= 400) ? con.getErrorStream() : con.getInputStream();
            StringBuilder response = new StringBuilder();
            if (stream != null) {
                try (BufferedReader br = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                    String responseLine;
                    while ((responseLine = br.readLine()) != null) {
                        response.append(responseLine.trim());
                    }
                }
            }

            if (code >= 400) {
                System.err.println("Hasura fout " + code + " op " + con.getURL() + ": " + response);
                return new ResponseEntity<>(response.length() > 0 ? response.toString() : FAILEDREQUEST, HttpStatusCode.valueOf(code));
            }
            return new ResponseEntity<>(response.toString(), HttpStatusCode.valueOf(200));
        } catch (IOException e) {
            e.printStackTrace();
        }
        // Throw a server error
        return new ResponseEntity<>(FAILEDREQUEST, HttpStatusCode.valueOf(code));
    }

    protected ResponseEntity<String> sendGetRequest(String relativeURL, boolean includeBaseUrl) {
        HttpURLConnection con = setUpCon(RequestType.GET, relativeURL, includeBaseUrl);
        return getApiCallResponse(con);
    }

    protected ResponseEntity<String> sendDeleteRequest(String relativeURL, boolean includeBaseUrl){
        HttpURLConnection con = setUpCon(RequestType.DELETE, relativeURL, includeBaseUrl);
        return getApiCallResponse(con);
    }

    protected ResponseEntity<String> sendPostRequestLogin(String relativeURL, boolean includeBaseUrl){
        HttpURLConnection con = setUpCon(RequestType.POST, relativeURL, includeBaseUrl);
        return getApiCallResponse(con);
    }

    protected ResponseEntity<String> sendPostRequest(String relativeURL, String JSONContent, boolean includeBaseUrl){
        HttpURLConnection con = setUpCon(RequestType.POST, relativeURL, includeBaseUrl);

        try (OutputStream os = con.getOutputStream()) {
            byte[] input = JSONContent.getBytes(StandardCharsets.UTF_8);
            os.write(input, 0, input.length);
            os.close();
        } catch (IOException e) {
            System.err.println("Could not open connection to " + BASE_URL + relativeURL);
        }

        return getApiCallResponse(con);
    }

    private HttpURLConnection setUpCon(RequestType requestType, String relativeURL, boolean includeBaseUrl) {
        try {
            String urlStr = includeBaseUrl ? (BASE_URL + relativeURL) : relativeURL;
            URL url = new URI(urlStr).toURL();
            HttpURLConnection con = (HttpURLConnection) url.openConnection();
            con.setRequestMethod(requestType.label);
            con.setRequestProperty("Content-Type", "application/json");
            con.setRequestProperty("Accept-Language", "nl");
            con.setRequestProperty("x-hasura-admin-secret", SECRET);
            // GET-verzoeken mogen geen request body openen; dat kan HttpURLConnection
            // anders stilzwijgend in een POST veranderen.
            con.setDoOutput(requestType == RequestType.POST);
            return con;
        } catch (MalformedURLException | URISyntaxException e) {
            System.err.println("Error while constructing URL, relative URL: " + relativeURL + " cannot be used");
        } catch (IOException e) {
            System.err.println("Could not open connection to " + BASE_URL + relativeURL);
        }
        return null;
    }
}
