package org.raflab.studsluzbadesktopclient.controllers;

import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import org.raflab.studsluzba.model.dtos.*;
import org.raflab.studsluzbadesktopclient.services.ExamApi;
import org.raflab.studsluzbadesktopclient.utils.FxDialogs;
import org.raflab.studsluzbadesktopclient.utils.ZapisnikRow;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Component
public class ExamsController {

    private final ExamApi api;

    public ExamsController(ExamApi api) { this.api = api; }

    @FXML private DatePicker dpRokStart;
    @FXML private DatePicker dpRokEnd;
    @FXML private TextField tfSgId;

    @FXML private ListView<IspitniRokDTO> lvRokovi;
    @FXML private ListView<IspitDTO> lvIspiti;

    @FXML private Label lblIspitInfo;

    @FXML private TextField tfPredmetId;
    @FXML private TextField tfNastavnikId;
    @FXML private DatePicker dpIspitDatum;
    @FXML private TextField tfIspitVreme;

    @FXML private TableView<PrijavaResponseDTO> tblPrijave;
    @FXML private TableColumn<PrijavaResponseDTO, Long> colPrijavaId;
    @FXML private TableColumn<PrijavaResponseDTO, Long> colPrijavaIndeks;
    @FXML private TableColumn<PrijavaResponseDTO, String> colPrijavaSp;
    @FXML private TableColumn<PrijavaResponseDTO, Integer> colPrijavaGod;
    @FXML private TableColumn<PrijavaResponseDTO, Integer> colPrijavaBroj;
    @FXML private TableColumn<PrijavaResponseDTO, String> colPrijavaIme;
    @FXML private TableColumn<PrijavaResponseDTO, String> colPrijavaPrezime;
    @FXML private TableColumn<PrijavaResponseDTO, Integer> colPrijavaPred;
    @FXML private TableColumn<PrijavaResponseDTO, Integer> colPrijavaIspit;
    @FXML private TableColumn<PrijavaResponseDTO, Integer> colPrijavaUkupno;
    @FXML private TableColumn<PrijavaResponseDTO, Integer> colPrijavaOcena;

    @FXML private TableView<IspitRezultatDTO> tblRezultati;
    @FXML private TableColumn<IspitRezultatDTO, String> colRezSp;
    @FXML private TableColumn<IspitRezultatDTO, Integer> colRezGod;
    @FXML private TableColumn<IspitRezultatDTO, Integer> colRezBroj;
    @FXML private TableColumn<IspitRezultatDTO, String> colRezIme;
    @FXML private TableColumn<IspitRezultatDTO, String> colRezPrezime;
    @FXML private TableColumn<IspitRezultatDTO, Integer> colRezUkupno;
    @FXML private TableColumn<IspitRezultatDTO, Integer> colRezOcena;
    @FXML private TableColumn<IspitRezultatDTO, Boolean> colRezIzasao;
    @FXML private TableColumn<IspitRezultatDTO, Boolean> colRezPonisteno;

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("H:mm");

    @FXML private ComboBox<DrziPredmetLiteDTO> cbDrziPredmet;

    @FXML
    public void initialize() {
        setupListViews();
        setupTables();
        reloadRokovi();

        // učitaj drži-predmete za kreiranje ispita
        try {
            cbDrziPredmet.setItems(FXCollections.observableArrayList(api.sviDrziPredmeti()));

            cbDrziPredmet.setCellFactory(lv -> new ListCell<>() {
                @Override protected void updateItem(DrziPredmetLiteDTO item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(empty || item == null ? null : item.toString());
                }
            });
            cbDrziPredmet.setButtonCell(new ListCell<>() {
                @Override protected void updateItem(DrziPredmetLiteDTO item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(empty || item == null ? "" : item.toString());
                }
            });

        } catch (Exception ex) {
            FxDialogs.error("Greška", ex.getMessage() == null ? ex.toString() : ex.getMessage());
        }

        lvRokovi.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n != null) reloadIspitiZaRok(n.getId());
        });

        lvIspiti.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> refreshDetails());
    }



    private void setupListViews() {
        lvRokovi.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(IspitniRokDTO item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); return; }
                setText("ID " + item.getId()
                        + " • " + item.getDatumPocetka() + " - " + item.getDatumZavrsetka());
            }
        });

        lvIspiti.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(IspitDTO item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); return; }
                setText(item.toString());
            }
        });
    }

    private void setupTables() {
        // Prijave
        colPrijavaId.setCellValueFactory(cd -> new SimpleObjectProperty<>(cd.getValue().getId()));
        colPrijavaIndeks.setCellValueFactory(cd -> new SimpleObjectProperty<>(
                cd.getValue().getStudent() == null ? null : cd.getValue().getStudent().getIndeksId()
        ));
        colPrijavaSp.setCellValueFactory(cd -> new SimpleObjectProperty<>(
                cd.getValue().getStudent() == null ? "" : cd.getValue().getStudent().getStudProgramOznaka()
        ));
        colPrijavaGod.setCellValueFactory(cd -> new SimpleObjectProperty<>(
                cd.getValue().getStudent() == null ? null : cd.getValue().getStudent().getGodina()
        ));
        colPrijavaBroj.setCellValueFactory(cd -> new SimpleObjectProperty<>(
                cd.getValue().getStudent() == null ? null : cd.getValue().getStudent().getBroj()
        ));
        colPrijavaIme.setCellValueFactory(cd -> new SimpleObjectProperty<>(
                cd.getValue().getStudent() == null ? "" : cd.getValue().getStudent().getIme()
        ));
        colPrijavaPrezime.setCellValueFactory(cd -> new SimpleObjectProperty<>(
                cd.getValue().getStudent() == null ? "" : cd.getValue().getStudent().getPrezime()
        ));
        colPrijavaPred.setCellValueFactory(cd -> new SimpleObjectProperty<>(cd.getValue().getPredispitniPoeni()));
        colPrijavaIspit.setCellValueFactory(cd -> new SimpleObjectProperty<>(cd.getValue().getIspitniPoeni()));
        colPrijavaUkupno.setCellValueFactory(cd -> new SimpleObjectProperty<>(cd.getValue().getUkupnoPoena()));
        colPrijavaOcena.setCellValueFactory(cd -> new SimpleObjectProperty<>(cd.getValue().getOcena()));

        // Rezultati
        colRezSp.setCellValueFactory(cd -> new SimpleObjectProperty<>(
                cd.getValue().getStudent() == null ? "" : cd.getValue().getStudent().getStudProgramOznaka()
        ));
        colRezGod.setCellValueFactory(cd -> new SimpleObjectProperty<>(
                cd.getValue().getStudent() == null ? null : cd.getValue().getStudent().getGodina()
        ));
        colRezBroj.setCellValueFactory(cd -> new SimpleObjectProperty<>(
                cd.getValue().getStudent() == null ? null : cd.getValue().getStudent().getBroj()
        ));
        colRezIme.setCellValueFactory(cd -> new SimpleObjectProperty<>(
                cd.getValue().getStudent() == null ? "" : cd.getValue().getStudent().getIme()
        ));
        colRezPrezime.setCellValueFactory(cd -> new SimpleObjectProperty<>(
                cd.getValue().getStudent() == null ? "" : cd.getValue().getStudent().getPrezime()
        ));
        colRezUkupno.setCellValueFactory(cd -> new SimpleObjectProperty<>(cd.getValue().getUkupniPoeni()));
        colRezOcena.setCellValueFactory(cd -> new SimpleObjectProperty<>(cd.getValue().getOcena()));
        colRezIzasao.setCellValueFactory(cd -> new SimpleObjectProperty<>(cd.getValue().isIzasao()));
        colRezPonisteno.setCellValueFactory(cd -> new SimpleObjectProperty<>(cd.getValue().isPonisteno()));
    }

    @FXML
    public void reloadRokovi() {
        try {
            lvRokovi.setItems(FXCollections.observableArrayList(api.sviRokovi()));
            lvIspiti.setItems(FXCollections.observableArrayList());
            tblPrijave.setItems(FXCollections.observableArrayList());
            tblRezultati.setItems(FXCollections.observableArrayList());
            lblIspitInfo.setText("Izaberi ispit...");
        } catch (Exception ex) {
            FxDialogs.error("Greška", ex.getMessage());
        }
    }

    private void reloadIspitiZaRok(Long rokId) {
        try {
            lvIspiti.setItems(FXCollections.observableArrayList(api.ispitiURoku(rokId)));
            tblPrijave.setItems(FXCollections.observableArrayList());
            tblRezultati.setItems(FXCollections.observableArrayList());
            lblIspitInfo.setText("Izaberi ispit...");
        } catch (Exception ex) {
            FxDialogs.error("Greška", ex.getMessage());
        }
    }

    @FXML
    public void refreshDetails() {
        IspitDTO ispit = lvIspiti.getSelectionModel().getSelectedItem();
        if (ispit == null || ispit.getId() == null) return;

        lblIspitInfo.setText("Ispit ID " + ispit.getId()
                + " • " + ispit.getDatumOdrzavanja()
                + " " + (ispit.getVremePocetka() == null ? "" : ispit.getVremePocetka())
                + (ispit.isZakljucen() ? " • [ZAKLJUČEN]" : ""));

        try {
            // prijave uvek sortiramo (SP, godina, broj)
            List<PrijavaResponseDTO> prijave = new ArrayList<>(api.prijave(ispit.getId()));
            prijave.sort(prijavaSort());
            tblPrijave.setItems(FXCollections.observableArrayList(prijave));

            // rezultati (server već sortira, ali i ovde možemo da “zakucamo” sort)
            List<IspitRezultatDTO> rez = new ArrayList<>(api.rezultati(ispit.getId()));
            rez.sort(rezultatSort());
            tblRezultati.setItems(FXCollections.observableArrayList(rez));
        } catch (Exception ex) {
            FxDialogs.error("Greška", ex.getMessage());
        }
    }

    @FXML
    public void ucitajRezultate() {
        refreshDetails();
    }

    private Comparator<PrijavaResponseDTO> prijavaSort() {
        return Comparator
                .comparing((PrijavaResponseDTO p) -> safeStr(p.getStudent() == null ? null : p.getStudent().getStudProgramOznaka()))
                .thenComparingInt(p -> p.getStudent() == null ? 0 : p.getStudent().getGodina())
                .thenComparingInt(p -> p.getStudent() == null ? 0 : p.getStudent().getBroj());
    }

    private Comparator<IspitRezultatDTO> rezultatSort() {
        return Comparator
                .comparing((IspitRezultatDTO r) -> safeStr(r.getStudent() == null ? null : r.getStudent().getStudProgramOznaka()))
                .thenComparingInt(r -> r.getStudent() == null ? 0 : r.getStudent().getGodina())
                .thenComparingInt(r -> r.getStudent() == null ? 0 : r.getStudent().getBroj());
    }

    private static String safeStr(String s) { return s == null ? "" : s; }

    @FXML
    public void kreirajRok() {
        try {
            LocalDate start = dpRokStart.getValue();
            LocalDate end = dpRokEnd.getValue();
            if (start == null || end == null) { FxDialogs.info("Rok", "Unesi početak i kraj roka."); return; }

            Long sgId = (tfSgId.getText() == null || tfSgId.getText().isBlank())
                    ? null : Long.parseLong(tfSgId.getText().trim());

            Long id = api.kreirajRok(start, end, sgId);
            FxDialogs.info("OK", "Kreiran rok id=" + id);
            reloadRokovi();
        } catch (Exception ex) {
            FxDialogs.error("Greška", ex.getMessage());
        }
    }

    @FXML
    public void kreirajIspit() {
        try {
            IspitniRokDTO rok = lvRokovi.getSelectionModel().getSelectedItem();
            if (rok == null || rok.getId() == null) {
                FxDialogs.info("Rok", "Izaberi ispitni rok.");
                return;
            }

            DrziPredmetLiteDTO dp = cbDrziPredmet.getSelectionModel().getSelectedItem();
            if (dp == null || dp.getId() == null) {
                FxDialogs.info("Drži predmet", "Izaberi drži-predmet.");
                return;
            }

            LocalDate datum = dpIspitDatum.getValue();
            if (datum == null) { FxDialogs.info("Ispit", "Izaberi datum."); return; }

            LocalTime vreme;
            try { vreme = LocalTime.parse(tfIspitVreme.getText().trim(), TIME_FMT); }
            catch (Exception e) { FxDialogs.info("Vreme", "Unesi vreme u formatu H:mm (npr 9:30)."); return; }

            Long id = api.kreirajIspit(rok.getId(), dp.getId(), datum, vreme);
            FxDialogs.info("OK", "Kreiran ispit id=" + id);

            reloadIspitiZaRok(rok.getId());
        } catch (Exception ex) {
            FxDialogs.error("Greška", ex.getMessage());
        }
    }


    @FXML
    public void prijaviStudenta() {
        IspitDTO ispit = lvIspiti.getSelectionModel().getSelectedItem();
        if (ispit == null || ispit.getId() == null) { FxDialogs.info("Ispit", "Izaberi ispit."); return; }

        TextInputDialog d = new TextInputDialog();
        d.setHeaderText("Unesi studentIndeksId");
        d.showAndWait().ifPresent(idStr -> {
            try {
                Long indeksId = Long.parseLong(idStr.trim());
                PrijavaCreateRequest req = new PrijavaCreateRequest();
                req.setIspitId(ispit.getId());
                req.setStudentIndeksId(indeksId);

                api.prijava(req);
                FxDialogs.info("OK", "Student prijavljen (ako sluša predmet i nije položio).");
                refreshDetails();
            } catch (Exception ex) {
                FxDialogs.error("Greška", ex.getMessage());
            }
        });
    }

    @FXML
    public void ponistiPrijavu() {
        PrijavaResponseDTO pr = tblPrijave.getSelectionModel().getSelectedItem();
        if (pr == null || pr.getId() == null) { FxDialogs.info("Prijava", "Selektuj prijavu."); return; }

        try {
            api.ponisti(pr.getId());
            FxDialogs.info("OK", "Prijava poništena.");
            refreshDetails();
        } catch (Exception ex) {
            FxDialogs.error("Greška", ex.getMessage());
        }
    }

    @FXML
    public void zakljucajIspit() {
        IspitDTO ispit = lvIspiti.getSelectionModel().getSelectedItem();
        if (ispit == null || ispit.getId() == null) { FxDialogs.info("Ispit", "Izaberi ispit."); return; }

        try {
            api.zakljucaj(ispit.getId());
            FxDialogs.info("OK", "Ispit zaključen.");
            refreshDetails();
        } catch (Exception ex) {
            FxDialogs.error("Greška", ex.getMessage());
        }
    }

    @FXML
    public void evidentirajIzlazak() {
        PrijavaResponseDTO pr = tblPrijave.getSelectionModel().getSelectedItem();
        if (pr == null || pr.getId() == null) { FxDialogs.info("Prijava", "Selektuj prijavu."); return; }

        TextInputDialog d = new TextInputDialog("51");
        d.setHeaderText("Osvojeni poeni na ispitu (0..100)");
        d.showAndWait().ifPresent(s -> {
            try {
                int poeni = Integer.parseInt(s.trim());
                IspitIzlazakRequest req = new IspitIzlazakRequest();
                req.setPrijavaId(pr.getId());
                req.setBrojOsvojenihPoena(poeni);

                api.evidentirajIzlazak(req);
                FxDialogs.info("OK", "Evidentiran izlazak.");
                refreshDetails();
            } catch (Exception ex) {
                FxDialogs.error("Greška", ex.getMessage());
            }
        });
    }

    @FXML
    public void azurirajRezultat() {
        PrijavaResponseDTO pr = tblPrijave.getSelectionModel().getSelectedItem();
        if (pr == null || pr.getId() == null) { FxDialogs.info("Prijava", "Selektuj prijavu."); return; }

        TextInputDialog d = new TextInputDialog(pr.getIspitniPoeni() == null ? "0" : String.valueOf(pr.getIspitniPoeni()));
        d.setHeaderText("Unesi ispitne poene (PATCH). Predispit se sabira iz baze.");
        d.showAndWait().ifPresent(s -> {
            try {
                int poeni = Integer.parseInt(s.trim());
                PrijavaResultUpdateRequest req = new PrijavaResultUpdateRequest();
                req.setPrijavaId(pr.getId());
                req.setBrojOsvojenihPoena(poeni);
                req.setIzasao(true);

                api.azurirajRezultat(req);
                FxDialogs.info("OK", "Rezultat ažuriran.");
                refreshDetails();
            } catch (Exception ex) {
                FxDialogs.error("Greška", ex.getMessage());
            }
        });
    }

    @FXML
    public void stampajZapisnik() {
        IspitDTO ispit = lvIspiti.getSelectionModel().getSelectedItem();
        if (ispit == null || ispit.getId() == null) { FxDialogs.info("Ispit", "Izaberi ispit."); return; }

        try {
            // uzmi prijave (one imaju predispit+ispitni+ukupno)
            List<PrijavaResponseDTO> prijave = new ArrayList<>(api.prijave(ispit.getId()));
            prijave.sort(prijavaSort());

            // mapiraj u flat rows za jasper (bez nested polja)
            AtomicInteger rb = new AtomicInteger(1);
            List<ZapisnikRow> rows = prijave.stream().map(p -> {
                StudentLiteDTO s = p.getStudent();
                return new ZapisnikRow(
                        rb.getAndIncrement(),
                        s == null ? "" : s.getStudProgramOznaka(),
                        s == null ? 0 : s.getGodina(),
                        s == null ? 0 : s.getBroj(),
                        s == null ? "" : s.getIme(),
                        s == null ? "" : s.getPrezime(),
                        nvl(p.getPredispitniPoeni()),
                        nvl(p.getIspitniPoeni()),
                        nvl(p.getUkupnoPoena()),
                        nvl(p.getOcena()),
                        p.isPonisteno() ? "[PONIŠTENO] " + safeStr(p.getNapomena()) : safeStr(p.getNapomena())
                );
            }).collect(Collectors.toList());

            InputStream jrxml = getClass().getResourceAsStream("/fxml/reports/zapisnik_ispit.jrxml");
            if (jrxml == null) throw new RuntimeException("Nije pronađen /reports/zapisnik_ispit.jrxml");

            JasperReport report = JasperCompileManager.compileReport(jrxml);

            Map<String, Object> params = new HashMap<>();
            params.put("ISPIT_ID", ispit.getId());
            params.put("DATUM", String.valueOf(ispit.getDatumOdrzavanja()));
            params.put("VREME", ispit.getVremePocetka() == null ? "" : String.valueOf(ispit.getVremePocetka()));

            JasperPrint jp = JasperFillManager.fillReport(report, params, new JRBeanCollectionDataSource(rows));

            String file = "zapisnik_ispit_" + ispit.getId() + ".pdf";
            JasperExportManager.exportReportToPdfFile(jp, file);

            FxDialogs.info("PDF", "Generisan zapisnik: " + file);
        } catch (Exception ex) {
            FxDialogs.error("Greška", ex.getMessage());
            ex.printStackTrace();
        }
    }

    private static Integer nvl(Integer x) { return x == null ? 0 : x; }

}
