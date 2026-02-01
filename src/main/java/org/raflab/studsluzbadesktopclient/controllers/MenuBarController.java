package org.raflab.studsluzbadesktopclient.controllers;

import org.raflab.studsluzbadesktopclient.MainView;
import org.springframework.stereotype.Component;
import javafx.fxml.FXML;

import java.util.Map;

@Component
public class MenuBarController {

	private final MainView mainView;
	private final NastavniciViewState nastavnikViewState;

	public MenuBarController(MainView mainView, NastavniciViewState nastavnikViewState) {
		this.mainView = mainView;
		this.nastavnikViewState = nastavnikViewState;
	}

	@FXML public void openHome() { mainView.navigateCenter("home.fxml"); }

	// postojeći ekrani
	@FXML public void openStudentsSearch() { mainView.navigateCenter("studentsSearch.fxml"); }
	@FXML public void openStudentsByIndex() { mainView.navigateCenter("studentsByIndex.fxml"); }
	@FXML public void openStudentsBySrednja() { mainView.navigateCenter("studentsBySrednja.fxml"); }

	// NOVO: TabPane (Novi student / Indeksi)
	@FXML public void openStudentsAdmin() { mainView.navigateCenter("studentsAdmin.fxml"); }

	@FXML public void openPrograms() { mainView.navigateCenter("programs.fxml"); }
	@FXML public void openExams() { mainView.navigateCenter("exams.fxml"); }
	@FXML public void openReports() { mainView.navigateCenter("reports.fxml"); }

	@FXML
	public void openNastavniciTab() {
		nastavnikViewState.setInitialTabIndex(0); // može ostati kao fallback
		mainView.navigateCenter("nastavnici.fxml", Map.of("tab", 0));
	}


	@FXML
	public void openPredmetiTab() {
		nastavnikViewState.setInitialTabIndex(1);
		mainView.navigateCenter("nastavnici.fxml", Map.of("tab", 1));
	}


	@FXML
	public void openDrziPredmetTab() {
		nastavnikViewState.setInitialTabIndex(2);
		mainView.navigateCenter("nastavnici.fxml", Map.of("tab", 2));
	}


	// kompatibilnost (ako negde već zoveš)
	@FXML public void openSearchStudent() { openStudentsSearch(); }
}
