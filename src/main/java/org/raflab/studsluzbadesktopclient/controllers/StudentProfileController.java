package org.raflab.studsluzbadesktopclient.controllers;

import javafx.beans.property.SimpleBooleanProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;

import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;
import javafx.util.Callback;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import org.raflab.studsluzba.model.dtos.*;
import org.raflab.studsluzbadesktopclient.Rowovi.NepolozenRow;
import org.raflab.studsluzbadesktopclient.Rowovi.PolozenRow;
import org.raflab.studsluzbadesktopclient.Rowovi.UpisRow;
import org.raflab.studsluzbadesktopclient.Rowovi.UplataRow;
import org.raflab.studsluzbadesktopclient.services.*;
import org.raflab.studsluzbadesktopclient.utils.FxDialogs;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
public class StudentProfileController {

    private final StudentApi api;
    private final StudyApi studyApi;
    private final PaymentApi paymentApi;
    private final ExamApi examApi;
    private final StudProgramService studProgramService;
    private final ProgramApi programApi;

    public StudentProfileController(
            StudentApi api,
            StudyApi studyApi,
            PaymentApi paymentApi,
            ExamApi examApi,
            StudProgramService studProgramService,
            ProgramApi programApi
    ) {
        this.api = api;
        this.studyApi = studyApi;
        this.paymentApi = paymentApi;
        this.examApi = examApi;
        this.studProgramService = studProgramService;
        this.programApi = programApi;
    }

    private Long indeksId;
    private String sp;
    private int god;
    private int broj;

    @FXML private Label lblHeader;
    @FXML private Label lblEspb;
    @FXML private Label lblProsek;
    @FXML private Label lblIndeksMeta;

    @FXML private Label lblImePrezime;
    @FXML private Label lblJmbg;
    @FXML private Label lblPol;
    @FXML private Label lblDatumRodjenja;
    @FXML private Label lblMestoRodjenja;
    @FXML private Label lblDrzavaRodjenja;
    @FXML private Label lblDrzavljanstvo;
    @FXML private Label lblNacionalnost;
    @FXML private Label lblAdresa;
    @FXML private Label lblMestoPrebivalista;
    @FXML private Label lblTelMob;
    @FXML private Label lblTelFix;
    @FXML private Label lblEmailFak;
    @FXML private Label lblEmailPriv;
    @FXML private Label lblBrLK;
    @FXML private Label lblIzdaoLK;
    @FXML private Label lblMestoStanovanja;
    @FXML private Label lblAdresaStanovanja;


    private StudentIndeksResponse cachedIndeks;
    private List<PolozenPredmetDTO> cachedPolozeni = List.of();
    private List<PredmetDTO> cachedNepolozeni = List.of();
    private List<UpisanaGodinaRow> cachedUpisi = List.of();
    private List<UpisanaGodinaRow> cachedObnove = List.of();
    private List<UplataDTO> cachedUplate = List.of();
    private SaldoResponse cachedSaldo;




    @FXML private TableView<PolozenPredmetDTO> tblPolozeni;
    @FXML private TableView<PredmetDTO> tblNepolozeni;

    @FXML private TableView<UpisanaGodinaRow> tblUpisi;
    @FXML private TableView<UpisanaGodinaRow> tblObnove;

    @FXML private TableView<UplataDTO> tblUplate;
    @FXML private Label lblSaldo;

    @FXML
    public void initialize() {
        reload();
    }

    private void reload() {
        String s = System.getProperty("active.indeks.id");
        if (s == null) {
            FxDialogs.info("Nema indeksa", "Otvori profil iz pretrage.");
            return;
        }

        try {
            indeksId = Long.parseLong(s);

            StudentIndeksResponse si = api.getIndeks(indeksId);
            if (si == null || si.getStudent() == null) {
                FxDialogs.error("Greška", "Ne mogu da učitam indeks.");
                return;
            }

            sp = si.getStudProgramOznaka();
            god = si.getGodina();
            broj = si.getBroj();

            lblHeader.setText(si.getStudent().getIme() + " " + si.getStudent().getPrezime()
                    + " • " + sp + " " + god + "/" + broj);

            lblIndeksMeta.setText("Finansiranje: " + nvl(si.getNacinFinansiranja())
                    + " • Aktivan: " + (si.isAktivan() ? "DA" : "NE")
                    + " • Važi od: " + nvl(si.getVaziOd()));

            StudentPodaciResponse p = si.getStudent();
            lblImePrezime.setText(nvl(p.getIme()) + " " + nvl(p.getPrezime()));
            lblJmbg.setText(nvl(p.getJmbg()));
            lblPol.setText(p.getPol() == null ? "" : String.valueOf(p.getPol()));
            lblDatumRodjenja.setText(nvl(p.getDatumRodjenja()));
            lblMestoRodjenja.setText(nvl(p.getMestoRodjenja()));
            lblDrzavaRodjenja.setText(nvl(p.getDrzavaRodjenja()));
            lblDrzavljanstvo.setText(nvl(p.getDrzavljanstvo()));
            lblNacionalnost.setText(nvl(p.getNacionalnost()));
            lblAdresa.setText(nvl(p.getAdresa()));
            lblMestoPrebivalista.setText(nvl(p.getMestoPrebivalista()));
            lblTelMob.setText(nvl(p.getBrojTelefonaMobilni()));
            lblTelFix.setText(nvl(p.getBrojTelefonaFiksni()));
            lblEmailFak.setText(nvl(p.getEmailFakultetski()));
            lblEmailPriv.setText(nvl(p.getEmailPrivatni()));
            lblBrLK.setText(nvl(p.getBrojLicneKarte()));
            lblIzdaoLK.setText(nvl(p.getLicnuKartuIzdao()));
            lblMestoStanovanja.setText(nvl(p.getMestoStanovanja()));
            lblAdresaStanovanja.setText(nvl(p.getAdresaStanovanja()));

            // =========================
            // POLOŽENI (FIX: učitaj sve strane)
            // =========================
            List<PolozenPredmetDTO> pol = loadAllPolozeni(sp, god, broj);
            tblPolozeni.setItems(javafx.collections.FXCollections.observableArrayList(pol));

            // =========================
            // ESPB (FIX: saberi espb svih položenih ako postoji)
            // =========================
            Map<Long, Integer> espbByPredmet = loadEspbMapFromProgram(si);

            Set<Long> passedPredmetIds = pol.stream()
                    .filter(Objects::nonNull)
                    .filter(x -> x.getPredmetId() != null)
                    .filter(x ->
                            (x.getOcena() != null && x.getOcena() >= 6)
                                    || ("PRIZNAT".equalsIgnoreCase(x.getNacin()))
                    )
                    .map(PolozenPredmetDTO::getPredmetId)
                    .collect(Collectors.toSet());

            int ostvarenoEspb = pol.stream()
                    .filter(Objects::nonNull)
                    .filter(x ->
                            ("PRIZNAT".equalsIgnoreCase(x.getNacin())) ||
                                    (x.getOcena() != null && x.getOcena() >= 6)
                    )
                    .map(PolozenPredmetDTO::getEspb)
                    .filter(Objects::nonNull)
                    .mapToInt(Integer::intValue)
                    .sum();

            lblEspb.setText("Ostvareno ESPB: " + ostvarenoEspb);


            // =========================
            // PROSEK
            // =========================
            double prosek = pol.stream()
                    .filter(x -> x.getOcena() != null && x.getOcena() >= 6)
                    .collect(Collectors.averagingInt(PolozenPredmetDTO::getOcena));
            lblProsek.setText(String.format("Prosek: %.2f", prosek > 0 ? prosek : 0.0));

            // =========================
            // NEPOLOŽENI
            // =========================
            List<PredmetDTO> nep = api.nepolozeni(sp, god, broj, 0, 500);
            tblNepolozeni.setItems(javafx.collections.FXCollections.observableArrayList(nep));

            // =========================
            // UPISI / OBNOVE
            // =========================
            tblUpisi.setItems(javafx.collections.FXCollections.observableArrayList(
                    toRows(studyApi.upisiRaw(indeksId))
            ));
            tblObnove.setItems(javafx.collections.FXCollections.observableArrayList(
                    toRows(studyApi.obnoveRaw(indeksId))
            ));

            // =========================
            // UPLATE
            // =========================
            List<UplataDTO> uplate = paymentApi.list(indeksId);
            tblUplate.setItems(javafx.collections.FXCollections.observableArrayList(uplate));

            // cache
            cachedIndeks = si;

            cachedPolozeni = pol == null ? List.of() : pol;
            cachedNepolozeni = nep == null ? List.of() : nep;

            cachedUpisi = tblUpisi.getItems() == null ? List.of() : new ArrayList<>(tblUpisi.getItems());
            cachedObnove = tblObnove.getItems() == null ? List.of() : new ArrayList<>(tblObnove.getItems());

            cachedUplate = uplate == null ? List.of() : uplate;

            // saldo
            var saldo = paymentApi.saldo(indeksId);
            if (saldo != null) {
                lblSaldo.setText(String.format(
                        "Uplaćeno: %d RSD (%.2f EUR) • Preostalo: %d RSD (%.2f EUR)",
                        saldo.getUkupnoRsd(), saldo.getUkupnoEur(),
                        saldo.getPreostaloRsd(), saldo.getPreostaloEur()
                ));
            } else {
                lblSaldo.setText("Saldo nije dostupan.");
            }

        } catch (Exception ex) {
            FxDialogs.error("Greška", ex.getMessage());
        }
    }



    @FXML
    public void stampajProfil() {
        try {
            if (cachedIndeks == null || cachedIndeks.getStudent() == null) {
                FxDialogs.info("PDF", "Profil nije učitan.");
                return;
            }

            // ======= Učitaj i kompajliraj JRXML iz resources =======
            InputStream mainIs = getClass().getResourceAsStream("/fxml/reports/student_profile_main.jrxml");
            InputStream polIs  = getClass().getResourceAsStream("/fxml/reports/sr_polozeni.jrxml");
            InputStream nepIs  = getClass().getResourceAsStream("/fxml/reports/sr_nepolozeni.jrxml");

            if (mainIs == null || polIs == null || nepIs == null) {
                FxDialogs.error("PDF", "Nedostaje JRXML u resources. Proveri /reports/*.jrxml");
                return;
            }

            JasperReport main = JasperCompileManager.compileReport(mainIs);
            JasperReport srPol = JasperCompileManager.compileReport(polIs);
            JasperReport srNep = JasperCompileManager.compileReport(nepIs);

            var si = cachedIndeks;
            var p = si.getStudent();

            List<PolozenPredmetDTO> pol = cachedPolozeni == null ? List.of() : cachedPolozeni;
            List<PredmetDTO> nep = cachedNepolozeni == null ? List.of() : cachedNepolozeni;

            // ======= Ostvareno ESPB + prosek (kao u UI) =======
            int ostvarenoEspb = pol.stream()
                    .filter(Objects::nonNull)
                    .filter(x -> ("PRIZNAT".equalsIgnoreCase(x.getNacin())) ||
                            (x.getOcena() != null && x.getOcena() >= 6))
                    .map(PolozenPredmetDTO::getEspb)
                    .filter(Objects::nonNull)
                    .mapToInt(Integer::intValue)
                    .sum();

            double prosek = pol.stream()
                    .filter(x -> x != null && x.getOcena() != null && x.getOcena() >= 6)
                    .collect(Collectors.averagingInt(PolozenPredmetDTO::getOcena));

            // ======= Parametri za main report =======
            Map<String, Object> params = new HashMap<>();

            // Header
            params.put("p_student", nvl(p.getIme()) + " " + nvl(p.getPrezime()));
            params.put("p_indeks", nvl(si.getStudProgramOznaka()) + " " + si.getGodina() + "/" + si.getBroj());
            params.put("p_program", si.getStudijskiProgram() == null ? "" : nvl(si.getStudijskiProgram().getNaziv()));
            params.put("p_finansiranje", nvl(si.getNacinFinansiranja()));
            params.put("p_vaziOd", nvl(si.getVaziOd()));
            params.put("p_espb", ostvarenoEspb);
            params.put("p_prosek", String.format(Locale.ROOT, "%.2f", prosek > 0 ? prosek : 0.0));

            // Profile fields
            params.put("p_jmbg", nvl(p.getJmbg()));
            params.put("p_pol", p.getPol() == null ? "" : String.valueOf(p.getPol()));
            params.put("p_datumRodjenja", nvl(p.getDatumRodjenja()));
            params.put("p_mestoRodjenja", nvl(p.getMestoRodjenja()));
            params.put("p_drzavaRodjenja", nvl(p.getDrzavaRodjenja()));
            params.put("p_drzavljanstvo", nvl(p.getDrzavljanstvo()));
            params.put("p_nacionalnost", nvl(p.getNacionalnost()));

            params.put("p_adresa", nvl(p.getAdresa()));
            params.put("p_mestoPrebivalista", nvl(p.getMestoPrebivalista()));
            params.put("p_telMob", nvl(p.getBrojTelefonaMobilni()));
            params.put("p_telFix", nvl(p.getBrojTelefonaFiksni()));
            params.put("p_emailFak", nvl(p.getEmailFakultetski()));
            params.put("p_emailPriv", nvl(p.getEmailPrivatni()));

            params.put("p_brLK", nvl(p.getBrojLicneKarte()));
            params.put("p_izdaoLK", nvl(p.getLicnuKartuIzdao()));
            params.put("p_mestoStanovanja", nvl(p.getMestoStanovanja()));
            params.put("p_adresaStanovanja", nvl(p.getAdresaStanovanja()));

            // Subreports + datasources
            params.put("srPolozeni", srPol);
            params.put("srNepolozeni", srNep);

            params.put("dsPolozeni", new JRBeanCollectionDataSource(pol));
            params.put("dsNepolozeni", new JRBeanCollectionDataSource(nep));

            InputStream stampIs = getClass().getResourceAsStream("/pecat.png");
            params.put("p_stamp", stampIs);

            // ======= Fill report =======
            JasperPrint jp = JasperFillManager.fillReport(main, params, new JREmptyDataSource(1));

            // ======= Snimi PDF u folder =======
            // VARIJANTA A: Documents\StudSluzba
            Path outDir = Paths.get(System.getProperty("user.home"), "Documents", "StudSluzba");
            Files.createDirectories(outDir);

            // Ime fajla (bez č/ć/š/đ/ž i raznih simbola)
            String fileName = String.format(
                    "profil_%s_%d-%d.pdf",
                    safe(si.getStudProgramOznaka()),
                    si.getGodina(),
                    si.getBroj()
            );

            Path outFile = outDir.resolve(fileName);

            JasperExportManager.exportReportToPdfFile(jp, outFile.toString());

            FxDialogs.info("PDF sačuvan", "Sačuvano u:\n" + outFile);

        } catch (Exception ex) {
            ex.printStackTrace();
            FxDialogs.error("PDF greška", ex.toString());
        }
    }



    private static String safe(String s) {
        if (s == null || s.isBlank()) return "X";
        // samo slova/brojevi/_/-
        return s.replaceAll("[^a-zA-Z0-9_-]", "");
    }


    // ========= UPIS (NOVO: bira se direktno DržiPredmet, grupisano po godinama/semestrima) =========

    private List<PolozenPredmetDTO> loadAllPolozeni(String sp, int godina, int broj) {
        final int size = 200;
        int page = 0;
        List<PolozenPredmetDTO> out = new ArrayList<>();

        while (true) {
            List<PolozenPredmetDTO> chunk = api.polozene(sp, godina, broj, page, size);
            if (chunk == null || chunk.isEmpty()) break;

            out.addAll(chunk);

            if (chunk.size() < size) break;
            page++;

            if (page > 200) break; // safety
        }
        return out;
    }


    private Map<Long, Integer> loadEspbMapFromProgram(StudentIndeksResponse si) {
        Long programId = Optional.ofNullable(si)
                .map(StudentIndeksResponse::getStudijskiProgram)
                .map(StudijskiProgramDTO::getId)
                .orElse(null);

        if (programId == null) return Map.of();

        try {
            List<PredmetOnProgramDTO> pp = programApi.predmetiNaProgramu(programId);
            if (pp == null) return Map.of();

            return pp.stream()
                    .filter(Objects::nonNull)
                    .filter(x -> x.getPredmetId() != null)
                    .collect(Collectors.toMap(
                            PredmetOnProgramDTO::getPredmetId,
                            x -> x.getEspb(),          // može biti null
                            (a, b) -> a                // ako duplikat, zadrži prvi
                    ));
        } catch (Exception ex) {
            return Map.of();
        }
    }


    @FXML
    public void izvrsiUpis() {
        try {
            if (indeksId == null) {
                FxDialogs.info("Upis", "Profil nije učitan (nema indeksId).");
                return;
            }

            List<StudijskiProgramDTO> programi = safePrograms();
            if (programi.isEmpty()) {
                FxDialogs.error("Upis", "Nema studijskih programa (ni fallback RN/SI).");
                return;
            }

            // nepoloženi trenutno (da ih pre-čekiramo)
            List<PredmetDTO> nepolozeni = (tblNepolozeni.getItems() == null)
                    ? List.of()
                    : new ArrayList<>(tblNepolozeni.getItems());

            Dialog<UpisDialogResult> dlg = new Dialog<>();
            dlg.setTitle("Novi upis");
            dlg.setHeaderText("Izaberi program, GODINU i DržiPredmet stavke (predmet + nastavnik) koje student prijavljuje da sluša");

            ButtonType okType = new ButtonType("Sačuvaj upis", ButtonBar.ButtonData.OK_DONE);
            dlg.getDialogPane().getButtonTypes().addAll(okType, ButtonType.CANCEL);

            ComboBox<StudijskiProgramDTO> cbProgram = new ComboBox<>();
            cbProgram.setItems(javafx.collections.FXCollections.observableArrayList(programi));
            cbProgram.setPrefWidth(520);

            StudijskiProgramDTO def = findDefaultProgram(programi, this.sp);
            cbProgram.getSelectionModel().select(def != null ? def : programi.get(0));

            // ---- NOVO: izbor godine upisa ----
            int maxGodinaStudija0 = Optional.ofNullable(cbProgram.getSelectionModel().getSelectedItem())
                    .map(StudijskiProgramDTO::getTrajanjeGodina)
                    .orElse(4);

            int suggested0 = suggestedUpisGodina(maxGodinaStudija0);

            Spinner<Integer> spUpisGodina = new Spinner<>();
            spUpisGodina.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(
                    1, maxGodinaStudija0, Math.min(suggested0, maxGodinaStudija0)
            ));
            spUpisGodina.setEditable(false);

            HBox yearRow = new HBox(10, new Label("Upisuje godinu:"), spUpisGodina);
            yearRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

            Label lblInfo = new Label();
            lblInfo.setWrapText(true);

            ListView<DrziChoice> lv = new ListView<>();
            lv.setPrefHeight(420);
            lv.setCellFactory(drziChoiceCellFactory());

            Runnable reloadList = () -> {
                StudijskiProgramDTO pr = cbProgram.getSelectionModel().getSelectedItem();
                if (pr == null || pr.getId() == null) {
                    lv.setItems(javafx.collections.FXCollections.observableArrayList());
                    lblInfo.setText("Nije izabran program.");
                    return;
                }

                List<PredmetOnProgramDTO> saPrograma;
                try {
                    saPrograma = programApi.predmetiNaProgramu(pr.getId());
                } catch (Exception ex) {
                    saPrograma = List.of();
                }

                List<DrziPredmetLiteDTO> drzi = examApi.sviDrziPredmeti();
                Map<Long, List<DrziPredmetLiteDTO>> drziByPredmet = drzi.stream()
                        .filter(x -> x.getPredmetId() != null && x.getId() != null)
                        .collect(Collectors.groupingBy(DrziPredmetLiteDTO::getPredmetId));

                Map<Long, PredmetOnProgramDTO> ppByPredmet = saPrograma.stream()
                        .filter(pp -> pp != null && pp.getPredmetId() != null)
                        .collect(Collectors.toMap(PredmetOnProgramDTO::getPredmetId, pp -> pp, (a, b) -> a));

                List<Long> missingPredmeti = new ArrayList<>();

                // build items: plan programa (po semestrima)
                List<DrziChoice> built = new ArrayList<>();
                built.addAll(buildProgramGroupedItems(saPrograma, drziByPredmet, missingPredmeti));

                // add nepoloženi (ako nisu već u listi), pre-čekirani
                Set<Long> alreadyPredmetIds = built.stream()
                        .filter(it -> !it.isHeader() && it.getPredmetId() != null)
                        .map(DrziChoice::getPredmetId)
                        .collect(Collectors.toSet());

                List<DrziChoice> extra = buildNepolozeniItems(nepolozeni, drziByPredmet, ppByPredmet, missingPredmeti, alreadyPredmetIds);
                built.addAll(extra);

                lv.setItems(javafx.collections.FXCollections.observableArrayList(built));

                String missTxt = missingPredmeti.isEmpty()
                        ? ""
                        : ("\nNEMA DržiPredmet (aktivna SG) za predmetId: " + missingPredmeti.stream().distinct().toList());

                lblInfo.setText(
                        "Program: " + safeProgramLabel(pr)
                                + "\nPredmeti na programu: " + (saPrograma == null ? 0 : saPrograma.size())
                                + " • Nepoloženi od ranije: " + (nepolozeni == null ? 0 : nepolozeni.size())
                                + "\nU listi se biraju DržiPredmet stavke (predmet + nastavnik) za AKTIVNU školsku godinu."
                                + missTxt
                );
            };

            // promena programa -> promena trajanja -> refresh spinner + lista
            cbProgram.valueProperty().addListener((obs, o, n) -> {
                int maxG = Optional.ofNullable(n).map(StudijskiProgramDTO::getTrajanjeGodina).orElse(4);
                int sug = suggestedUpisGodina(maxG);
                spUpisGodina.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(
                        1, maxG, Math.min(sug, maxG)
                ));
                reloadList.run();
            });

            reloadList.run();

            VBox content = new VBox(10,
                    new Label("Studijski program:"),
                    cbProgram,
                    yearRow,
                    new Separator(),
                    lblInfo,
                    lv
            );
            content.setPadding(new Insets(10));
            dlg.getDialogPane().setContent(content);

            Node okBtn = dlg.getDialogPane().lookupButton(okType);
            okBtn.addEventFilter(ActionEvent.ACTION, ev -> {
                // mora bar jedna stavka
                boolean any = lv.getItems() != null && lv.getItems().stream()
                        .anyMatch(x -> !x.isHeader() && x.isSelected());
                if (!any) {
                    FxDialogs.info("Upis", "Moraš čekirati bar jednu DržiPredmet stavku.");
                    ev.consume();
                    return;
                }

                // NE DUPLIRAJ UPIS ISTE GODINE (preporuka)
                Integer chosenYear = spUpisGodina.getValue();
                boolean existsSameYearUpis = tblUpisi.getItems() != null && tblUpisi.getItems().stream()
                        .anyMatch(r -> r != null && Objects.equals(r.getGodina(), chosenYear));

                if (existsSameYearUpis) {
                    FxDialogs.error("Upis", "Već postoji UPIS za " + chosenYear + ". godinu. Koristi OBNOVU.");
                    ev.consume();
                }
            });

            dlg.setResultConverter(bt -> {
                if (bt != okType) return null;

                StudijskiProgramDTO pr = cbProgram.getSelectionModel().getSelectedItem();
                List<Long> drziIds = lv.getItems().stream()
                        .filter(x -> !x.isHeader() && x.isSelected())
                        .map(DrziChoice::getDrziPredmetId)
                        .filter(Objects::nonNull)
                        .distinct()
                        .collect(Collectors.toList());

                return new UpisDialogResult(pr, drziIds, spUpisGodina.getValue());
            });

            Optional<UpisDialogResult> rezOpt = dlg.showAndWait();
            if (rezOpt.isEmpty()) return;

            UpisDialogResult rez = rezOpt.get();
            if (rez.drziPredmetIds == null || rez.drziPredmetIds.isEmpty()) return;

            UpisCreateRequest req = new UpisCreateRequest();
            req.setIndeksId(indeksId);
            req.setDrziPredmetIds(rez.drziPredmetIds);
            req.setUpisujeGodinu(rez.upisujeGodinu); // <<< BITNO

            studyApi.upis(req);
            FxDialogs.info("Upis", "Upis sačuvan.");
            reload();

        } catch (Exception ex) {
            FxDialogs.error("Greška", ex.getMessage());
        }
    }
    private int suggestedUpisGodina(int maxGodina) {
        int maxUpis = 0;
        if (tblUpisi.getItems() != null) {
            maxUpis = tblUpisi.getItems().stream()
                    .map(UpisanaGodinaRow::getGodina)
                    .filter(Objects::nonNull)
                    .mapToInt(Integer::intValue)
                    .max()
                    .orElse(0);
        }
        int next = (maxUpis == 0) ? 1 : (maxUpis + 1);
        return Math.min(next, maxGodina);
    }

    private static class UpisDialogResult {
        final StudijskiProgramDTO program;
        final List<Long> drziPredmetIds;
        final Integer upisujeGodinu;

        UpisDialogResult(StudijskiProgramDTO program, List<Long> drziPredmetIds, Integer upisujeGodinu) {
            this.program = program;
            this.drziPredmetIds = drziPredmetIds;
            this.upisujeGodinu = upisujeGodinu;
        }
    }

    // ========= OBNOVA (NOVO: bira se direktno DržiPredmet + ESPB limit 60) =========

    @FXML
    public void izvrsiObnovu() {
        try {
            if (indeksId == null) {
                FxDialogs.info("Obnova", "Profil nije učitan (nema indeksId).");
                return;
            }

            List<PredmetDTO> nepolozeni = (tblNepolozeni.getItems() == null)
                    ? List.of()
                    : new ArrayList<>(tblNepolozeni.getItems());

            if (nepolozeni.isEmpty()) {
                FxDialogs.info("Obnova", "Student nema nepoloženih predmeta.");
                return;
            }

            // max trajanje (za spinner)
            StudijskiProgramDTO defProg = findDefaultProgram(safePrograms(), this.sp);
            int maxGodinaStudija = Optional.ofNullable(defProg)
                    .map(StudijskiProgramDTO::getTrajanjeGodina)
                    .orElse(4);

            int suggested = suggestedObnovaGodina(maxGodinaStudija);

            Spinner<Integer> spObnovaGodina = new Spinner<>();
            spObnovaGodina.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(
                    1, maxGodinaStudija, Math.min(suggested, maxGodinaStudija)
            ));
            spObnovaGodina.setEditable(false);

            HBox yearRow = new HBox(10, new Label("Obnavlja godinu:"), spObnovaGodina);
            yearRow.setAlignment(Pos.CENTER_LEFT);

            List<DrziPredmetLiteDTO> drzi = examApi.sviDrziPredmeti();
            Map<Long, List<DrziPredmetLiteDTO>> drziByPredmet = drzi.stream()
                    .filter(x -> x.getPredmetId() != null && x.getId() != null)
                    .collect(Collectors.groupingBy(DrziPredmetLiteDTO::getPredmetId));

            // semestar mapa (za grupisanje)
            Map<Long, Integer> semestarByPredmet = new HashMap<>();
            if (defProg != null && defProg.getId() != null) {
                try {
                    programApi.predmetiNaProgramu(defProg.getId()).forEach(pp -> {
                        if (pp != null && pp.getPredmetId() != null) {
                            semestarByPredmet.put(pp.getPredmetId(), pp.getSemestar());
                        }
                    });
                } catch (Exception ignored) {}
            }

            Dialog<ObnovaDialogResult> dlg = new Dialog<>();
            dlg.setTitle("Obnova godine");
            dlg.setHeaderText("Izaberi godinu obnove i DržiPredmet stavke (max 60 ESPB)");

            ButtonType okType = new ButtonType("Sačuvaj obnovu", ButtonBar.ButtonData.OK_DONE);
            dlg.getDialogPane().getButtonTypes().addAll(okType, ButtonType.CANCEL);

            Label lblSum = new Label();
            lblSum.setWrapText(true);

            ListView<DrziChoice> lv = new ListView<>();
            lv.setPrefHeight(420);
            lv.setCellFactory(drziChoiceCellFactory());

            List<Long> missing = new ArrayList<>();
            List<DrziChoice> items = buildObnovaGroupedItems(nepolozeni, drziByPredmet, semestarByPredmet, missing);

            Runnable updateSum = () -> {
                int sum = items.stream()
                        .filter(x -> !x.isHeader() && x.isSelected())
                        .mapToInt(x -> Optional.ofNullable(x.getEspb()).orElse(0))
                        .sum();

                Integer gy = spObnovaGodina.getValue();
                lblSum.setText("Obnavlja godinu: " + gy + " • Ukupno čekirano: " + sum + " / 60 ESPB"
                        + (missing.isEmpty() ? "" : ("\nNEMA DržiPredmet za predmetId: " + missing.stream().distinct().toList())));

                if (sum > 60) {
                    lblSum.setStyle("-fx-text-fill: #b00020; -fx-font-weight: bold;");
                } else {
                    lblSum.setStyle("");
                }
            };

            items.forEach(it -> it.selectedProperty().addListener((o, a, b) -> updateSum.run()));
            spObnovaGodina.valueProperty().addListener((o, a, b) -> updateSum.run());
            updateSum.run();

            lv.setItems(javafx.collections.FXCollections.observableArrayList(items));

            VBox content = new VBox(10,
                    yearRow,
                    new Separator(),
                    new Label("Nepoloženi predmeti → DržiPredmet (aktivna SG):"),
                    lv,
                    new Separator(),
                    lblSum
            );
            content.setPadding(new Insets(10));
            dlg.getDialogPane().setContent(content);

            Node okBtn = dlg.getDialogPane().lookupButton(okType);
            okBtn.addEventFilter(ActionEvent.ACTION, ev -> {
                int sum = lv.getItems().stream()
                        .filter(x -> !x.isHeader() && x.isSelected())
                        .mapToInt(x -> Optional.ofNullable(x.getEspb()).orElse(0))
                        .sum();

                boolean any = lv.getItems().stream().anyMatch(x -> !x.isHeader() && x.isSelected());
                if (!any) {
                    FxDialogs.info("Obnova", "Moraš čekirati bar jednu DržiPredmet stavku.");
                    ev.consume();
                    return;
                }
                if (sum > 60) {
                    FxDialogs.error("Obnova", "Maksimalno 60 ESPB pri obnovi. Trenutno čekirano: " + sum);
                    ev.consume();
                    return;
                }

                Integer chosenYear = spObnovaGodina.getValue();
                boolean existsSameYearObnova = tblObnove.getItems() != null && tblObnove.getItems().stream()
                        .anyMatch(r -> r != null && Objects.equals(r.getGodina(), chosenYear));
                if (existsSameYearObnova) {
                    FxDialogs.error("Obnova", "Već postoji OBNOVA za " + chosenYear + ". godinu.");
                    ev.consume();
                }
            });

            dlg.setResultConverter(bt -> {
                if (bt != okType) return null;

                List<Long> drziIds = lv.getItems().stream()
                        .filter(x -> !x.isHeader() && x.isSelected())
                        .map(DrziChoice::getDrziPredmetId)
                        .filter(Objects::nonNull)
                        .distinct()
                        .collect(Collectors.toList());

                return new ObnovaDialogResult(drziIds, spObnovaGodina.getValue());
            });

            Optional<ObnovaDialogResult> rezOpt = dlg.showAndWait();
            if (rezOpt.isEmpty()) return;

            ObnovaDialogResult rez = rezOpt.get();
            if (rez.drziPredmetIds == null || rez.drziPredmetIds.isEmpty()) return;

            ObnovaCreateRequest req = new ObnovaCreateRequest();
            req.setIndeksId(indeksId);
            req.setDrziPredmetIds(rez.drziPredmetIds);
            req.setObnavljaGodinu(rez.obnavljaGodinu); // <<< BITNO

            studyApi.obnova(req);
            FxDialogs.info("Obnova", "Obnova sačuvana.");
            reload();

        } catch (Exception ex) {
            FxDialogs.error("Greška", ex.getMessage());
        }
    }
    private int suggestedObnovaGodina(int maxGodina) {
        int lastUpis = 1;

        if (tblUpisi.getItems() != null) {
            lastUpis = tblUpisi.getItems().stream()
                    .map(UpisanaGodinaRow::getGodina)
                    .filter(Objects::nonNull)
                    .mapToInt(Integer::intValue)
                    .max()
                    .orElse(1);
        }

        Set<Integer> obnovljene = new HashSet<>();
        if (tblObnove.getItems() != null) {
            tblObnove.getItems().stream()
                    .map(UpisanaGodinaRow::getGodina)
                    .filter(Objects::nonNull)
                    .forEach(obnovljene::add);
        }

        // predloži najvišu upisanu godinu koja još nije obnovljena
        int y = Math.min(lastUpis, maxGodina);
        while (y > 1 && obnovljene.contains(y)) y--;

        return Math.min(y, maxGodina);
    }



    // ========= UPLATE (ne diram) =========

    @FXML
    private void dodajUplatu(ActionEvent e) {
        try {
            if (indeksId == null) {
                FxDialogs.info("Uplata", "Profil nije učitan (nema indeksId).");
                return;
            }

            TextInputDialog dlg = new TextInputDialog();
            dlg.setTitle("Nova uplata");
            dlg.setHeaderText("Unesi iznos uplate u RSD");
            dlg.setContentText("Iznos (RSD):");

            Optional<String> opt = dlg.showAndWait();
            if (opt.isEmpty()) return;

            Integer iznosRsd = parseRsd(opt.get());
            if (iznosRsd == null || iznosRsd <= 0) {
                FxDialogs.error("Uplata", "Neispravan iznos. Unesi pozitivan ceo broj (npr. 2500).");
                return;
            }

            Long uplataId = paymentApi.dodajUplatu(indeksId, iznosRsd);
            FxDialogs.info("Uplata", "Uplata sačuvana" + (uplataId != null ? " (ID=" + uplataId + ")." : "."));
            reload();

        } catch (Exception ex) {
            FxDialogs.error("Greška", ex.getMessage());
        }
    }

    // =========================
    // Helpers
    // =========================

    private static Integer parseRsd(String input) {
        if (input == null) return null;
        String cleaned = input.trim().replaceAll("[^0-9]", "");
        if (cleaned.isEmpty()) return null;
        try {
            return Integer.parseInt(cleaned);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private List<StudijskiProgramDTO> safePrograms() {
        try {
            return studProgramService.getSudijskiProgramiSorted();
        } catch (Exception ex) {
            return List.of();
        }
    }

    private StudijskiProgramDTO findDefaultProgram(List<StudijskiProgramDTO> programs, String oznaka) {
        if (programs == null || programs.isEmpty() || oznaka == null) return null;
        return programs.stream()
                .filter(p -> p != null && p.getOznaka() != null && p.getOznaka().equalsIgnoreCase(oznaka))
                .findFirst()
                .orElse(null);
    }

    private String safeProgramLabel(StudijskiProgramDTO pr) {
        if (pr == null) return "";
        String o = pr.getOznaka() == null ? "" : pr.getOznaka();
        String n = pr.getNaziv() == null ? "" : pr.getNaziv();
        return (o + " • " + n).trim();
    }

    private static String nvl(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    private static String formatPredmetLabel(String sifra, String naziv, Integer espb) {
        String s = (sifra == null ? "" : sifra);
        String n = (naziv == null ? "" : naziv);
        String e = (espb == null ? "" : (espb + " ESPB"));
        String base = (s + " — " + n).trim();
        return e.isBlank() ? base : (base + " (" + e + ")");
    }

    private List<UpisanaGodinaRow> toRows(List<Map<String, Object>> raw) {
        if (raw == null) return List.of();
        List<UpisanaGodinaRow> out = new ArrayList<>();
        for (Map<String, Object> m : raw) {
            Long id = toLong(m.get("id"));
            String tip = toStr(m.get("tip"));
            Integer g = toInt(m.get("godina"));
            if (g == null) g = toInt(m.get("upisujeGodinu"));
            if (g == null) g = toInt(m.get("obnavljaGodinu"));
            LocalDate datum = toDate(m.get("datum"));
            String napomena = toStr(m.get("napomena"));
            out.add(new UpisanaGodinaRow(id, tip, g, datum, napomena));
        }
        out.sort(Comparator.comparing(UpisanaGodinaRow::getDatum, Comparator.nullsLast(Comparator.naturalOrder())));
        return out;
    }

    private static Long toLong(Object o) {
        if (o == null) return null;
        if (o instanceof Number n) return n.longValue();
        try { return Long.parseLong(String.valueOf(o)); } catch (Exception ex) { return null; }
    }

    private static Integer toInt(Object o) {
        if (o == null) return null;
        if (o instanceof Number n) return n.intValue();
        try { return Integer.parseInt(String.valueOf(o)); } catch (Exception ex) { return null; }
    }

    private static String toStr(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    private static LocalDate toDate(Object o) {
        if (o == null) return null;
        if (o instanceof LocalDate d) return d;
        try { return LocalDate.parse(String.valueOf(o)); } catch (Exception ex) { return null; }
    }

    // ======== Build items (grouping) ========

    private List<DrziChoice> buildProgramGroupedItems(
            List<PredmetOnProgramDTO> saPrograma,
            Map<Long, List<DrziPredmetLiteDTO>> drziByPredmet,
            List<Long> missingPredmeti
    ) {
        if (saPrograma == null) saPrograma = List.of();

        // sort by semestar then sifra/naziv
        List<PredmetOnProgramDTO> sorted = saPrograma.stream()
                .filter(Objects::nonNull)
                .sorted(Comparator
                        .comparing((PredmetOnProgramDTO pp) -> Optional.ofNullable(pp.getSemestar()).orElse(999))
                        .thenComparing(pp -> Optional.ofNullable(pp.getSifra()).orElse(""))
                        .thenComparing(pp -> Optional.ofNullable(pp.getNaziv()).orElse(""))
                )
                .toList();

        List<DrziChoice> out = new ArrayList<>();

        Integer lastYear = null;
        Integer lastHalf = null;

        for (PredmetOnProgramDTO pp : sorted) {
            if (pp.getPredmetId() == null) continue;

            int sem = Optional.ofNullable(pp.getSemestar()).orElse(999);
            Integer year = (sem == 999) ? null : ((sem + 1) / 2);
            Integer half = (sem == 999) ? null : (sem % 2); // 1=neparan(zimski), 0=paran(letnji)

            if (!Objects.equals(lastYear, year)) {
                lastYear = year;
                lastHalf = null;
                out.add(DrziChoice.header(year == null ? "Godina (nepoznato)" : ("Godina " + year)));
            }
            if (!Objects.equals(lastHalf, half) && half != null) {
                lastHalf = half;
                out.add(DrziChoice.header("   " + (half == 1 ? "I semestar" : "II semestar")));
            }

            List<DrziPredmetLiteDTO> candidates = drziByPredmet.get(pp.getPredmetId());
            if (candidates == null || candidates.isEmpty()) {
                missingPredmeti.add(pp.getPredmetId());
                continue;
            }

            // po nastavniku
            List<DrziPredmetLiteDTO> sortedCand = candidates.stream()
                    .sorted(
                            Comparator.comparing(
                                            (DrziPredmetLiteDTO x) -> Optional.ofNullable(x.getNastavnikImePrezime()).orElse("")
                                    )
                                    .thenComparing(
                                            (DrziPredmetLiteDTO x) -> Optional.ofNullable(x.getId()).orElse(Long.MAX_VALUE)
                                    )
                    )
                    .toList();


            for (DrziPredmetLiteDTO dp : sortedCand) {
                String lbl = formatPredmetLabel(pp.getSifra(), pp.getNaziv(), pp.getEspb())
                        + " • " + nvl(dp.getNastavnikImePrezime());
                out.add(DrziChoice.item(dp.getId(), pp.getPredmetId(), pp.getEspb(), lbl, false));
            }
        }

        return out;
    }

    private List<DrziChoice> buildNepolozeniItems(
            List<PredmetDTO> nepolozeni,
            Map<Long, List<DrziPredmetLiteDTO>> drziByPredmet,
            Map<Long, PredmetOnProgramDTO> ppByPredmet,
            List<Long> missingPredmeti,
            Set<Long> alreadyPredmetIds
    ) {
        if (nepolozeni == null) nepolozeni = List.of();

        List<DrziChoice> out = new ArrayList<>();
        boolean addedHeader = false;

        for (PredmetDTO p : nepolozeni) {
            if (p == null || p.getId() == null) continue;
            if (alreadyPredmetIds.contains(p.getId())) continue;

            List<DrziPredmetLiteDTO> candidates = drziByPredmet.get(p.getId());
            if (candidates == null || candidates.isEmpty()) {
                missingPredmeti.add(p.getId());
                continue;
            }

            if (!addedHeader) {
                out.add(DrziChoice.header("Nepoloženi (van plana / dopuna)"));
                addedHeader = true;
            }

            Integer espb = p.getEspb();
            // ako postoji u pp map (u slučaju da je ipak u planu), uzmi espb odatle kao "source of truth"
            PredmetOnProgramDTO pp = ppByPredmet.get(p.getId());
            if (pp != null && pp.getEspb() != null) espb = pp.getEspb();

            List<DrziPredmetLiteDTO> sortedCand = candidates.stream()
                    .sorted(
                            Comparator.comparing(
                                            (DrziPredmetLiteDTO x) -> Optional.ofNullable(x.getNastavnikImePrezime()).orElse("")
                                    )
                                    .thenComparing(
                                            (DrziPredmetLiteDTO x) -> Optional.ofNullable(x.getId()).orElse(Long.MAX_VALUE)
                                    )
                    )
                    .toList();

            boolean firstSelected = false;
            for (DrziPredmetLiteDTO dp : sortedCand) {
                String lbl = formatPredmetLabel(p.getSifra(), p.getNaziv(), espb)
                        + " • " + nvl(dp.getNastavnikImePrezime());
                DrziChoice it = DrziChoice.item(dp.getId(), p.getId(), espb, lbl, true);
                if (!firstSelected) {
                    it.setSelected(true); // nepoloženi automatski čekirani (jedan nastavnik default)
                    firstSelected = true;
                }
                out.add(it);
            }
        }

        return out;
    }

    private List<DrziChoice> buildObnovaGroupedItems(
            List<PredmetDTO> nepolozeni,
            Map<Long, List<DrziPredmetLiteDTO>> drziByPredmet,
            Map<Long, Integer> semestarByPredmet,
            List<Long> missing
    ) {
        List<DrziChoice> base = new ArrayList<>();

        // map predmetId -> semestar za sortiranje
        List<PredmetDTO> sorted = nepolozeni.stream()
                .filter(p -> p != null && p.getId() != null)
                .sorted(Comparator
                        .comparing((PredmetDTO p) -> Optional.ofNullable(semestarByPredmet.get(p.getId())).orElse(999))
                        .thenComparing(p -> Optional.ofNullable(p.getSifra()).orElse(""))
                        .thenComparing(p -> Optional.ofNullable(p.getNaziv()).orElse(""))
                )
                .toList();

        Integer lastYear = null;
        Integer lastHalf = null;

        for (PredmetDTO p : sorted) {
            Integer sem = semestarByPredmet.get(p.getId());
            Integer year = (sem == null) ? null : ((sem + 1) / 2);
            Integer half = (sem == null) ? null : (sem % 2);

            if (!Objects.equals(lastYear, year)) {
                lastYear = year;
                lastHalf = null;
                base.add(DrziChoice.header(year == null ? "Godina (nepoznato)" : ("Godina " + year)));
            }
            if (!Objects.equals(lastHalf, half) && half != null) {
                lastHalf = half;
                base.add(DrziChoice.header("   " + (half == 1 ? "I semestar" : "II semestar")));
            }

            List<DrziPredmetLiteDTO> candidates = drziByPredmet.get(p.getId());
            if (candidates == null || candidates.isEmpty()) {
                missing.add(p.getId());
                continue;
            }

            List<DrziPredmetLiteDTO> sortedCand = candidates.stream()
                    .sorted(
                            Comparator.comparing(
                                            DrziPredmetLiteDTO::getNastavnikImePrezime,
                                            Comparator.nullsFirst(String::compareToIgnoreCase)
                                    )
                                    .thenComparing(
                                            DrziPredmetLiteDTO::getId,
                                            Comparator.nullsLast(Long::compareTo)
                                    )
                    )
                    .toList();


            boolean first = true;
            for (DrziPredmetLiteDTO dp : sortedCand) {
                String lbl = formatPredmetLabel(p.getSifra(), p.getNaziv(), p.getEspb())
                        + " • " + nvl(dp.getNastavnikImePrezime());
                DrziChoice it = DrziChoice.item(dp.getId(), p.getId(), p.getEspb(), lbl, true);
                if (first) {
                    it.setSelected(true); // default: jedan nastavnik prečekiran
                    first = false;
                }
                base.add(it);
            }
        }

        return base;
    }

    private Callback<ListView<DrziChoice>, ListCell<DrziChoice>> drziChoiceCellFactory() {
        return lv -> new ListCell<>() {
            private final CheckBox cb = new CheckBox();
            private final Label lbl = new Label();
            private final HBox box = new HBox(10, cb, lbl);

            @Override
            protected void updateItem(DrziChoice item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }

                if (item.isHeader()) {
                    cb.selectedProperty().unbind();
                    cb.setVisible(false);
                    cb.setManaged(false);

                    lbl.setText(item.getLabel());
                    lbl.setStyle("-fx-font-weight: bold;");
                    setGraphic(lbl);
                } else {
                    cb.setManaged(true);
                    cb.setVisible(true);

                    cb.selectedProperty().unbind();
                    cb.selectedProperty().bindBidirectional(item.selectedProperty());

                    lbl.setText(item.getLabel());
                    lbl.setStyle(item.isNepolozen() ? "-fx-font-weight: bold;" : "");

                    setGraphic(box);
                }
            }
        };
    }

    // =========================
    // Inner DTOs for UI
    // =========================

    public static class UpisanaGodinaRow {
        private final Long id;
        private final String tip;
        private final Integer godina;
        private final LocalDate datum;
        private final String napomena;

        public UpisanaGodinaRow(Long id, String tip, Integer godina, LocalDate datum, String napomena) {
            this.id = id;
            this.tip = tip;
            this.godina = godina;
            this.datum = datum;
            this.napomena = napomena;
        }

        public Long getId() { return id; }
        public String getTip() { return tip; }
        public Integer getGodina() { return godina; }
        public LocalDate getDatum() { return datum; }
        public String getNapomena() { return napomena; }
    }


    private static class ObnovaDialogResult {
        final List<Long> drziPredmetIds;
        final Integer obnavljaGodinu;

        ObnovaDialogResult(List<Long> drziPredmetIds, Integer obnavljaGodinu) {
            this.drziPredmetIds = drziPredmetIds;
            this.obnavljaGodinu = obnavljaGodinu;
        }
    }


    private static class DrziChoice {
        private final boolean header;

        private final Long drziPredmetId;
        private final Long predmetId;
        private final Integer espb;
        private final String label;

        private final boolean nepolozen;
        private final SimpleBooleanProperty selected = new SimpleBooleanProperty(false);

        private DrziChoice(boolean header,
                           Long drziPredmetId,
                           Long predmetId,
                           Integer espb,
                           String label,
                           boolean nepolozen) {
            this.header = header;
            this.drziPredmetId = drziPredmetId;
            this.predmetId = predmetId;
            this.espb = espb;
            this.label = label;
            this.nepolozen = nepolozen;
        }

        static DrziChoice header(String text) {
            return new DrziChoice(true, null, null, null, text, false);
        }

        static DrziChoice item(Long drziId, Long predmetId, Integer espb, String label, boolean nepolozen) {
            return new DrziChoice(false, drziId, predmetId, espb, label, nepolozen);
        }

        public boolean isHeader() { return header; }
        public Long getDrziPredmetId() { return drziPredmetId; }
        public Long getPredmetId() { return predmetId; }
        public Integer getEspb() { return espb; }
        public String getLabel() { return label; }
        public boolean isNepolozen() { return nepolozen; }

        public boolean isSelected() { return selected.get(); }
        public void setSelected(boolean v) { selected.set(v); }
        public SimpleBooleanProperty selectedProperty() { return selected; }
    }
}
