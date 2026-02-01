package org.raflab.studsluzbadesktopclient.services;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.raflab.studsluzba.model.dtos.ObnovaCreateRequest;
import org.raflab.studsluzba.model.dtos.UpisCreateRequest;
import org.raflab.studsluzbadesktopclient.utils.HttpErrorUtil;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class StudyApi {

    private final RestTemplate rt;
    private final String base;
    private final ObjectMapper om;

    public StudyApi(RestTemplate rt, String baseUrl, ObjectMapper om) {
        this.rt = rt;
        this.base = baseUrl;
        this.om = om;
    }

    public Long upis(UpisCreateRequest req) {
        try {
            ResponseEntity<Long> resp = rt.postForEntity(base + "/api/studij/upis", req, Long.class);
            return resp.getBody();
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public Long obnova(ObnovaCreateRequest req) {
        try {
            ResponseEntity<Long> resp = rt.postForEntity(base + "/api/studij/obnova", req, Long.class);
            return resp.getBody();
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    /**
     * /api/studij/upisi?indeksId=...
     */
    public List<Map<String, Object>> upisiRaw(Long indeksId) {
        String url = UriComponentsBuilder.fromHttpUrl(base + "/api/studij/upisi")
                .queryParam("indeksId", indeksId)
                .toUriString();
        return readAsListOfMaps(url);
    }

    /**
     * /api/studij/obnove?indeksId=...
     */
    public List<Map<String, Object>> obnoveRaw(Long indeksId) {
        String url = UriComponentsBuilder.fromHttpUrl(base + "/api/studij/obnove")
                .queryParam("indeksId", indeksId)
                .toUriString();
        return readAsListOfMaps(url);
    }

    /**
     * NOVO (server): /api/studij/godine?sp=...&godina=...&broj=...
     * Vraća kombinovano UPIS + OBNOVA (UpisanaGodinaDTO).
     */
    public List<Map<String, Object>> godineRaw(String sp, int godina, int broj) {
        String url = UriComponentsBuilder.fromHttpUrl(base + "/api/studij/godine")
                .queryParam("sp", sp)
                .queryParam("godina", godina)
                .queryParam("broj", broj)
                .toUriString();
        return readAsListOfMaps(url);
    }

    private List<Map<String, Object>> readAsListOfMaps(String url) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setAccept(List.of(MediaType.APPLICATION_JSON));

            ResponseEntity<byte[]> resp = rt.exchange(
                    url,
                    HttpMethod.GET,
                    new HttpEntity<>(headers),
                    byte[].class
            );

            byte[] body = resp.getBody();
            if (body == null || body.length == 0) return List.of();

            JsonNode root = om.readTree(body);

            JsonNode arr = null;
            if (root.isArray()) {
                arr = root;
            } else if (root.isObject() && root.has("content") && root.get("content").isArray()) {
                arr = root.get("content");
            }

            if (arr == null || !arr.isArray()) return List.of();

            List<Map<String, Object>> out = new ArrayList<>();
            for (JsonNode n : arr) {
                Map<String, Object> m = om.convertValue(n, new TypeReference<Map<String, Object>>() {});
                out.add(m);
            }
            return out;

        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        } catch (Exception ex) {
            throw new RuntimeException(
                    "Ne mogu da pročitam odgovor sa servera za: " + url + " (" + ex.getMessage() + ")",
                    ex
            );
        }
    }
}
