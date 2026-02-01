package org.raflab.studsluzbadesktopclient.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import org.raflab.studsluzba.model.dtos.StudentDTO;
import org.raflab.studsluzbadesktopclient.MainView;
import org.raflab.studsluzbadesktopclient.services.StudentApi;
import org.raflab.studsluzbadesktopclient.utils.FxDialogs;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class StudentsByIndexController {

    private final StudentApi api;
    private final ObjectMapper om;
    private final MainView mainView;

    private Long resolvedIndeksId; // zapamti za "Otvori profil"

    public StudentsByIndexController(StudentApi api, ObjectMapper om, MainView mainView) {
        this.api = api;
        this.om = om;
        this.mainView = mainView;
    }

    @FXML private TextField tfIndeks;
    @FXML private TextArea taResult;
    @FXML private Button btnOpenProfile;

    @FXML
    public void onSearch() {
        try {
            resolvedIndeksId = null;
            if (btnOpenProfile != null) btnOpenProfile.setDisable(true);

            String raw = tfIndeks == null ? null : tfIndeks.getText();
            if (raw == null || raw.isBlank()) {
                FxDialogs.info("Indeks", "Unesi broj indeksa (npr. RN 2023/123).");
                return;
            }

            ParsedIndex idx = parseIndex(raw);

            // 1) prikaži lične podatke preko /api/student/query/by-index
            var podaci = api.findPodaciByIndex(idx.sp, idx.godina, idx.broj);
            if (podaci == null) {
                taResult.setText("Nije pronađen student za indeks: " + raw.trim());
                return;
            }
            taResult.setText(om.writerWithDefaultPrettyPrinter().writeValueAsString(podaci));

            // 2) da bismo otvorili profil treba idIndeks -> dobijamo ga preko /api/student/search
            List<StudentDTO> list = api.search(null, null, idx.sp, idx.godina, idx.broj, 0, 10);
            if (list != null && !list.isEmpty()) {
                StudentDTO chosen = list.stream()
                        .filter(StudentDTO::isAktivanIndeks)
                        .findFirst()
                        .orElse(list.get(0));

                resolvedIndeksId = chosen.getIdIndeks();
                if (btnOpenProfile != null) btnOpenProfile.setDisable(resolvedIndeksId == null);
            }

        } catch (IllegalArgumentException ex) {
            FxDialogs.info("Format indeksa", ex.getMessage());
        } catch (Exception ex) {
            FxDialogs.error("Greška", ex.getMessage());
        }
    }

    @FXML
    public void onOpenProfile() {
        if (resolvedIndeksId == null) {
            FxDialogs.info("Profil", "Nije moguće otvoriti profil (idIndeks nije pronađen).");
            return;
        }
        System.setProperty("active.indeks.id", String.valueOf(resolvedIndeksId));
        mainView.navigateCenter("profile.fxml");
    }

    private static final class ParsedIndex {
        final String sp;
        final int godina;
        final int broj;

        private ParsedIndex(String sp, int godina, int broj) {
            this.sp = sp;
            this.godina = godina;
            this.broj = broj;
        }
    }

    private static ParsedIndex parseIndex(String input) {
        String s = input.trim();

        Pattern p1 = Pattern.compile("^\\s*([A-Za-zČĆŠĐŽčćšđž]+)\\s*(\\d{2,4})\\s*/\\s*(\\d+)\\s*$");
        Matcher m1 = p1.matcher(s);
        if (m1.matches()) {
            String sp = m1.group(1).toUpperCase();
            int godina = normalizeYear(m1.group(2));
            int broj = Integer.parseInt(m1.group(3));
            return new ParsedIndex(sp, godina, broj);
        }

        Pattern p2 = Pattern.compile("^\\s*([A-Za-zČĆŠĐŽčćšđž]+)\\s*[-\\s]?\\s*(\\d{2,4})\\s*[-\\s]?\\s*(\\d+)\\s*$");
        Matcher m2 = p2.matcher(s);
        if (m2.matches() && s.contains("-")) {
            String sp = m2.group(1).toUpperCase();
            int godina = normalizeYear(m2.group(2));
            int broj = Integer.parseInt(m2.group(3));
            return new ParsedIndex(sp, godina, broj);
        }

        String compact = s.replaceAll("\\s+", "");
        Pattern p3 = Pattern.compile("^([A-Za-zČĆŠĐŽčćšđž]+)(\\d{2,4})(\\d{1,6})$");
        Matcher m3 = p3.matcher(compact);
        if (m3.matches()) {
            String sp = m3.group(1).toUpperCase();
            int godina = normalizeYear(m3.group(2));
            int broj = Integer.parseInt(m3.group(3));
            return new ParsedIndex(sp, godina, broj);
        }

        throw new IllegalArgumentException("Ne mogu da protumačim indeks. Primeri: RN 2023/123, RN23/123, RN-2023-123.");
    }

    private static int normalizeYear(String yearStr) {
        String y = yearStr.trim();
        if (y.length() == 4) return Integer.parseInt(y);
        if (y.length() == 2) return 2000 + Integer.parseInt(y);
        return Integer.parseInt(y);
    }
}
