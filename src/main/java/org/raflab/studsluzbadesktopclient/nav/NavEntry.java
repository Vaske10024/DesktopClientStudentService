package org.raflab.studsluzbadesktopclient.nav;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;

public final class NavEntry {
    private final String fxml;                // e.g. "exams.fxml"
    private final Map<String, Object> state;  // e.g. {"tab": 1}

    public NavEntry(String fxml, Map<String, Object> state) {
        this.fxml = Objects.requireNonNull(fxml, "fxml");
        this.state = state == null ? Collections.emptyMap() : Map.copyOf(state);
    }

    public String getFxml() { return fxml; }
    public Map<String, Object> getState() { return state; }

    public NavEntry withState(Map<String, Object> newState) {
        return new NavEntry(this.fxml, newState);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof NavEntry that)) return false;
        return Objects.equals(fxml, that.fxml) && Objects.equals(state, that.state);
    }

    @Override
    public int hashCode() {
        return Objects.hash(fxml, state);
    }

    @Override
    public String toString() {
        return "NavEntry{" + "fxml='" + fxml + '\'' + ", state=" + state + '}';
    }
}
