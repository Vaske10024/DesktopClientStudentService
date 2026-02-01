package org.raflab.studsluzbadesktopclient.controllers;

import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.control.TableRow;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import org.raflab.studsluzba.model.dtos.*;
import org.raflab.studsluzbadesktopclient.services.StudentApi;
import org.raflab.studsluzbadesktopclient.services.StudProgramService;
import org.raflab.studsluzbadesktopclient.utils.FxDialogs;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Component
public class StudentsAdminController {

    private final StudentApi api;
    private final StudProgramService studProgramService;

    public StudentsAdminController(StudentApi api, StudProgramService studProgramService) {
        this.api = api;
        this.studProgramService = studProgramService;
    }

    // ===== TAB 1: Novi student =====
    @FXML private TextField tfIme;
    @FXML private TextField tfPrezime;
    @FXML private TextField tfSrednjeIme;
    @FXML private TextField tfJmbg;
    @FXML private DatePicker dpDatumRodjenja;
    @FXML private TextField tfMestoRodjenja;
    @FXML private TextField tfMestoPrebivalista;
    @FXML private TextField tfDrzavaRodjenja;
    @FXML private TextField tfDrzavljanstvo;
    @FXML private TextField tfNacionalnost;
    @FXML private ComboBox<String> cbPol;
    @FXML private TextField tfAdresa;
    @FXML private TextField tfTelMob;
    @FXML private TextField tfTelFix;
    @FXML private TextField tfEmailFak;
    @FXML private TextField tfEmailPriv;
    @FXML private TextField tfBrLk;
    @FXML private TextField tfLkIzdao;
    @FXML private TextField tfMestoStanovanja;
    @FXML private TextField tfAdresaStanowania; // (ako pogreši id, neće se injektovati)
    @FXML private TextField tfAdresaStanovanja; // ispravan id iz FXML-a

    // ===== TAB 2: Indeksi =====
    @FXML private TextField tfFilter;

    @FXML private TableView<StudentPodaciResponse> tblStudents;
    @FXML private TableColumn<StudentPodaciResponse, Long> colStudId;
    @FXML private TableColumn<StudentPodaciResponse, String> colStudIme;
    @FXML private TableColumn<StudentPodaciResponse, String> colStudPrezime;
    @FXML private TableColumn<StudentPodaciResponse, String> colStudEmail;

    @FXML private TableView<StudentIndeksResponse> tblIndeksi;
    @FXML private TableColumn<StudentIndeksResponse, Long> colIndeksId;
    @FXML private TableColumn<StudentIndeksResponse, String> colIndeksLabel;
    @FXML private TableColumn<StudentIndeksResponse, String> colIndeksFin;
    @FXML private TableColumn<StudentIndeksResponse, Boolean> colIndeksAkt;
    @FXML private TableColumn<StudentIndeksResponse, String> colIndeksVaziOd;

    @FXML private Button btnAddIndeks;

    private List<StudentPodaciResponse> allStudentsCache = new ArrayList<>();

    @FXML
    public void initialize() {
        // TAB1
        if (cbPol != null) {
            cbPol.setItems(FXCollections.observableArrayList("M", "Z"));
            cbPol.getSelectionModel().selectFirst();
        }

        // TAB2 - studenti tabela
        if (tblStudents != null) {
            colStudId.setCellValueFactory(new PropertyValueFactory<>("id"));
            colStudIme.setCellValueFactory(new PropertyValueFactory<>("ime"));
            colStudPrezime.setCellValueFactory(new PropertyValueFactory<>("prezime"));
            colStudEmail.setCellValueFactory(new PropertyValueFactory<>("emailFakultetski"));

            tblStudents.setItems(FXCollections.observableArrayList());

            // dupli klik => učitaj indekse
            tblStudents.setRowFactory(tv -> {
                TableRow<StudentPodaciResponse> row = new TableRow<>();
                row.setOnMouseClicked(ev -> {
                    if (ev.getClickCount() == 2 && !row.isEmpty()) {
                        loadIndeksiFor(row.getItem());
                    }
                });
                return row;
            });

            // single-select promena => učitaj indekse
            tblStudents.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
                if (n != null) loadIndeksiFor(n);
                else tblIndeksi.getItems().clear();
            });
        }

        // TAB2 - indeksi tabela
        if (tblIndeksi != null) {
            colIndeksId.setCellValueFactory(new PropertyValueFactory<>("id"));
            colIndeksLabel.setCellValueFactory(cd -> {
                StudentIndeksResponse si = cd.getValue();
                if (si == null) return new SimpleStringProperty("");
                return new SimpleStringProperty(si.getStudProgramOznaka() + " " + si.getGodina() + "/" + si.getBroj());
            });
            colIndeksFin.setCellValueFactory(new PropertyValueFactory<>("nacinFinansiranja"));
            colIndeksAkt.setCellValueFactory(cd -> new SimpleBooleanProperty(cd.getValue() != null && cd.getValue().isAktivan()));
            colIndeksVaziOd.setCellValueFactory(cd -> {
                var v = cd.getValue() == null ? null : cd.getValue().getVaziOd();
                return new SimpleStringProperty(v == null ? "" : v.toString());
            });

            tblIndeksi.setItems(FXCollections.observableArrayList());
        }

        // filter
        if (tfFilter != null) {
            tfFilter.textProperty().addListener((obs, o, n) -> applyFilter());
        }

        // inicijalno učitaj studente
        try {
            refreshStudents();
        } catch (Exception ignored) { }
    }

    // ================= TAB 1 handlers =================

    @FXML
    public void onSaveStudent() {
        try {
            // obavezno po DTO: ime, prezime, srednjeIme, datumRodjenja, mestoPrebivalista, drzavljanstvo, pol, adresa, fakultetskiEmail :contentReference[oaicite:5]{index=5}
            String ime = blankToNull(tfIme);
            String prezime = blankToNull(tfPrezime);
            String srednjeIme = blankToNull(tfSrednjeIme);
            LocalDate datumRodj = dpDatumRodjenja == null ? null : dpDatumRodjenja.getValue();
            String mestoPreb = blankToNull(tfMestoPrebivalista);
            String drzavlj = blankToNull(tfDrzavljanstvo);
            String adresa = blankToNull(tfAdresa);
            String emailFak = blankToNull(tfEmailFak);

            String polStr = (cbPol == null) ? null : cbPol.getSelectionModel().getSelectedItem();
            Character pol = (polStr == null || polStr.isBlank()) ? null : polStr.trim().charAt(0);

            if (ime == null || prezime == null || srednjeIme == null || datumRodj == null
                    || mestoPreb == null || drzavlj == null || pol == null
                    || adresa == null || emailFak == null) {
                FxDialogs.info("Novi student", "Popuni sva obavezna (*) polja.");
                return;
            }

            StudentPodaciRequest req = new StudentPodaciRequest();
            req.setIme(ime);
            req.setPrezime(prezime);
            req.setSrednjeIme(srednjeIme);
            req.setJmbg(blankToNull(tfJmbg));
            req.setDatumRodjenja(datumRodj);
            req.setMestoRodjenja(blankToNull(tfMestoRodjenja));
            req.setMestoPrebivalista(mestoPreb);
            req.setDrzavaRodjenja(blankToNull(tfDrzavaRodjenja));
            req.setDrzavljanstvo(drzavlj);
            req.setNacionalnost(blankToNull(tfNacionalnost));
            req.setPol(pol);
            req.setAdresa(adresa);
            req.setBrojTelefonaMobilni(blankToNull(tfTelMob));
            req.setBrojTelefonaFiksni(blankToNull(tfTelFix));
            req.setFakultetskiEmail(emailFak);
            req.setPrivatniEmail(blankToNull(tfEmailPriv));
            req.setBrojLicneKarte(blankToNull(tfBrLk));
            req.setLicnuKartuIzdao(blankToNull(tfLkIzdao));
            req.setMestoStanovanja(blankToNull(tfMestoStanovanja));
            req.setAdresaStanovanja(blankToNull(tfAdresaStanovanja));

            // POST /api/student/add :contentReference[oaicite:6]{index=6}
            Long id = api.addStudentPodaci(req);

            FxDialogs.info("Novi student", "Student sačuvan. ID=" + id);

            // osveži listu u indeks tab-u
            refreshStudents();

            // reset forme
            onResetStudentForm();

        } catch (Exception ex) {
            FxDialogs.error("Greška", ex.getMessage());
        }
    }

    @FXML
    public void onResetStudentForm() {
        safeClear(tfIme);
        safeClear(tfPrezime);
        safeClear(tfSrednjeIme);
        safeClear(tfJmbg);
        if (dpDatumRodjenja != null) dpDatumRodjenja.setValue(null);
        safeClear(tfMestoRodjenja);
        safeClear(tfMestoPrebivalista);
        safeClear(tfDrzavaRodjenja);
        safeClear(tfDrzavljanstvo);
        safeClear(tfNacionalnost);
        if (cbPol != null) cbPol.getSelectionModel().selectFirst();
        safeClear(tfAdresa);
        safeClear(tfTelMob);
        safeClear(tfTelFix);
        safeClear(tfEmailFak);
        safeClear(tfEmailPriv);
        safeClear(tfBrLk);
        safeClear(tfLkIzdao);
        safeClear(tfMestoStanovanja);
        safeClear(tfAdresaStanovanja);
    }

    // ================= TAB 2 handlers =================

    @FXML
    public void onRefreshStudents() {
        try {
            refreshStudents();
        } catch (Exception ex) {
            FxDialogs.error("Greška", ex.getMessage());
        }
    }

    @FXML
    public void onAddIndeks() {
        try {
            StudentPodaciResponse sel = (tblStudents == null) ? null : tblStudents.getSelectionModel().getSelectedItem();
            if (sel == null || sel.getId() == null) {
                FxDialogs.info("Indeksi", "Izaberi studenta iz liste levo.");
                return;
            }

            Optional<StudentIndeksRequest> reqOpt = showAddIndeksDialog(sel);
            if (reqOpt.isEmpty()) return;

            // POST /api/student/saveindeks :contentReference[oaicite:7]{index=7}
            Long indeksId = api.saveIndeks(reqOpt.get());
            FxDialogs.info("Indeksi", "Indeks sačuvan. ID=" + indeksId);

            loadIndeksiFor(sel);

        } catch (Exception ex) {
            FxDialogs.error("Greška", ex.getMessage());
        }
    }

    // ================= internal helpers =================

    private void refreshStudents() {
        // GET /api/student/all :contentReference[oaicite:8]{index=8}
        List<StudentPodaciResponse> list = api.allPodaci();
        allStudentsCache = (list == null) ? new ArrayList<>() : new ArrayList<>(list);
        applyFilter();
    }

    private void applyFilter() {
        if (tblStudents == null) return;

        String q = (tfFilter == null || tfFilter.getText() == null) ? "" : tfFilter.getText().trim().toLowerCase();
        if (q.isEmpty()) {
            tblStudents.getItems().setAll(allStudentsCache);
            return;
        }

        List<StudentPodaciResponse> filtered = allStudentsCache.stream().filter(s -> {
            if (s == null) return false;
            return contains(s.getIme(), q)
                    || contains(s.getPrezime(), q)
                    || contains(s.getEmailFakultetski(), q)
                    || contains(s.getEmailPrivatni(), q)
                    || contains(s.getJmbg(), q);
        }).toList();

        tblStudents.getItems().setAll(filtered);
    }

    private void loadIndeksiFor(StudentPodaciResponse student) {
        if (student == null || student.getId() == null) return;

        // GET /api/student/indeksi/{idStudentPodaci} :contentReference[oaicite:9]{index=9}
        List<StudentIndeksResponse> indeksi = api.getIndeksiForStudentPodaci(student.getId());
        tblIndekiSafeSet(indeksi);
    }

    private void tblIndekiSafeSet(List<StudentIndeksResponse> indeksi) {
        if (tblIndeksi == null) return;
        tblIndeksi.getItems().setAll(indeksi == null ? List.of() : indeksi);
    }

    private Optional<StudentIndeksRequest> showAddIndeksDialog(StudentPodaciResponse student) {
        Dialog<StudentIndeksRequest> dlg = new Dialog<>();
        dlg.setTitle("Dodaj indeks");
        dlg.setHeaderText("Student: " + nvl(student.getIme()) + " " + nvl(student.getPrezime()) + " (ID=" + student.getId() + ")");

        ButtonType okType = new ButtonType("Sačuvaj", ButtonBar.ButtonData.OK_DONE);
        dlg.getDialogPane().getButtonTypes().addAll(okType, ButtonType.CANCEL);

        List<StudijskiProgramDTO> programi;
        try {
            programi = studProgramService.getSudijskiProgramiSorted();
        } catch (Exception e) {
            programi = List.of();
        }
        if (programi == null) programi = List.of();

        ComboBox<StudijskiProgramDTO> cbProgram = new ComboBox<>();
        cbProgram.setItems(FXCollections.observableArrayList(programi));
        cbProgram.setPrefWidth(360);
        cbProgram.setConverter(new StringConverter<>() {
            @Override public String toString(StudijskiProgramDTO p) {
                if (p == null) return "";
                return (p.getOznaka() == null ? "" : p.getOznaka()) + " - " + (p.getNaziv() == null ? "" : p.getNaziv());
            }
            @Override public StudijskiProgramDTO fromString(String s) { return null; }
        });
        if (!programi.isEmpty()) cbProgram.getSelectionModel().select(0);

        TextField tfGodina = new TextField(String.valueOf(LocalDate.now().getYear()));
        tfGodina.setPromptText("npr. 2025");

        ComboBox<String> cbFin = new ComboBox<>();
        cbFin.setItems(FXCollections.observableArrayList("BUDZET", "SAMOFINANSIRANJE"));
        cbFin.setEditable(true);
        cbFin.getSelectionModel().selectFirst();

        CheckBox chkAktivan = new CheckBox("Aktivan");
        chkAktivan.setSelected(true);

        DatePicker dpVaziOd = new DatePicker(LocalDate.now());

        GridPane gp = new GridPane();
        gp.setHgap(10);
        gp.setVgap(10);

        gp.addRow(0, new Label("Studijski program:"), cbProgram);
        gp.addRow(1, new Label("Godina upisa:"), tfGodina);
        gp.addRow(2, new Label("Finansiranje:"), cbFin);
        gp.addRow(3, new Label("Važi od:"), dpVaziOd);
        gp.addRow(4, new Label(""), chkAktivan);

        VBox box = new VBox(10, gp);
        dlg.getDialogPane().setContent(box);

        Node okBtn = dlg.getDialogPane().lookupButton(okType);
        okBtn.addEventFilter(javafx.event.ActionEvent.ACTION, ev -> {
            if (cbProgram.getSelectionModel().getSelectedItem() == null) {
                FxDialogs.info("Indeks", "Izaberi studijski program.");
                ev.consume();
                return;
            }
            Integer godina = tryParseInt(tfGodina.getText());
            if (godina == null || godina < 2000 || godina > 2100) {
                FxDialogs.info("Indeks", "Unesi ispravnu godinu (npr. 2025).");
                ev.consume();
                return;
            }
        });

        dlg.setResultConverter(bt -> {
            if (bt != okType) return null;

            StudijskiProgramDTO pr = cbProgram.getSelectionModel().getSelectedItem();
            Integer godina = tryParseInt(tfGodina.getText());
            if (pr == null || pr.getOznaka() == null || godina == null) return null;

            StudentIndeksRequest req = new StudentIndeksRequest();
            req.setId(null);
            req.setBroj(0); // server računa sledeći broj indeksa :contentReference[oaicite:10]{index=10}
            req.setGodina(godina);
            req.setStudProgramOznaka(pr.getOznaka());
            req.setNacinFinansiranja(cbFin.getEditor().getText());
            req.setAktivan(chkAktivan.isSelected());
            req.setVaziOd(dpVaziOd.getValue());

            // bitno: server traži req.student.id :contentReference[oaicite:11]{index=11}
            StudentPodaciResponse sRef = new StudentPodaciResponse();
            sRef.setId(student.getId());
            req.setStudent(sRef);

            req.setOstvarenoEspb(0);
            req.setStudijskiProgram(null);

            return req;
        });

        return dlg.showAndWait();
    }

    private static void safeClear(TextField tf) {
        if (tf != null) tf.clear();
    }

    private static boolean contains(String s, String q) {
        return s != null && s.toLowerCase().contains(q);
    }

    private static String blankToNull(TextField tf) {
        if (tf == null) return null;
        String s = tf.getText();
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    private static Integer tryParseInt(String s) {
        if (s == null) return null;
        String t = s.trim();
        if (t.isEmpty()) return null;
        try { return Integer.parseInt(t); } catch (Exception e) { return null; }
    }

    private static String nvl(String s) { return s == null ? "" : s; }
}
