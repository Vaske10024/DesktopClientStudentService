package org.raflab.studsluzbadesktopclient.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.raflab.studsluzba.model.dtos.*;
import org.raflab.studsluzbadesktopclient.utils.HttpErrorUtil;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.*;

@Service
public class StudentApi {
    private final RestTemplate rt;
    private final String base;
    private final ObjectMapper om;

    public StudentApi(RestTemplate rt, String baseUrl, ObjectMapper om) {
        this.rt = rt;
        this.base = baseUrl;
        this.om = om;
    }

    public List<StudentDTO> search(String ime, String prezime, String studProgram, Integer godina, Integer broj, int page, int size) {
        try {
            UriComponentsBuilder b = UriComponentsBuilder
                    .fromHttpUrl(base + "/api/student/search")
                    .queryParam("page", page)
                    .queryParam("size", size);
            if (ime != null) b.queryParam("ime", ime);
            if (prezime != null) b.queryParam("prezime", prezime);
            if (studProgram != null) b.queryParam("studProgram", studProgram);
            if (godina != null) b.queryParam("godina", godina);
            if (broj != null) b.queryParam("broj", broj);

            ResponseEntity<Map> resp = rt.getForEntity(b.toUriString(), Map.class);
            Map body = resp.getBody();
            if (body == null) return List.of();
            List<Map<String, Object>> content = (List<Map<String, Object>>) body.get("content");
            if (content == null) return List.of();

            List<StudentDTO> list = new ArrayList<>();
            for (Map<String, Object> row : content) {
                list.add(om.convertValue(row, StudentDTO.class));
            }
            return list;
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public Long addStudentPodaci(StudentPodaciRequest req) {
        try {
            ResponseEntity<Long> resp = rt.postForEntity(base + "/api/student/add", req, Long.class);
            return resp.getBody();
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public Long saveIndeks(StudentIndeksRequest req) {
        try {
            ResponseEntity<Long> resp = rt.postForEntity(base + "/api/student/saveindeks", req, Long.class);
            return resp.getBody();
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public StudentIndeksResponse fastSearchByIndexShort(String indeksShort) {
        try {
            String url = UriComponentsBuilder
                    .fromHttpUrl(base + "/api/student/fastsearch")
                    .queryParam("indeksShort", indeksShort)
                    .toUriString();
            return rt.getForObject(url, StudentIndeksResponse.class);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public StudentIndeksResponse emailSearch(String studEmail) {
        try {
            String url = UriComponentsBuilder
                    .fromHttpUrl(base + "/api/student/emailsearch")
                    .queryParam("studEmail", studEmail)
                    .toUriString();
            return rt.getForObject(url, StudentIndeksResponse.class);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public StudentIndeksResponse getIndeks(Long id) {
        try {
            return rt.getForObject(base + "/api/student/indeks/" + id, StudentIndeksResponse.class);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public List<StudentIndeksResponse> getIndeksiForStudentPodaci(Long idStudentPodaci) {
        try {
            StudentIndeksResponse[] arr = rt.getForObject(
                    base + "/api/student/indeksi/" + idStudentPodaci,
                    StudentIndeksResponse[].class
            );
            return arr == null ? List.of() : Arrays.asList(arr);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public StudentPodaciResponse getPodaci(Long id) {
        try {
            return rt.getForObject(base + "/api/student/podaci/" + id, StudentPodaciResponse.class);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public StudentProfileDTO profile(Long studentIndeksId) {
        try {
            return rt.getForObject(base + "/api/student/profile/" + studentIndeksId, StudentProfileDTO.class);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public StudentWebProfileDTO webProfile(Long studentIndeksId) {
        try {
            return rt.getForObject(base + "/api/student/webprofile/" + studentIndeksId, StudentWebProfileDTO.class);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public StudentWebProfileDTO webProfileForEmail(String studEmail) {
        try {
            String url = UriComponentsBuilder
                    .fromHttpUrl(base + "/api/student/webprofile/email")
                    .queryParam("studEmail", studEmail)
                    .toUriString();
            return rt.getForObject(url, StudentWebProfileDTO.class);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public StudentPodaciResponse findPodaciByIndex(String sp, int godina, int broj) {
        try {
            String url = UriComponentsBuilder
                    .fromHttpUrl(base + "/api/student/query/by-index")
                    .queryParam("sp", sp)
                    .queryParam("godina", godina)
                    .queryParam("broj", broj)
                    .toUriString();
            return rt.getForObject(url, StudentPodaciResponse.class);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public List<StudentPodaciResponse> findBySrednja(String naziv) {
        try {
            String url = UriComponentsBuilder
                    .fromHttpUrl(base + "/api/student/query/po-srednjoj")
                    .queryParam("naziv", naziv)
                    .toUriString();
            StudentPodaciResponse[] arr = rt.getForObject(url, StudentPodaciResponse[].class);
            return arr == null ? List.of() : Arrays.asList(arr);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    // =========================
    // NOVO: lista svih studenata (StudentPodaciResponse)
    // =========================
    public List<StudentPodaciResponse> allPodaci() {
        try {
            StudentPodaciResponse[] arr = rt.getForObject(
                    base + "/api/student/all",
                    StudentPodaciResponse[].class
            );
            return arr == null ? List.of() : Arrays.asList(arr);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public List<PolozenPredmetDTO> polozene(String sp, int godina, int broj, int page, int size) {
        String url = UriComponentsBuilder.fromHttpUrl(base + "/api/ispiti/view/polozeni")
                .queryParam("sp", sp)
                .queryParam("godina", godina)
                .queryParam("broj", broj)
                .queryParam("page", page)
                .queryParam("size", size)
                .toUriString();
        Map pageResp = rt.getForObject(url, Map.class);
        if (pageResp == null) return List.of();
        List<Map<String, Object>> content = (List<Map<String, Object>>) pageResp.get("content");
        if (content == null) return List.of();
        List<PolozenPredmetDTO> list = new ArrayList<>();
        content.forEach(m -> list.add(om.convertValue(m, PolozenPredmetDTO.class)));
        return list;
    }

    public List<PredmetDTO> nepolozeni(String sp, int godina, int broj, int page, int size) {
        String url = UriComponentsBuilder.fromHttpUrl(base + "/api/ispiti/view/nepolozeni")
                .queryParam("sp", sp)
                .queryParam("godina", godina)
                .queryParam("broj", broj)
                .queryParam("page", page)
                .queryParam("size", size)
                .toUriString();
        Map pageResp = rt.getForObject(url, Map.class);
        if (pageResp == null) return List.of();
        List<Map<String, Object>> content = (List<Map<String, Object>>) pageResp.get("content");
        if (content == null) return List.of();
        List<PredmetDTO> list = new ArrayList<>();
        content.forEach(m -> list.add(om.convertValue(m, PredmetDTO.class)));
        return list;
    }
}
