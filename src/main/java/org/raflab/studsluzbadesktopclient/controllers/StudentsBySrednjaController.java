package org.raflab.studsluzbadesktopclient.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.raflab.studsluzba.model.dtos.StudentDTO;
import org.raflab.studsluzba.model.dtos.StudentPodaciResponse;
import org.raflab.studsluzbadesktopclient.MainView;
import org.raflab.studsluzbadesktopclient.services.StudentApi;
import org.raflab.studsluzbadesktopclient.utils.FxDialogs;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Component
public class StudentsBySrednjaController {

    private final StudentApi api;
    private final ObjectMapper om;
    private final MainView mainView;

    public StudentsBySrednjaController(StudentApi api, ObjectMapper om, MainView mainView) {
        this.api = api;
        this.om = om;
        this.mainView = mainView;
    }

    @FXML private TextField tfNaziv;
    @FXML private ListView<StudentPodaciResponse> lvResults;
    @FXML private TextArea taDetails;

    @FXML
    public void initialize() {
        lvResults.setItems(FXCollections.observableArrayList());

        lvResults.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(StudentPodaciResponse item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) setText(null);
                else setText(item.getIme() + " " + item.getPrezime());
            }
        });

        lvResults.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n == null) {
                taDetails.setText("");
                return;
            }
            try {
                taDetails.setText(om.writerWithDefaultPrettyPrinter().writeValueAsString(n));
            } catch (Exception e) {
                taDetails.setText(String.valueOf(n));
            }
        });

        // Double click -> profil
        lvResults.setOnMouseClicked(ev -> {
            if (ev.getClickCount() == 2) {
                StudentPodaciResponse sel = lvResults.getSelectionModel().getSelectedItem();
                if (sel != null) openProfileFromPodaci(sel);
            }
        });
    }

    @FXML
    public void onSearch() {
        try {
            String naziv = tfNaziv == null ? null : tfNaziv.getText();
            if (naziv == null || naziv.isBlank()) {
                FxDialogs.info("Srednja škola", "Unesi naziv srednje škole.");
                return;
            }

            List<StudentPodaciResponse> list = api.findBySrednja(naziv.trim());
            lvResults.setItems(FXCollections.observableArrayList(list == null ? List.of() : list));
            taDetails.setText("");

        } catch (Exception ex) {
            FxDialogs.error("Greška", ex.getMessage());
        }
    }

    private void openProfileFromPodaci(StudentPodaciResponse podaci) {
        try {
            // /po-srednjoj ne vraća indeks -> tražimo preko /api/student/search po imenu/prezimenu
            List<StudentDTO> candidates = api.search(
                    podaci.getIme(),
                    podaci.getPrezime(),
                    null, null, null,
                    0, 50
            );

            if (candidates == null || candidates.isEmpty()) {
                FxDialogs.info("Profil", "Nije pronađen indeks za ovog studenta preko pretrage.");
                return;
            }

            // jedan aktivan -> otvori
            List<StudentDTO> aktivni = candidates.stream().filter(StudentDTO::isAktivanIndeks).toList();
            if (aktivni.size() == 1) {
                openProfile(aktivni.get(0));
                return;
            }

            // jedan kandidat -> otvori
            if (candidates.size() == 1) {
                openProfile(candidates.get(0));
                return;
            }

            // više kandidata -> izbor (bez setConverter)
            List<StudentChoice> choices = candidates.stream()
                    .sorted(Comparator.comparing(StudentDTO::isAktivanIndeks).reversed())
                    .map(StudentChoice::new)
                    .toList();

            ChoiceDialog<StudentChoice> dialog = new ChoiceDialog<>(choices.get(0), choices);
            dialog.setTitle("Izbor indeksa");
            dialog.setHeaderText("Pronađeno je više indeksa za: " + podaci.getIme() + " " + podaci.getPrezime());
            dialog.setContentText("Izaberi indeks:");

            Optional<StudentChoice> chosen = dialog.showAndWait();
            chosen.ifPresent(sc -> openProfile(sc.dto));

        } catch (Exception ex) {
            FxDialogs.error("Greška", ex.getMessage());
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

    /**
     * Wrapper koji kontroliše prikaz u ChoiceDialog (ChoiceDialog koristi toString()).
     */
    private static final class StudentChoice {
        final StudentDTO dto;

        StudentChoice(StudentDTO dto) {
            this.dto = dto;
        }

        @Override
        public String toString() {
            if (dto == null) return "";
            String sp = dto.getStudProgramOznaka() == null ? "" : dto.getStudProgramOznaka();
            return (dto.isAktivanIndeks() ? "[AKTIVAN] " : "")
                    + sp + " " + dto.getGodinaUpisa() + "/" + dto.getBroj()
                    + " (idIndeks=" + dto.getIdIndeks() + ")";
        }
    }
}
