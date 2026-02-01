package org.raflab.studsluzbadesktopclient.nav;

import java.util.Map;


public interface NavigationStateful {
    Map<String, Object> captureState();
    void applyState(Map<String, Object> state);
}
