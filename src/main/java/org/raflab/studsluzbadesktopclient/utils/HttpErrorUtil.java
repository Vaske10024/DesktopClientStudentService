package org.raflab.studsluzbadesktopclient.utils;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.client.HttpStatusCodeException;

public class HttpErrorUtil {

    public static String friendlyMessage(HttpStatusCodeException ex, ObjectMapper om) {
        try {
            String body = ex.getResponseBodyAsString();
            JsonNode root = om.readTree(body);
            if (root.has("message")) return root.get("message").asText();
            if (root.has("error")) return root.get("error").asText();
            return ex.getStatusCode() + " " + ex.getStatusText();
        } catch (Exception ignore) {
            return ex.getStatusCode() + " " + ex.getStatusText();
        }
    }
}
