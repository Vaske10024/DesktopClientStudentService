package org.raflab.studsluzbadesktopclient.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.raflab.studsluzba.model.dtos.*;
import org.raflab.studsluzbadesktopclient.utils.HttpErrorUtil;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;

@Service
public class ExamApi {
    private final RestTemplate rt;
    private final String base;
    private final ObjectMapper om;

    public ExamApi(RestTemplate rt, String baseUrl, ObjectMapper om) {
        this.rt = rt;
        this.base = baseUrl;
        this.om = om;
    }

    public Long kreirajRok(LocalDate start, LocalDate end, Long skolskaGodinaId) {
        try {
            IspitniRokCreateRequest req = new IspitniRokCreateRequest();
            req.setStart(start);
            req.setEnd(end);
            req.setSkolskaGodinaId(skolskaGodinaId);
            ResponseEntity<Long> resp = rt.postForEntity(base + "/api/rok/create", req, Long.class);
            return resp.getBody();
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public List<IspitniRokDTO> sviRokovi() {
        try {
            IspitniRokDTO[] arr = rt.getForObject(base + "/api/rok/all", IspitniRokDTO[].class);
            return arr == null ? List.of() : Arrays.asList(arr);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public IspitniRokDTO rok(Long rokId) {
        try {
            return rt.getForObject(base + "/api/rok/" + rokId, IspitniRokDTO.class);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public List<IspitDTO> ispitiURoku(Long rokId) {
        try {
            IspitDTO[] arr = rt.getForObject(base + "/api/rok/" + rokId + "/ispiti", IspitDTO[].class);
            return arr == null ? List.of() : Arrays.asList(arr);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public List<DrziPredmetLiteDTO> sviDrziPredmeti() {
        try {
            DrziPredmetLiteDTO[] arr = rt.getForObject(base + "/api/drzi/all", DrziPredmetLiteDTO[].class);
            return arr == null ? List.of() : Arrays.asList(arr);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public Long kreirajIspit(Long rokId, Long drziPredmetId, LocalDate datum, LocalTime vreme) {
        try {
            IspitCreateRequest req = new IspitCreateRequest();
            req.setRokId(rokId);
            req.setDrziPredmetId(drziPredmetId);
            req.setDatum(datum);
            req.setVreme(vreme);
            ResponseEntity<Long> resp = rt.postForEntity(base + "/api/ispit/admin/create", req, Long.class);
            return resp.getBody();
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public void updateVreme(Long ispitId, LocalDate datum, LocalTime vreme) {
        try {
            IspitUpdateTimeRequest req = new IspitUpdateTimeRequest();
            req.setDatum(datum);
            req.setVreme(vreme);
            rt.patchForObject(base + "/api/ispit/admin/" + ispitId + "/vreme", req, Void.class);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public void zakljucaj(Long ispitId) {
        try {
            rt.patchForObject(base + "/api/ispit/admin/" + ispitId + "/zakljucaj", null, Void.class);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public List<StudentLiteDTO> prijavljeni(Long ispitId) {
        try {
            StudentLiteDTO[] arr = rt.getForObject(base + "/api/ispit/" + ispitId + "/prijavljeni", StudentLiteDTO[].class);
            return arr == null ? List.of() : Arrays.asList(arr);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public Double prosek(Long ispitId) {
        try {
            return rt.getForObject(base + "/api/ispit/" + ispitId + "/prosek", Double.class);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }
    public List<PredmetOnProgramDTO> predmetiNaProgramu(Long programId) {
        try {
            PredmetOnProgramDTO[] arr = rt.getForObject(
                    base + "/api/program/" + programId + "/predmeti/full",
                    PredmetOnProgramDTO[].class
            );
            return arr == null ? List.of() : Arrays.asList(arr);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }
    public List<IspitRezultatDTO> rezultati(Long ispitId) {
        try {
            IspitRezultatDTO[] arr = rt.getForObject(base + "/api/ispit/" + ispitId + "/rezultati", IspitRezultatDTO[].class);
            return arr == null ? List.of() : Arrays.asList(arr);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public List<PrijavaResponseDTO> prijave(Long ispitId) {
        try {
            PrijavaResponseDTO[] arr = rt.getForObject(base + "/api/ispit/" + ispitId + "/prijave", PrijavaResponseDTO[].class);
            return arr == null ? List.of() : Arrays.asList(arr);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public Long prijava(PrijavaCreateRequest req) {
        try {
            ResponseEntity<Long> resp = rt.postForEntity(base + "/api/ispit/prijava", req, Long.class);
            return resp.getBody();
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public Long evidentirajIzlazak(IspitIzlazakRequest req) {
        try {
            ResponseEntity<Long> resp = rt.postForEntity(base + "/api/ispit/izlazak", req, Long.class);
            return resp.getBody();
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public void ponisti(Long prijavaId) {
        try {
            rt.patchForObject(base + "/api/ispit/prijava/" + prijavaId + "/ponisti", null, Void.class);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    // FIX: bilo je duplo PATCH + nepotreban ResponseEntity
    public Long azurirajRezultat(PrijavaResultUpdateRequest req) {
        try {
            return rt.patchForObject(base + "/api/ispit/prijava/rezultat", req, Long.class);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public Long priznajPredmet(Long studentIndeksId, Long predmetId, Integer ocena, String napomena) {
        try {
            String url = UriComponentsBuilder
                    .fromHttpUrl(base + "/api/ispit/priznaj")
                    .queryParam("studentIndeksId", studentIndeksId)
                    .queryParam("predmetId", predmetId)
                    .queryParam("ocena", ocena)
                    .queryParam("napomena", napomena)
                    .toUriString();
            return rt.postForObject(url, null, Long.class);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public Double prosecnaOcenaZaPredmetURasponu(Long predmetId, int fromYear, int toYear) {
        try {
            String url = UriComponentsBuilder
                    .fromHttpUrl(base + "/api/ispit/predmet/" + predmetId + "/prosek-raspon")
                    .queryParam("fromYear", fromYear)
                    .queryParam("toYear", toYear)
                    .toUriString();
            return rt.getForObject(url, Double.class);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    public Long brojPolaganja(Long studentIndeksId, Long predmetId) {
        try {
            String url = UriComponentsBuilder
                    .fromHttpUrl(base + "/api/ispit/broj-polaganja")
                    .queryParam("studentIndeksId", studentIndeksId)
                    .queryParam("predmetId", predmetId)
                    .toUriString();
            return rt.getForObject(url, Long.class);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }
}
