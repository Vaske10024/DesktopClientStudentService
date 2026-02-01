package org.raflab.studsluzbadesktopclient.controllers;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.springframework.stereotype.Component;

@Component
public class ReportsController {
    @FXML private Label lblInfo;
    @FXML public void initialize(){
        lblInfo.setText("Izveštaj o proseku po predmetu možeš pokrenuti u ekranu Programi/Predmeti (tamo se generiše PDF).");
    }
}
