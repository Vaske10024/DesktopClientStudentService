package org.raflab.studsluzbadesktopclient;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.raflab.studsluzbadesktopclient.nav.NavigationService;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootApplication
public class StudsluzbaFxClientApp extends Application {

    protected ConfigurableApplicationContext spring;

    public static void main(String[] args) {



        launch(StudsluzbaFxClientApp.class, args);
    }

    @Override
    public void init() {
        spring = SpringApplication.run(StudsluzbaFxClientApp.class);
    }

    @Override
    public void start(Stage stage) {
        stage.setTitle("Studentska služba");
        MainView mainView = spring.getBean(MainView.class);
        Scene scene = mainView.createScene();

        scene.getStylesheets().add(
                getClass().getResource("/css/application.css").toExternalForm()
        );


        // Install global history handlers (mouse4/5, swipe, ctrl+[ / ctrl+])
        NavigationService nav = spring.getBean(NavigationService.class);
        nav.installGlobalHandlers(scene);

        stage.setScene(scene);
        stage.show();

        // Ensure you have an initial view (home)
        mainView.navigateCenter("home.fxml");
    }

    @Override
    public void stop() {
        spring.close();
        Platform.exit();
    }
}
