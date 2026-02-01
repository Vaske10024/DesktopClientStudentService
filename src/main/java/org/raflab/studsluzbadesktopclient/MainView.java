package org.raflab.studsluzbadesktopclient;

import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.BorderPane;
import org.raflab.studsluzbadesktopclient.nav.NavigationService;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URL;
import java.util.Map;

@Component
public class MainView {

	private final ApplicationContext appContext;
	private final NavigationService nav;
	private BorderPane root;

	public MainView(ApplicationContext appContext, NavigationService nav) {
		this.appContext = appContext;
		this.nav = nav;
	}

	public Scene createScene() {
		try {
			URL url = MainView.class.getResource("/fxml/main.fxml");
			if (url == null) {
				throw new IllegalStateException("FXML main.fxml nije pronađen: /fxml/main.fxml");
			}
			var loader = new javafx.fxml.FXMLLoader(url);
			loader.setControllerFactory(appContext::getBean);
			Parent loaded = loader.load();
			if (!(loaded instanceof BorderPane bp)) {
				throw new IllegalStateException("main.fxml root mora biti BorderPane.");
			}
			root = bp;

			// Bind root to NavigationService (required)
			nav.bindRoot(root);

			return new Scene(root);
		} catch (IOException e) {
			throw new RuntimeException("Ne mogu da učitam /fxml/main.fxml", e);
		}
	}

	/**
	 * All navigation must go through NavigationService (history).
	 */
	public void navigateCenter(String fxmlFileName) {
		navigateCenter(fxmlFileName, Map.of());
	}

	// ✅ NOVO (za stateful navigaciju npr. tab)
	public void navigateCenter(String fxmlFileName, Map<String, Object> state) {
		nav.navigate(fxmlFileName, state);
	}


}
