module studsluzba.desktop.client {
    requires javafx.graphics;
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;

    requires spring.boot;
    requires spring.boot.autoconfigure;
    requires spring.context;
    requires spring.core;
    requires spring.beans;
    requires spring.web;

    requires com.fasterxml.jackson.databind;
    requires com.fasterxml.jackson.core;
    requires com.fasterxml.jackson.annotation;
    requires com.fasterxml.jackson.dataformat.xml;
    requires com.fasterxml.jackson.datatype.jsr310;

    requires lombok;
    requires jasperreports;
    requires dtos;
    requires com.github.librepdf.openpdf;

    exports org.raflab.studsluzbadesktopclient;
    exports org.raflab.studsluzbadesktopclient.utils;

    opens org.raflab.studsluzbadesktopclient to spring.core, spring.beans, spring.context;
    opens org.raflab.studsluzbadesktopclient.controllers;
    opens org.raflab.studsluzbadesktopclient.services
            to spring.core, spring.beans, spring.context;
    opens org.raflab.studsluzbadesktopclient.coder
            to spring.core, spring.beans, spring.context;


    opens org.raflab.studsluzbadesktopclient.nav
            to spring.core, spring.beans, spring.context;
}
