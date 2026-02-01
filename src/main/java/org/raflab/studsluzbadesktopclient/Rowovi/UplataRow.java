package org.raflab.studsluzbadesktopclient.Rowovi;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class UplataRow {
    private Long id;
    private String datum;
    private Integer iznosRsd;
    private Double srednjiKursEur;
}