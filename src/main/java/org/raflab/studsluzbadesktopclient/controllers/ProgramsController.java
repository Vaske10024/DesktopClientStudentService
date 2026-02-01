package org.raflab.studsluzbadesktopclient.controllers;

import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.TableRow;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import org.raflab.studsluzba.model.dtos.DrziPredmetDTO;
import org.raflab.studsluzba.model.dtos.PredmetOnProgramDTO;
import org.raflab.studsluzbadesktopclient.services.ProgramApi;
import org.raflab.studsluzbadesktopclient.utils.FxDialogs;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class ProgramsController {

    private final ProgramApi api;

    public ProgramsController(ProgramApi api) {
        this.api = api;
    }

    // izbor programa
    @FXML private ComboBox<ProgramChoice> cbProgram;
    @FXML private TextField tfProgramId;
    @FXML private Label lblProgramInfo;

    // predmeti na programu (backend vraća PredmetOnProgramDTO)
    @FXML private TableView<PredmetOnProgramDTO> tblPredmeti;
    @FXML private TableColumn<PredmetOnProgramDTO, Long> colPredmetId;
    @FXML private TableColumn<PredmetOnProgramDTO, String> colSifra;
    @FXML private TableColumn<PredmetOnProgramDTO, String> colPredmetNaziv;
    @FXML private TableColumn<PredmetOnProgramDTO, Integer> colEspb;
    @FXML private TableColumn<PredmetOnProgramDTO, Integer> colSemestar;

    @FXML private TextArea taOpis;

    // add (izaberi DrziPredmet + semestar)
    @FXML private TextField tfDpFilter;
    @FXML private TableView<DrziPredmetDTO> tblDrziPredmeti;
    @FXML private TableColumn<DrziPredmetDTO, Long> colDpAllId;
    @FXML private TableColumn<DrziPredmetDTO, String> colDpAllPredmet;
    @FXML private TableColumn<DrziPredmetDTO, String> colDpAllNastavnik;

    @FXML private TextField tfSemestar;

    // prosek
    @FXML private TextField tfPredmetId;
    @FXML private TextField tfFromYear;
    @FXML private TextField tfToYear;
    @FXML private Label lblProsekTotal;
    @FXML private TableView<AvgRow> tblProsek;

    private final ObservableList<DrziPredmetDTO> dpMaster = FXCollections.observableArrayList();
    private final FilteredList<DrziPredmetDTO> dpFiltered = new FilteredList<>(dpMaster, p -> true);

    @FXML
    public void initialize() {
        // program choices (kao pre)
        cbProgram.setItems(FXCollections.observableArrayList(
                new ProgramChoice(2L, "Računarske nauke"),
                new ProgramChoice(4L, "Softversko inženjerstvo")
        ));
        cbProgram.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n != null) {
                tfProgramId.setText(String.valueOf(n.id));
                lblProgramInfo.setText("Izabran program: " + n.name + " (ID=" + n.id + ")");
            }
        });
        cbProgram.getSelectionModel().selectFirst();

        // --- tabela: predmeti na programu ---
        colPredmetId.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getPredmetId()));
        colSifra.setCellValueFactory(c -> new SimpleObjectProperty<>(safe(c.getValue().getSifra())));
        colPredmetNaziv.setCellValueFactory(c -> new SimpleObjectProperty<>(safe(c.getValue().getNaziv())));
        colEspb.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getEspb()));
        colSemestar.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getSemestar()));

        // selection -> opis
        tblPredmeti.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n == null) {
                taOpis.setText("");
                return;
            }
            StringBuilder sb = new StringBuilder();
            sb.append(n.getSifra()).append(" - ").append(n.getNaziv()).append("\n\n");
            sb.append("Predmet ID: ").append(n.getPredmetId()).append("\n");
            sb.append("Semestar: ").append(n.getSemestar()).append("\n");
            sb.append("ESPB: ").append(n.getEspb()).append("\n\n");
            sb.append("Opis:\n").append(n.getOpis() == null ? "" : n.getOpis());
            taOpis.setText(sb.toString());
        });

        // double-click -> prebaci predmetId u Prosek tab
        tblPredmeti.setRowFactory(tv -> {
            TableRow<PredmetOnProgramDTO> row = new TableRow<>();
            row.setOnMouseClicked(ev -> {
                if (ev.getClickCount() == 2 && !row.isEmpty()) {
                    PredmetOnProgramDTO p = row.getItem();
                    if (p != null && p.getPredmetId() != null) {
                        tfPredmetId.setText(String.valueOf(p.getPredmetId()));
                        if (txt(tfFromYear) == null) tfFromYear.setText("2018");
                        if (txt(tfToYear) == null) tfToYear.setText("2025");
                        FxDialogs.info("Prosek", "Predmet ID prebačen u tab 'Prosek': " + p.getPredmetId());
                    }
                }
            });
            return row;
        });

        // --- tabela svih DrziPredmet-a (za izbor) ---
        colDpAllId.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getId()));
        colDpAllPredmet.setCellValueFactory(c -> new SimpleObjectProperty<>(safe(c.getValue().getPredmetNaziv())));
        colDpAllNastavnik.setCellValueFactory(c -> new SimpleObjectProperty<>(safe(c.getValue().getNastavnikImePrezime())));

        tblDrziPredmeti.setItems(dpFiltered);

        // filter input
        tfDpFilter.textProperty().addListener((obs, o, n) -> applyDpFilter(n));

        // prosek table init
        tblProsek.setItems(FXCollections.observableArrayList());

        // inicijalno
        loadDrziPredmeti();
        loadPredmeti();
    }

    @FXML
    public void loadDrziPredmeti() {
        try {
            List<DrziPredmetDTO> list = api.sviDrziPredmeti();
            dpMaster.setAll(list);
            applyDpFilter(txt(tfDpFilter));
        } catch (Exception ex) {
            FxDialogs.error("Greška", ex.getMessage());
        }
    }

    private void applyDpFilter(String filter) {
        String f = (filter == null) ? "" : filter.trim().toLowerCase();
        dpFiltered.setPredicate(dp -> {
            if (dp == null) return false;
            if (f.isBlank()) return true;
            String a = (dp.getPredmetNaziv() == null ? "" : dp.getPredmetNaziv().toLowerCase());
            String b = (dp.getNastavnikImePrezime() == null ? "" : dp.getNastavnikImePrezime().toLowerCase());
            String c = (dp.getId() == null ? "" : String.valueOf(dp.getId()));
            return a.contains(f) || b.contains(f) || c.contains(f);
        });
    }

    @FXML
    public void loadPredmeti() {
        try {
            Long programId = resolveProgramId();
            List<PredmetOnProgramDTO> list = api.predmetiNaProgramu(programId);
            tblPredmeti.setItems(FXCollections.observableArrayList(list));
        } catch (Exception ex) {
            FxDialogs.error("Greška", ex.getMessage());
        }
    }

    /**
     * Dodavanje: biraš DrziPredmet, unosiš semestar,
     * client dohvaća PredmetDTO po predmetId da dobije "sifra",
     * pa šalje ProgramPredmetCreateRequest na /api/program/{id}/predmeti/add
     */
    @FXML
    public void addPredmetNaProgram() {
        try {
            Long programId = resolveProgramId();

            DrziPredmetDTO selected = tblDrziPredmeti.getSelectionModel().getSelectedItem();
            if (selected == null) {
                FxDialogs.info("Validacija", "Moraš izabrati 'Drži predmet' iz liste.");
                return;
            }

            Integer semestar = intReq(tfSemestar, "Semestar je obavezan (1..8).");
            if (semestar < 1 || semestar > 8) {
                FxDialogs.info("Validacija", "Semestar mora biti u opsegu 1..8.");
                return;
            }

            Long id = api.addIzabraniDrziPredmetNaProgram(programId, selected, semestar);

            FxDialogs.info("OK", "Predmet dodat na program. ID veze: " + id);

            clearAddForm();
            loadPredmeti();

        } catch (Exception ex) {
            FxDialogs.error("Greška", ex.getMessage());
        }
    }

    @FXML
    public void calcProsekTable() {
        try {
            Long predmetId = Long.parseLong(txtReq(tfPredmetId, "Unesi Predmet ID."));
            int fromYear = Integer.parseInt(txtReq(tfFromYear, "Unesi od godine."));
            int toYear = Integer.parseInt(txtReq(tfToYear, "Unesi do godine."));

            if (fromYear > toYear) {
                FxDialogs.info("Validacija", "Od godine mora biti <= do godine.");
                return;
            }

            List<AvgRow> rows = new ArrayList<>();
            for (int y = fromYear; y <= toYear; y++) {
                Double avg = api.prosekZaPredmetURasponu(predmetId, y, y);
                rows.add(new AvgRow(y, avg == null ? 0.0 : avg));
            }

            tblProsek.setItems(FXCollections.observableArrayList(rows));

            Double total = api.prosekZaPredmetURasponu(predmetId, fromYear, toYear);
            lblProsekTotal.setText("Ukupan prosek (" + fromYear + "-" + toYear + "): " +
                    String.format("%.2f", total == null ? 0.0 : total));

        } catch (Exception ex) {
            FxDialogs.error("Greška", ex.getMessage());
        }
    }

    @FXML
    public void prosekReport() {
        try {
            Long predmetId = Long.parseLong(txtReq(tfPredmetId, "Unesi Predmet ID."));
            int fromYear = Integer.parseInt(txtReq(tfFromYear, "Unesi od godine."));
            int toYear = Integer.parseInt(txtReq(tfToYear, "Unesi do godine."));

            if (fromYear > toYear) {
                FxDialogs.info("Validacija", "Od godine mora biti <= do godine.");
                return;
            }

            Double prosekTotal = api.prosekZaPredmetURasponu(predmetId, fromYear, toYear);
            if (prosekTotal == null) prosekTotal = 0.0;

            List<AvgRow> rows = new ArrayList<>();
            for (int y = fromYear; y <= toYear; y++) {
                Double avg = api.prosekZaPredmetURasponu(predmetId, y, y);
                rows.add(new AvgRow(y, avg == null ? 0.0 : avg));
            }

            InputStream jrxml = getClass().getResourceAsStream("/fxml/reports/prosek_predmet.jrxml");
            if (jrxml == null) {
                FxDialogs.error("Nema šablona", "Nije pronađen /fxml/reports/prosek_predmet.jrxml");
                return;
            }

            JasperReport report = JasperCompileManager.compileReport(jrxml);

            var params = new HashMap<String, Object>();
            params.put("PREDMET_ID", predmetId);
            params.put("FROM_YEAR", fromYear);
            params.put("TO_YEAR", toYear);
            params.put("PROSEK", prosekTotal);

            JasperPrint jp = JasperFillManager.fillReport(
                    report,
                    params,
                    new JRBeanCollectionDataSource(rows)
            );

            String out = "prosek_predmet_" + predmetId + "_" + fromYear + "_" + toYear + ".pdf";
            JasperExportManager.exportReportToPdfFile(jp, out);

            FxDialogs.info("PDF", "Generisan: " + out);

        } catch (Exception ex) {
            FxDialogs.error("Greška", ex.getMessage());
        }
    }



    private Long resolveProgramId() {
        String s = txt(tfProgramId);
        if (s == null || s.isBlank()) {
            ProgramChoice c = cbProgram == null ? null : cbProgram.getSelectionModel().getSelectedItem();
            if (c != null) return c.id;
            throw new IllegalArgumentException("Nije izabran program.");
        }
        return Long.parseLong(s.trim());
    }

    private void clearAddForm() {
        if (tfSemestar != null) tfSemestar.clear();
        if (tfDpFilter != null) tfDpFilter.clear();
        if (tblDrziPredmeti != null) tblDrziPredmeti.getSelectionModel().clearSelection();
    }

    private static String txt(TextField tf) {
        if (tf == null) return null;
        String s = tf.getText();
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    private static String txtReq(TextField tf, String msg) {
        String s = txt(tf);
        if (s == null) throw new IllegalArgumentException(msg);
        return s;
    }

    private static Integer intReq(TextField tf, String msg) {
        String s = txt(tf);
        if (s == null) throw new IllegalArgumentException(msg);
        return Integer.parseInt(s);
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }

    // ---- helper klase (za UI) ----

    public static final class ProgramChoice {
        public final Long id;
        public final String name;

        public ProgramChoice(Long id, String name) {
            this.id = id;
            this.name = name;
        }

        @Override
        public String toString() {
            return name + " (ID=" + id + ")";
        }
    }

    public static final class AvgRow {
        private final SimpleIntegerProperty year = new SimpleIntegerProperty();
        private final SimpleDoubleProperty avg = new SimpleDoubleProperty();

        public AvgRow(int year, double avg) {
            this.year.set(year);
            this.avg.set(avg);
        }

        public int getYear() { return year.get(); }
        public double getAvg() { return avg.get(); }
    }
}
