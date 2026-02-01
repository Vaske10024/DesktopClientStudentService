package org.raflab.studsluzbadesktopclient.utils;

import javafx.scene.control.Alert;
import javafx.scene.control.TextArea;

public class FxDialogs {
    public static void info(String header, String content) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle("Informacija");
        a.setHeaderText(header);
        a.setContentText(content);
        a.showAndWait();
    }

    public static void error(String header, String content) {
        Alert a = new Alert(Alert.AlertType.ERROR);
        a.setTitle("Greška");
        a.setHeaderText(header);
        a.setContentText(content);
        a.showAndWait();
    }

    public static void errorLong(String header, String content) {
        Alert a = new Alert(Alert.AlertType.ERROR);
        a.setTitle("Greška");
        a.setHeaderText(header);
        TextArea area = new TextArea(content);
        area.setEditable(false);
        area.setWrapText(true);
        a.getDialogPane().setContent(area);
        a.showAndWait();
    }
}
