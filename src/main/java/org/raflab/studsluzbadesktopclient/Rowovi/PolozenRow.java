package org.raflab.studsluzbadesktopclient.Rowovi;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class PolozenRow {
    private String sifra;
    private String naziv;
    private Integer ocena;
    private String nacin;
    private String datum;
}