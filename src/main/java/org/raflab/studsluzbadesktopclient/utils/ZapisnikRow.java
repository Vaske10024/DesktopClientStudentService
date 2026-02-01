package org.raflab.studsluzbadesktopclient.utils;

import java.io.Serializable;

public class ZapisnikRow implements Serializable {
    private Integer rb;
    private String sp;
    private Integer godina;
    private Integer broj;
    private String ime;
    private String prezime;
    private Integer predispit;
    private Integer ispit;
    private Integer ukupno;
    private Integer ocena;
    private String napomena;

    public ZapisnikRow() {}

    public ZapisnikRow(Integer rb, String sp, Integer godina, Integer broj, String ime, String prezime,
                       Integer predispit, Integer ispit, Integer ukupno, Integer ocena, String napomena) {
        this.rb = rb;
        this.sp = sp;
        this.godina = godina;
        this.broj = broj;
        this.ime = ime;
        this.prezime = prezime;
        this.predispit = predispit;
        this.ispit = ispit;
        this.ukupno = ukupno;
        this.ocena = ocena;
        this.napomena = napomena;
    }

    public Integer getRb() { return rb; }
    public String getSp() { return sp; }
    public Integer getGodina() { return godina; }
    public Integer getBroj() { return broj; }
    public String getIme() { return ime; }
    public String getPrezime() { return prezime; }
    public Integer getPredispit() { return predispit; }
    public Integer getIspit() { return ispit; }
    public Integer getUkupno() { return ukupno; }
    public Integer getOcena() { return ocena; }
    public String getNapomena() { return napomena; }
}
