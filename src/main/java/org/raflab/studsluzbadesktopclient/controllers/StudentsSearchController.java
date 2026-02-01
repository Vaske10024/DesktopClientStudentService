package org.raflab.studsluzbadesktopclient.controllers;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.beans.property.SimpleStringProperty;
import org.raflab.studsluzba.model.dtos.StudentDTO;
import org.raflab.studsluzbadesktopclient.MainView;
import org.raflab.studsluzbadesktopclient.services.StudentApi;
import org.raflab.studsluzbadesktopclient.utils.FxDialogs;
import org.springframework.stereotype.Component;

@Component
public class StudentsSearchController {

    private final StudentApi api;
    private final MainView mainView;

    public StudentsSearchController(StudentApi api, MainView mainView) {
        this.api = api;
        this.mainView = mainView;
    }

    @FXML private TextField tfIme;
    @FXML private TextField tfPrezime;
    @FXML private TextField tfProgram;
    @FXML private TextField tfGodina;
    @FXML private TextField tfBroj;

    @FXML private TextField tfPage;
    @FXML private TextField tfSize;

    @FXML private TableView<StudentDTO> tbl;
    @FXML private TableColumn<StudentDTO, String> indeksColumn;
    @FXML private TableColumn<StudentDTO, String> imeColumn;
    @FXML private TableColumn<StudentDTO, String> prezimeColumn;
    @FXML private TableColumn<StudentDTO, Integer> godinaColumn;

    @FXML
    public void initialize() {
        // Indeks prikaz: SP godinaUpisa/broj
        indeksColumn.setCellValueFactory(cd -> {
            StudentDTO s = cd.getValue();
            if (s == null) return new SimpleStringProperty("");
            String sp = s.getStudProgramOznaka() == null ? "" : s.getStudProgramOznaka();
            return new SimpleStringProperty(sp + " " + s.getGodinaUpisa() + "/" + s.getBroj());
        });

        imeColumn.setCellValueFactory(new PropertyValueFactory<>("ime"));
        prezimeColumn.setCellValueFactory(new PropertyValueFactory<>("prezime"));
        godinaColumn.setCellValueFactory(new PropertyValueFactory<>("godinaUpisa"));

        tbl.setItems(FXCollections.observableArrayList());

        // Double click -> profil
        tbl.setRowFactory(tv -> {
            TableRow<StudentDTO> row = new TableRow<>();
            row.setOnMouseClicked(ev -> {
                if (ev.getClickCount() == 2 && !row.isEmpty()) {
                    openProfile(row.getItem());
                }
            });
            return row;
        });
    }

    @FXML
    public void onSearch() {
        try {
            String ime = blankToNull(tfIme);
            String prezime = blankToNull(tfPrezime);
            String sp = blankToNull(tfProgram);
            Integer godinaUpisa = parseIntOrNull(tfGodina);
            Integer broj = parseIntOrNull(tfBroj);

            int page = parseIntOrDefault(tfPage, 0);
            int size = parseIntOrDefault(tfSize, 10);

            var list = api.search(ime, prezime, sp, godinaUpisa, broj, page, size);
            tbl.getItems().setAll(list == null ? java.util.List.of() : list);

        } catch (Exception ex) {
            FxDialogs.error("Greška", ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void openProfile(StudentDTO s) {
        if (s == null || s.getIdIndeks() == null) {
            FxDialogs.info("Profil", "Ne mogu da otvorim profil (nedostaje idIndeks).");
            return;
        }
        System.setProperty("active.indeks.id", String.valueOf(s.getIdIndeks()));
        mainView.navigateCenter("profile.fxml");
    }

    private static String blankToNull(TextField tf) {
        if (tf == null) return null;
        String s = tf.getText();
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    private static Integer parseIntOrNull(TextField tf) {
        String s = blankToNull(tf);
        if (s == null) return null;
        try { return Integer.parseInt(s); }
        catch (NumberFormatException ex) { return null; }
    }

    private static int parseIntOrDefault(TextField tf, int def) {
        String s = blankToNull(tf);
        if (s == null) return def;
        try { return Integer.parseInt(s); }
        catch (NumberFormatException ex) { return def; }
    }
}
