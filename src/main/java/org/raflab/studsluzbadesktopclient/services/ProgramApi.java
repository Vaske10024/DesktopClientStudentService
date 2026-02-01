package org.raflab.studsluzbadesktopclient.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.raflab.studsluzba.model.dtos.*;
import org.raflab.studsluzbadesktopclient.utils.HttpErrorUtil;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ProgramApi {

    private final RestTemplate rt;
    private final String base;
    private final ObjectMapper om;

    public ProgramApi(RestTemplate rt, String baseUrl, ObjectMapper om) {
        this.rt = rt;
        this.base = baseUrl;
        this.om = om;
    }

    // =========================================================
    // DRZI PREDMET (lista za izbor)
    // =========================================================
    public List<DrziPredmetDTO> sviDrziPredmeti() {
        try {
            DrziPredmetLiteDTO[] arr = rt.getForObject(
                    base + "/api/drzi/all",
                    DrziPredmetLiteDTO[].class
            );
            if (arr == null) return List.of();

            // map Lite -> full DTO (za UI)
            return Arrays.stream(arr).map(l -> {
                DrziPredmetDTO d = new DrziPredmetDTO();
                d.setId(l.getId());
                d.setPredmetId(l.getPredmetId());
                d.setPredmetNaziv(l.getPredmetNaziv());
                d.setNastavnikId(l.getNastavnikId());
                d.setNastavnikImePrezime(l.getNastavnikImePrezime());
                return d;
            }).collect(Collectors.toList());

        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    // =========================================================
    // PREDMET (treba nam sifra za dodavanje na program)
    // =========================================================
    public PredmetDTO predmetById(Long predmetId) {
        // Ne znam tačan endpoint u tvom projektu, zato probam 2-3 najčešća.
        // Ako ti nijedan ne radi, pošalji PredmetController pa ću pogoditi 1/1.
        String[] candidates = new String[] {
                base + "/api/predmet/" + predmetId,
                base + "/api/predmeti/" + predmetId,
                base + "/api/predmet/id/" + predmetId
        };

        HttpStatusCodeException last = null;
        for (String url : candidates) {
            try {
                return rt.getForObject(url, PredmetDTO.class);
            } catch (HttpStatusCodeException ex) {
                last = ex;
                if (ex.getStatusCode() != HttpStatus.NOT_FOUND) {
                    throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
                }
            }
        }

        if (last != null) throw new RuntimeException(HttpErrorUtil.friendlyMessage(last, om));
        throw new RuntimeException("Ne mogu da nađem predmet endpoint (predmetById).");
    }

    // =========================================================
    // PREDMETI NA PROGRAMU (backend vraća PredmetOnProgramDTO)
    // =========================================================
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

    // =========================================================
    // DODAJ PREDMET NA PROGRAM (POST /predmeti/add)
    // =========================================================
    public Long addPredmetNaProgram(Long programId, ProgramPredmetCreateRequest req) {
        try {
            return rt.postForObject(
                    base + "/api/program/" + programId + "/predmeti/add",
                    req,
                    Long.class
            );
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }

    // =========================================================
    // CLIENT-SIDE "dodaj iz DrziPredmet" (izvuče PredmetDTO -> napravi ProgramPredmetCreateRequest)
    // =========================================================
    public Long addIzabraniDrziPredmetNaProgram(Long programId, DrziPredmetDTO dp, Integer semestar) {
        if (dp == null || dp.getPredmetId() == null) {
            throw new IllegalArgumentException("Izabrani DržiPredmet nema predmetId.");
        }
        if (semestar == null) {
            throw new IllegalArgumentException("Semestar je obavezan.");
        }

        PredmetDTO predmet = predmetById(dp.getPredmetId());
        if (predmet == null || predmet.getSifra() == null || predmet.getSifra().isBlank()) {
            throw new IllegalStateException("Ne mogu da dohvatim šifru predmeta (predmetById).");
        }

        ProgramPredmetCreateRequest req = new ProgramPredmetCreateRequest();
        req.setSifra(predmet.getSifra());
        req.setNaziv(predmet.getNaziv() != null ? predmet.getNaziv() : dp.getPredmetNaziv());
        req.setOpis(predmet.getOpis());
        req.setEspb(predmet.getEspb());
        req.setSemestar(semestar);

        // fondovi (opciono) – ako nemaš unos na UI, ostavi null
        req.setFondPredavanja(null);
        req.setFondVezbi(null);
        req.setFondPraktikum(null);

        return addPredmetNaProgram(programId, req);
    }

    // =========================================================
    // PROSEK
    // =========================================================
    public Double prosekZaPredmetURasponu(Long predmetId, int fromYear, int toYear) {
        try {
            String url = base + "/api/program/predmet/" + predmetId
                    + "/prosek?fromYear=" + fromYear + "&toYear=" + toYear;

            return rt.getForObject(url, Double.class);
        } catch (HttpStatusCodeException ex) {
            throw new RuntimeException(HttpErrorUtil.friendlyMessage(ex, om));
        }
    }
}
