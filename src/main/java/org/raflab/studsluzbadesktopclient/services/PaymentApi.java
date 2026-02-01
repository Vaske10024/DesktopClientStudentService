package org.raflab.studsluzbadesktopclient.services;

import org.raflab.studsluzba.model.dtos.SaldoResponse;
import org.raflab.studsluzba.model.dtos.UplataDTO;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Arrays;
import java.util.List;

@Service
public class PaymentApi {

    private final RestTemplate rt;
    private final String base;

    public PaymentApi(RestTemplate rt, String baseUrl) {
        this.rt = rt;
        this.base = baseUrl;
    }

    public Long dodajUplatu(Long indeksId, Integer iznosRsd) {
        String url = UriComponentsBuilder
                .fromHttpUrl(base + "/api/uplate/dodaj")
                .queryParam("indeksId", indeksId)
                .queryParam("iznosRsd", iznosRsd)
                .toUriString();

        ResponseEntity<Long> resp = rt.postForEntity(url, null, Long.class);
        return resp.getBody();
    }

    public SaldoResponse saldo(Long indeksId) {
        String url = UriComponentsBuilder
                .fromHttpUrl(base + "/api/uplate/saldo")
                .queryParam("indeksId", indeksId)
                .toUriString();

        return rt.getForObject(url, SaldoResponse.class);
    }

    public List<UplataDTO> list(Long indeksId) {
        String url = UriComponentsBuilder
                .fromHttpUrl(base + "/api/uplate/list")
                .queryParam("indeksId", indeksId)
                .toUriString();

        var arr = rt.getForObject(url, UplataDTO[].class);
        return arr == null ? List.of() : Arrays.asList(arr);
    }
}
