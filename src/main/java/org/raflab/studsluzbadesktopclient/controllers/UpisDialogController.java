package org.raflab.studsluzbadesktopclient.controllers;

import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.CheckBoxTableCell;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import org.raflab.studsluzba.model.dtos.PredmetDTO;
import org.raflab.studsluzba.model.dtos.PredmetOnProgramDTO;
import org.raflab.studsluzba.model.dtos.StudijskiProgramDTO;
import org.raflab.studsluzbadesktopclient.services.ProgramApi;
import org.raflab.studsluzbadesktopclient.services.StudentApi;
import org.raflab.studsluzbadesktopclient.services.StudProgramService;
import org.raflab.studsluzbadesktopclient.utils.FxDialogs;

import java.util.*;
import java.util.stream.Collectors;

// DTO-jevi su ti u "dtos" modulu, pa ih samo koristi kao i do sad:

@org.springframework.stereotype.Component
public class UpisDialogController {

    private final StudProgramService studProgramService;
    private final ProgramApi programApi;
    private final StudentApi studentApi;

    public UpisDialogController(StudProgramService studProgramService, ProgramApi programApi, StudentApi studentApi) {
        this.studProgramService = studProgramService;
        this.programApi = programApi;
        this.studentApi = studentApi;
    }

    @FXML private ComboBox<StudijskiProgramDTO> cbProgram;
    @FXML private Label lblStatus;

    @FXML private TableView<Row> tblPredmeti;
    @FXML private TableColumn<Row, Boolean> colSel;
    @FXML private TableColumn<Row, String> colSifra;
    @FXML private TableColumn<Row, String> colNaziv;
    @FXML private TableColumn<Row, String> colInfo;

    private final ObservableList<Row> rows = FXCollections.observableArrayList();

    private String sp;
    private int god;
    private int broj;

    private boolean ok = false;

    @FXML
    public void initialize() {
        // tabela
        tblPredmeti.setItems(rows);

        colSel.setCellValueFactory(cd -> cd.getValue().selectedProperty());
        colSel.setCellFactory(tc -> {
            CheckBoxTableCell<Row, Boolean> cell = new CheckBoxTableCell<>();
            cell.setSelectedStateCallback(idx -> {
                if (idx == null || idx < 0 || idx >= rows.size()) return new SimpleBooleanProperty(false);
                return rows.get(idx).selectedProperty();
            });
            return cell;
        });

        colSifra.setCellValueFactory(cd -> cd.getValue().sifraProperty());
        colNaziv.setCellValueFactory(cd -> cd.getValue().nazivProperty());
        colInfo.setCellValueFactory(cd -> cd.getValue().infoProperty());

        // combobox program label
        cbProgram.setConverter(new StringConverter<>() {
            @Override public String toString(StudijskiProgramDTO p) {
                if (p == null) return "";
                String oz = safe(p.getOznaka());
                String naz = safe(p.getNaziv());
                String id = p.getId() == null ? "?" : String.valueOf(p.getId());
                return oz + " - " + naz + " (ID=" + id + ")";
            }
            @Override public StudijskiProgramDTO fromString(String s) { return null; }
        });

        cbProgram.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n != null && n.getId() != null) {
                loadPredmeti(n.getId());
            }
        });
    }

    /**
     * Poziva StudentProfileController pre showAndWait().
     */
    public void initForStudent(String sp, int god, int broj) {
        this.sp = sp;
        this.god = god;
        this.broj = broj;

        try {
            List<StudijskiProgramDTO> programi = studProgramService.getSudijskiProgramiSorted();
            if (programi == null) programi = List.of();
            cbProgram.setItems(FXCollections.observableArrayList(programi));

            // default selekcija: ako student već ima SP, probaj da nađeš isti po oznaci
            if (!programi.isEmpty()) {
                Optional<StudijskiProgramDTO> same = programi.stream()
                        .filter(p -> p != null && p.getOznaka() != null && p.getOznaka().equalsIgnoreCase(sp))
                        .findFirst();
                cbProgram.getSelectionModel().select(same.orElse(programi.get(0)));
            }
        } catch (Exception ex) {
            FxDialogs.error("Greška", ex.getMessage() == null ? ex.toString() : ex.getMessage());
        }
    }

    private void loadPredmeti(Long programId) {
        try {
            lblStatus.setText("Učitavanje...");

            // 1) predmeti sa programa
            List<PredmetOnProgramDTO> naProgramu = programApi.predmetiNaProgramu(programId);
            if (naProgramu == null) naProgramu = List.of();

            // 2) nepoloženi od ranije (za ovog studenta)
            List<PredmetDTO> nepolozeni = studentApi.nepolozeni(sp, god, broj, 0, 2000);
            if (nepolozeni == null) nepolozeni = List.of();

            // merge po predmetId
            Map<Long, Row> map = new LinkedHashMap<>();

            for (PredmetOnProgramDTO pp : naProgramu) {
                if (pp == null || pp.getPredmetId() == null) continue;
                Row r = map.computeIfAbsent(pp.getPredmetId(), id -> new Row(id));
                r.setSifra(pp.getSifra());
                r.setNaziv(pp.getNaziv());
                r.setInfo("PROGRAM");
                r.setSelected(true); // podrazumevano čekirano
            }

            for (PredmetDTO p : nepolozeni) {
                if (p == null || p.getId() == null) continue;
                Row r = map.computeIfAbsent(p.getId(), id -> new Row(id));
                if (isBlank(r.getSifra())) r.setSifra(p.getSifra());
                if (isBlank(r.getNaziv())) r.setNaziv(p.getNaziv());

                // Ako je već PROGRAM, napiši da je i nepoložen
                if ("PROGRAM".equals(r.getInfo())) r.setInfo("PROGRAM+NEPOLOŽEN");
                else r.setInfo("NEPOLOŽEN");

                r.setSelected(true); // podrazumevano čekirano
            }

            rows.setAll(map.values());

            lblStatus.setText("Učitano: " + rows.size());
        } catch (Exception ex) {
            lblStatus.setText("Greška.");
            FxDialogs.error("Greška", ex.getMessage() == null ? ex.toString() : ex.getMessage());
        }
    }

    @FXML
    public void onOk() {
        List<Long> selected = getSelectedPredmetIds();
        if (selected.isEmpty()) {
            FxDialogs.info("Upis", "Moraš izabrati bar jedan predmet.");
            return;
        }
        ok = true;
        close();
    }

    @FXML
    public void onCancel() {
        ok = false;
        close();
    }

    private void close() {
        Stage st = (Stage) tblPredmeti.getScene().getWindow();
        st.close();
    }

    public boolean isOk() {
        return ok;
    }

    public Long getSelectedProgramId() {
        StudijskiProgramDTO p = cbProgram.getSelectionModel().getSelectedItem();
        return p == null ? null : p.getId();
    }

    public List<Long> getSelectedPredmetIds() {
        return rows.stream()
                .filter(Row::isSelected)
                .map(Row::getPredmetId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }

    private static boolean isBlank(String s) { return s == null || s.trim().isEmpty(); }
    private static String safe(String s) { return s == null ? "" : s; }

    // ==== Row model za tabelu ====
    public static class Row {
        private final Long predmetId;
        private final BooleanProperty selected = new SimpleBooleanProperty(false);
        private final StringProperty sifra = new SimpleStringProperty("");
        private final StringProperty naziv = new SimpleStringProperty("");
        private final StringProperty info = new SimpleStringProperty("");

        public Row(Long predmetId) {
            this.predmetId = predmetId;
        }

        public Long getPredmetId() { return predmetId; }

        public boolean isSelected() { return selected.get(); }
        public void setSelected(boolean v) { selected.set(v); }
        public BooleanProperty selectedProperty() { return selected; }

        public String getSifra() { return sifra.get(); }
        public void setSifra(String v) { sifra.set(v == null ? "" : v); }
        public StringProperty sifraProperty() { return sifra; }

        public String getNaziv() { return naziv.get(); }
        public void setNaziv(String v) { naziv.set(v == null ? "" : v); }
        public StringProperty nazivProperty() { return naziv; }

        public String getInfo() { return info.get(); }
        public void setInfo(String v) { info.set(v == null ? "" : v); }
        public StringProperty infoProperty() { return info; }
    }
}
