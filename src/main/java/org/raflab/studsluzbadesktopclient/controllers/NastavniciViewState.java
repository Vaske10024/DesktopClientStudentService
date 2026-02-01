package org.raflab.studsluzbadesktopclient.controllers;

import org.springframework.stereotype.Component;

@Component
public class NastavniciViewState {

    private int initialTabIndex = 0;

    public int getInitialTabIndex() {
        return initialTabIndex;
    }

    public void setInitialTabIndex(int initialTabIndex) {
        if (initialTabIndex < 0) initialTabIndex = 0;
        if (initialTabIndex > 2) initialTabIndex = 2;
        this.initialTabIndex = initialTabIndex;
    }
}
