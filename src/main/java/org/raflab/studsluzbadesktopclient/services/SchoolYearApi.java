package org.raflab.studsluzbadesktopclient.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.raflab.studsluzba.model.dtos.SkolskaGodinaDTO;
import org.raflab.studsluzba.model.dtos.SkolskaGodinaRequest;
import org.raflab.studsluzbadesktopclient.utils.HttpErrorUtil;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.List;

@Service
public class SchoolYearApi {
    private final RestTemplate rt;
    private final String base;
    private final ObjectMapper om;

    public SchoolYearApi(RestTemplate rt, String baseUrl, ObjectMapper om) {
        this.rt = rt;
        this.base = baseUrl;
        this.om = om;
    }

    public Long create(SkolskaGodinaRequest req) {
        try {
            ResponseEntity<Long> resp = rt.postForEntity(base + "/api/sg", req, Long.class);
            return resp.getBody();
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public void activate(Long id) {
        try {
            rt.patchForObject(base + "/api/sg/" + id + "/aktiviraj", null, Void.class);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public SkolskaGodinaDTO active() {
        try {
            return rt.getForObject(base + "/api/sg/aktivna", SkolskaGodinaDTO.class);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public List<SkolskaGodinaDTO> all() {
        try {
            SkolskaGodinaDTO[] arr = rt.getForObject(base + "/api/sg/all", SkolskaGodinaDTO[].class);
            return arr == null ? List.of() : Arrays.asList(arr);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }
}
