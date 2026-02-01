package org.raflab.studsluzbadesktopclient.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.raflab.studsluzba.model.dtos.*;
import org.raflab.studsluzbadesktopclient.utils.HttpErrorUtil;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class ApiService {
    private final RestTemplate rt;
    private final String base;
    private final ObjectMapper om;

    public ApiService(RestTemplate rt, String baseUrl, ObjectMapper om) {
        this.rt = rt;
        this.base = baseUrl;
        this.om = om;
    }

    // ------------------- Nastavnici (LITE) -------------------

    /**
     * Preferiramo LITE DTO da izbegnemo lazy-init probleme i velike payload-ove.
     * Ako backend jos uvek vraca NastavnikResponse, radimo fallback i mapiranje.
     */
    public List<NastavnikLiteDTO> getAllNastavniciLite() {
        try {
            NastavnikLiteDTO[] arr = rt.getForObject(base + "/api/nastavnik/all", NastavnikLiteDTO[].class);
            return arr == null ? List.of() : Arrays.asList(arr);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        } catch (Exception ex) {
            // fallback: backend vraca Response DTO
            List<NastavnikResponse> full = getAllNastavnici();
            return full.stream().map(this::toLite).collect(Collectors.toList());
        }
    }

    public List<NastavnikLiteDTO> searchNastavniciLite(String ime, String prezime) {
        try {
            String url = UriComponentsBuilder.fromHttpUrl(base + "/api/nastavnik/search")
                    .queryParam("ime", ime != null && !ime.isBlank() ? ime : null)
                    .queryParam("prezime", prezime != null && !prezime.isBlank() ? prezime : null)
                    .toUriString();

            NastavnikLiteDTO[] arr = rt.getForObject(url, NastavnikLiteDTO[].class);
            return arr == null ? List.of() : Arrays.asList(arr);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        } catch (Exception ex) {
            // fallback: backend vraca Response DTO
            List<NastavnikResponse> full = searchNastavnici(ime, prezime);
            return full.stream().map(this::toLite).collect(Collectors.toList());
        }
    }

    private NastavnikLiteDTO toLite(NastavnikResponse n) {
        if (n == null) return null;
        return new NastavnikLiteDTO(
                n.getId(),
                n.getIme(),
                n.getPrezime(),
                n.getEmail()
        );
    }

    // ------------------- Nastavnici (FULL, ostavljeno zbog kompatibilnosti) -------------------

    public List<NastavnikResponse> getAllNastavnici() {
        try {
            NastavnikResponse[] arr = rt.getForObject(base + "/api/nastavnik/all", NastavnikResponse[].class);
            return arr == null ? List.of() : Arrays.asList(arr);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public NastavnikResponse getNastavnikById(Long id) {
        try {
            return rt.getForObject(base + "/api/nastavnik/" + id, NastavnikResponse.class);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public List<NastavnikResponse> searchNastavnici(String ime, String prezime) {
        try {
            String url = UriComponentsBuilder.fromHttpUrl(base + "/api/nastavnik/search")
                    .queryParam("ime", ime != null && !ime.isBlank() ? ime : null)
                    .queryParam("prezime", prezime != null && !prezime.isBlank() ? prezime : null)
                    .toUriString();
            NastavnikResponse[] arr = rt.getForObject(url, NastavnikResponse[].class);
            return arr == null ? List.of() : Arrays.asList(arr);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public Long createNastavnik(NastavnikRequest req) {
        try {
            ResponseEntity<Long> resp = rt.postForEntity(base + "/api/nastavnik/add", req, Long.class);
            return resp.getBody();
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    // ------------------- Predmeti -------------------

    public List<PredmetDTO> getAllPredmeti() {
        try {
            PredmetDTO[] arr = rt.getForObject(base + "/api/predmet/all", PredmetDTO[].class);
            return arr == null ? List.of() : Arrays.asList(arr);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public Long createPredmet(PredmetAdminCreateRequest req) {
        try {
            ResponseEntity<Long> resp = rt.postForEntity(base + "/api/predmet/admin/create", req, Long.class);
            return resp.getBody();
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public void updatePredmet(Long predmetId, PredmetAdminUpdateRequest req) {
        try {
            rt.patchForObject(base + "/api/predmet/admin/" + predmetId, req, Void.class);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    // ------------------- Drzi predmet -------------------

    public List<DrziPredmetLiteDTO> getAllDrziPredmet() {
        try {
            DrziPredmetLiteDTO[] arr = rt.getForObject(base + "/api/drzi/all", DrziPredmetLiteDTO[].class);
            return arr == null ? List.of() : Arrays.asList(arr);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public Long createDrziPredmet(DrziPredmetCreateRequest req) {
        try {
            ResponseEntity<Long> resp = rt.postForEntity(base + "/api/drzi/create", req, Long.class);
            return resp.getBody();
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public void deleteDrziPredmet(Long id) {
        try {
            rt.delete(base + "/api/drzi/" + id);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public List<StudentIndeksLiteDTO> drziPredmetStudenti(Long drziPredmetId) {
        try {
            StudentIndeksLiteDTO[] arr = rt.getForObject(
                    base + "/api/drzi/" + drziPredmetId + "/studenti",
                    StudentIndeksLiteDTO[].class
            );
            return arr == null ? List.of() : Arrays.asList(arr);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }
}
