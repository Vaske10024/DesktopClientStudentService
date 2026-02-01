package org.raflab.studsluzbadesktopclient.controllers;

import javafx.application.Platform;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import org.raflab.studsluzba.model.dtos.*;
import org.raflab.studsluzbadesktopclient.nav.NavigationService;
import org.raflab.studsluzbadesktopclient.nav.NavigationStateful;
import org.raflab.studsluzbadesktopclient.services.ApiService;

import org.raflab.studsluzbadesktopclient.utils.FxDialogs;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

@Component
public class NastavniciController implements NavigationStateful {

    private final ApiService api;
    private final NastavniciViewState viewState;


    private final NavigationService nav;

    @FXML private TabPane tabPane;

    // --- TAB Nastavnici (search + table)
    @FXML private TextField tfSearchIme;
    @FXML private TextField tfSearchPrezime;

    @FXML private TableView<NastavnikLiteDTO> tableNastavnici;
    @FXML private TableColumn<NastavnikLiteDTO, Long> colNastId;
    @FXML private TableColumn<NastavnikLiteDTO, String> colNastIme;
    @FXML private TableColumn<NastavnikLiteDTO, String> colNastPrezime;
    @FXML private TableColumn<NastavnikLiteDTO, String> colNastEmail;

    @FXML private Label lblNastavniciStatus;

    // --- TAB Nastavnici (form)
    @FXML private TextField tfIme;
    @FXML private TextField tfPrezime;
    @FXML private TextField tfSrednjeIme;
    @FXML private TextField tfEmail;

    @FXML private TextField tfTelefon;
    @FXML private TextField tfAdresa;
    @FXML private DatePicker dpDatumRodjenja;
    @FXML private ChoiceBox<String> cbPol;
    @FXML private TextField tfJmbg;

    @FXML private Label lblNastavnikFormStatus;

    // --- TAB Predmeti (list + filter)
    @FXML private TextField tfPredmetFilter;

    @FXML private TableView<PredmetDTO> tablePredmeti;
    @FXML private TableColumn<PredmetDTO, Long> colPredId;
    @FXML private TableColumn<PredmetDTO, String> colPredSifra;
    @FXML private TableColumn<PredmetDTO, String> colPredNaziv;
    @FXML private TableColumn<PredmetDTO, Integer> colPredEspb;
    @FXML private TableColumn<PredmetDTO, String> colPredProgram;

    @FXML private Label lblPredmetiStatus;

    // --- TAB Predmeti (form)
    @FXML private TextField tfSifra;
    @FXML private TextField tfNaziv;
    @FXML private TextField tfEspb;
    @FXML private TextField tfProgramId;
    @FXML private TextArea taOpis;
    @FXML private CheckBox cbObavezan;

    @FXML private Label lblPredmetFormStatus;

    // --- TAB Drzi predmet
    @FXML private ComboBox<PredmetDTO> cbDrziPredmet;
    @FXML private ComboBox<NastavnikLiteDTO> cbDrziNastavnik;
    @FXML private TextField tfSkolskaGodinaId;

    @FXML private TableView<DrziPredmetLiteDTO> tableDrziPredmet;
    @FXML private TableColumn<DrziPredmetLiteDTO, Long> colDrziId;
    @FXML private TableColumn<DrziPredmetLiteDTO, String> colDrziPredmet;
    @FXML private TableColumn<DrziPredmetLiteDTO, String> colDrziNastavnik;
    @FXML private TableColumn<DrziPredmetLiteDTO, Void> colDrziAkcije;

    @FXML private Label lblDrziStatus;

    private final ObservableList<NastavnikLiteDTO> nastavnici = FXCollections.observableArrayList();
    private final ObservableList<PredmetDTO> predmeti = FXCollections.observableArrayList();
    private final ObservableList<DrziPredmetLiteDTO> drziPredmet = FXCollections.observableArrayList();

    private FilteredList<PredmetDTO> predmetiFiltered;

    public NastavniciController(ApiService api, NastavniciViewState viewState, NavigationService nav) {
        this.api = api;
        this.viewState = viewState;
        this.nav = nav;
    }


    @FXML
    public void initialize() {
        // default tab (fallback) – bez Platform.runLater da ne pregazi applyState iz NavigationService
        int initial = viewState == null ? 0 : viewState.getInitialTabIndex();
        if (tabPane != null) {
            tabPane.getSelectionModel().select(initial);

            // SVAKA promena taba ide u history (back/forward) kao poseban "prikaz"
            tabPane.getSelectionModel().selectedIndexProperty().addListener((obs, oldV, newV) -> {
                if (newV == null) return;
                int idx = newV.intValue();
                if (idx < 0) return;

                // recordStateChange je “tiho” ako je restoring ili ako current još nije postavljen
                nav.recordStateChange(Map.of("tab", idx));
            });
        }

        cbPol.setItems(FXCollections.observableArrayList("M", "Ž", "O"));
        cbPol.getSelectionModel().selectFirst();
        setupNastavniciTable();
        setupPredmetiTable();
        setupDrziTable();
        tableNastavnici.setItems(nastavnici);
        predmetiFiltered = new FilteredList<>(predmeti, p -> true);
        tablePredmeti.setItems(predmetiFiltered);
        tableDrziPredmet.setItems(drziPredmet);
        tfPredmetFilter.textProperty().addListener((obs, oldV, newV) -> applyPredmetFilter(newV));
        setupComboRenderers();
        onLoadNastavnici();
        onLoadPredmeti();
        onLoadDrziPredmet();
    }
    @Override
    public void applyState(Map<String, Object> state) {
        if (state == null || tabPane == null) return;

        Integer idx = null;
        Object v = state.get("tab");

        if (v instanceof Number n) idx = n.intValue();
        else if (v instanceof String s) {
            try { idx = Integer.parseInt(s.trim()); } catch (Exception ignored) { }
        }

        if (idx == null) return;

        if (idx < 0) idx = 0;
        if (idx >= tabPane.getTabs().size()) idx = tabPane.getTabs().size() - 1;

        try {
            tabPane.getSelectionModel().select(idx);
        } catch (Exception ignored) {
            // tiho
        }
    }

    @Override
    public Map<String, Object> captureState() {
        int idx = 0;
        try {
            if (tabPane != null) {
                idx = tabPane.getSelectionModel().getSelectedIndex();
                if (idx < 0) idx = 0;
            }
        } catch (Exception ignored) { }
        return Map.of("tab", idx);
    }

    private void setupComboRenderers() {
        // Predmet: [id] sifra — naziv
        cbDrziPredmet.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(PredmetDTO item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : predmetLabel(item));
            }
        });
        cbDrziPredmet.setButtonCell(new ListCell<>() {
            @Override protected void updateItem(PredmetDTO item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : predmetLabel(item));
            }
        });

        // Nastavnik LITE: [id] ime prezime <email>
        cbDrziNastavnik.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(NastavnikLiteDTO item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : nastavnikLabel(item));
            }
        });
        cbDrziNastavnik.setButtonCell(new ListCell<>() {
            @Override protected void updateItem(NastavnikLiteDTO item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : nastavnikLabel(item));
            }
        });
    }

    private String predmetLabel(PredmetDTO p) {
        String id = p.getId() == null ? "?" : String.valueOf(p.getId());
        String sifra = p.getSifra() == null ? "" : p.getSifra();
        String naziv = p.getNaziv() == null ? "" : p.getNaziv();
        return "[" + id + "] " + sifra + " — " + naziv;
    }

    private String nastavnikLabel(NastavnikLiteDTO n) {
        String id = n.getId() == null ? "?" : String.valueOf(n.getId());
        String ime = n.getIme() == null ? "" : n.getIme();
        String prez = n.getPrezime() == null ? "" : n.getPrezime();
        String email = n.getEmail() == null ? "" : (" <" + n.getEmail() + ">");
        return "[" + id + "] " + (ime + " " + prez).trim() + email;
    }

    // -------------------- Setup tables --------------------

    private void setupNastavniciTable() {
        colNastId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colNastIme.setCellValueFactory(new PropertyValueFactory<>("ime"));
        colNastPrezime.setCellValueFactory(new PropertyValueFactory<>("prezime"));
        colNastEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
    }

    private void setupPredmetiTable() {
        colPredId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colPredSifra.setCellValueFactory(new PropertyValueFactory<>("sifra"));
        colPredNaziv.setCellValueFactory(new PropertyValueFactory<>("naziv"));
        colPredEspb.setCellValueFactory(new PropertyValueFactory<>("espb"));
        colPredProgram.setCellValueFactory(new PropertyValueFactory<>("studProgramOznaka"));
    }

    private void setupDrziTable() {
        colDrziId.setCellValueFactory(c -> new SimpleLongProperty(
                c.getValue() != null && c.getValue().getId() != null ? c.getValue().getId() : 0L
        ).asObject());

        colDrziPredmet.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue() != null ? safe(c.getValue().getPredmetNaziv()) : ""
        ));

        colDrziNastavnik.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue() != null ? safe(c.getValue().getNastavnikImePrezime()) : ""
        ));

        colDrziAkcije.setCellFactory(col -> new TableCell<>() {
            private final Button btn = new Button("Obriši");

            {
                btn.getStyleClass().add("danger-button");
                btn.setOnAction(e -> {
                    DrziPredmetLiteDTO item = getTableView().getItems().get(getIndex());
                    if (item == null || item.getId() == null) return;

                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                    confirm.setTitle("Potvrda");
                    confirm.setHeaderText("Brisanje dodele");
                    confirm.setContentText("Da li sigurno želiš da obrišeš dodelu ID=" + item.getId() + "?");

                    confirm.showAndWait().ifPresent(bt -> {
                        if (bt == ButtonType.OK) {
                            runAsync(
                                    () -> { api.deleteDrziPredmet(item.getId()); return true; },
                                    ok -> {
                                        lblDrziStatus.setText("Obrisano: ID=" + item.getId());
                                        onLoadDrziPredmet();
                                    },
                                    ex -> FxDialogs.error("Greška", ex.getMessage() == null ? ex.toString() : ex.getMessage())
                            );
                        }
                    });
                });
            }

            @Override
            protected void updateItem(Void v, boolean empty) {
                super.updateItem(v, empty);
                setGraphic(empty ? null : btn);
            }
        });
    }

    // -------------------- Loaders --------------------

    @FXML
    public void onLoadNastavnici() {
        lblNastavniciStatus.setText("Učitavanje...");
        runAsync(api::getAllNastavniciLite,
                list -> {
                    nastavnici.setAll(nullSafe(list));
                    lblNastavniciStatus.setText("Učitano: " + nastavnici.size());
                    cbDrziNastavnik.setItems(FXCollections.observableArrayList(nastavnici));
                },
                ex -> lblNastavniciStatus.setText("Greška: " + ex.getMessage()));
    }

    @FXML
    public void onSearchNastavnici() {
        String ime = tfSearchIme.getText();
        String prezime = tfSearchPrezime.getText();

        lblNastavniciStatus.setText("Pretraga...");
        runAsync(() -> api.searchNastavniciLite(ime, prezime),
                list -> {
                    nastavnici.setAll(nullSafe(list));
                    lblNastavniciStatus.setText("Nađeno: " + nastavnici.size());
                    cbDrziNastavnik.setItems(FXCollections.observableArrayList(nastavnici));
                },
                ex -> lblNastavniciStatus.setText("Greška: " + ex.getMessage()));
    }

    @FXML
    public void onLoadPredmeti() {
        lblPredmetiStatus.setText("Učitavanje...");
        runAsync(api::getAllPredmeti,
                list -> {
                    predmeti.setAll(nullSafe(list));
                    lblPredmetiStatus.setText("Učitano: " + predmeti.size());
                    applyPredmetFilter(tfPredmetFilter.getText());
                    cbDrziPredmet.setItems(FXCollections.observableArrayList(predmeti));
                },
                ex -> lblPredmetiStatus.setText("Greška: " + ex.getMessage()));
    }

    @FXML
    public void onLoadDrziPredmet() {
        lblDrziStatus.setText("Učitavanje...");
        runAsync(api::getAllDrziPredmet,
                list -> {
                    drziPredmet.setAll(nullSafe(list));
                    lblDrziStatus.setText("Učitano: " + drziPredmet.size());
                },
                ex -> lblDrziStatus.setText("Greška: " + ex.getMessage()));
    }

    // -------------------- Create Nastavnik --------------------

    @FXML
    public void onCreateNastavnik() {
        lblNastavnikFormStatus.setText("");

        String ime = tfIme.getText();
        String prezime = tfPrezime.getText();
        String srednje = tfSrednjeIme.getText();
        String email = tfEmail.getText();

        if (isBlank(ime) || isBlank(prezime) || isBlank(srednje) || isBlank(email)) {
            lblNastavnikFormStatus.setText("Popuni obavezna polja (*).");
            return;
        }

        NastavnikRequest req = new NastavnikRequest();
        req.setIme(ime.trim());
        req.setPrezime(prezime.trim());
        req.setSrednjeIme(srednje.trim());
        req.setEmail(email.trim());

        if (!isBlank(tfTelefon.getText())) req.setBrojTelefona(tfTelefon.getText().trim());
        if (!isBlank(tfAdresa.getText())) req.setAdresa(tfAdresa.getText().trim());
        if (dpDatumRodjenja.getValue() != null) req.setDatumRodjenja(dpDatumRodjenja.getValue());

        String pol = cbPol.getValue();
        if (!isBlank(pol)) {
            req.setPol(pol.charAt(0)); // 'M' / 'Ž' / 'O'
        }

        if (!isBlank(tfJmbg.getText())) req.setJmbg(tfJmbg.getText().trim());

        runAsync(() -> api.createNastavnik(req),
                id -> {
                    lblNastavnikFormStatus.setText("Sačuvano. ID=" + id);
                    onClearNastavnikForm();
                    onLoadNastavnici();
                },
                ex -> lblNastavnikFormStatus.setText("Greška: " + ex.getMessage()));
    }

    @FXML
    public void onClearNastavnikForm() {
        tfIme.clear();
        tfPrezime.clear();
        tfSrednjeIme.clear();
        tfEmail.clear();

        tfTelefon.clear();
        tfAdresa.clear();
        dpDatumRodjenja.setValue(null);
        cbPol.getSelectionModel().selectFirst();
        tfJmbg.clear();

        lblNastavnikFormStatus.setText("");
    }

    // -------------------- Create Predmet --------------------

    @FXML
    public void onCreatePredmet() {
        lblPredmetFormStatus.setText("");

        String sifra = tfSifra.getText();
        String naziv = tfNaziv.getText();

        if (isBlank(sifra) || isBlank(naziv)) {
            lblPredmetFormStatus.setText("Popuni obavezna polja (*).");
            return;
        }

        PredmetAdminCreateRequest req = new PredmetAdminCreateRequest();
        req.setSifra(sifra.trim());
        req.setNaziv(naziv.trim());
        req.setOpis(isBlank(taOpis.getText()) ? null : taOpis.getText().trim());
        req.setObavezan(cbObavezan.isSelected());

        if (!isBlank(tfEspb.getText())) {
            try { req.setEspb(Integer.parseInt(tfEspb.getText().trim())); }
            catch (Exception e) { lblPredmetFormStatus.setText("ESPB mora biti broj."); return; }
        }

        if (!isBlank(tfProgramId.getText())) {
            try { req.setProgramId(Long.parseLong(tfProgramId.getText().trim())); }
            catch (Exception e) { lblPredmetFormStatus.setText("Program ID mora biti broj."); return; }
        }

        runAsync(() -> api.createPredmet(req),
                id -> {
                    lblPredmetFormStatus.setText("Sačuvano. ID=" + id);
                    onClearPredmetForm();
                    onLoadPredmeti();
                },
                ex -> lblPredmetFormStatus.setText("Greška: " + ex.getMessage()));
    }

    @FXML
    public void onClearPredmetForm() {
        tfSifra.clear();
        tfNaziv.clear();
        tfEspb.clear();
        tfProgramId.clear();
        taOpis.clear();
        cbObavezan.setSelected(true);
        lblPredmetFormStatus.setText("");
    }

    // -------------------- Create DrziPredmet --------------------

    @FXML
    public void onCreateDrziPredmet() {
        lblDrziStatus.setText("");

        PredmetDTO predmet = cbDrziPredmet.getValue();
        NastavnikLiteDTO nastavnik = cbDrziNastavnik.getValue();

        if (predmet == null || predmet.getId() == null) {
            lblDrziStatus.setText("Izaberi predmet (*).");
            return;
        }
        if (nastavnik == null || nastavnik.getId() == null) {
            lblDrziStatus.setText("Izaberi nastavnika (*).");
            return;
        }

        DrziPredmetCreateRequest req = new DrziPredmetCreateRequest();
        req.setPredmetId(predmet.getId());
        req.setNastavnikId(nastavnik.getId());

        if (!isBlank(tfSkolskaGodinaId.getText())) {
            try { req.setSkolskaGodinaId(Long.parseLong(tfSkolskaGodinaId.getText().trim())); }
            catch (Exception e) { lblDrziStatus.setText("Školska godina ID mora biti broj."); return; }
        } else {
            req.setSkolskaGodinaId(null);
        }

        runAsync(() -> api.createDrziPredmet(req),
                id -> {
                    lblDrziStatus.setText("Dodeljeno. ID=" + id);
                    onClearDrziForm();
                    onLoadDrziPredmet();
                },
                ex -> lblDrziStatus.setText("Greška: " + ex.getMessage()));
    }

    @FXML
    public void onClearDrziForm() {
        cbDrziPredmet.getSelectionModel().clearSelection();
        cbDrziNastavnik.getSelectionModel().clearSelection();
        tfSkolskaGodinaId.clear();
    }

    // -------------------- Helpers --------------------

    private void applyPredmetFilter(String q) {
        String query = q == null ? "" : q.trim().toLowerCase();
        predmetiFiltered.setPredicate(p -> {
            if (query.isEmpty()) return true;
            String sifra = safe(p.getSifra()).toLowerCase();
            String naziv = safe(p.getNaziv()).toLowerCase();
            return sifra.contains(query) || naziv.contains(query);
        });
    }

    private <T> void runAsync(Supplier<T> supplier,
                              java.util.function.Consumer<T> onSuccess,
                              java.util.function.Consumer<Throwable> onError) {
        CompletableFuture
                .supplyAsync(supplier)
                .whenComplete((res, ex) -> Platform.runLater(() -> {
                    if (ex != null) onError.accept(ex);
                    else onSuccess.accept(res);
                }));
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }

    private static <T> List<T> nullSafe(List<T> list) {
        return Objects.requireNonNullElse(list, List.of());
    }
}
