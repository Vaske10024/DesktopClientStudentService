package org.raflab.studsluzbadesktopclient.nav;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.TabPane;
import javafx.scene.input.*;
import javafx.scene.layout.BorderPane;
import org.raflab.studsluzbadesktopclient.ContextFXMLLoader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URL;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Objects;

@Service
public class NavigationService {

    private final ContextFXMLLoader fxmlLoader;

    private final int maxDepth;

    private BorderPane root;

    private final Deque<NavEntry> back = new ArrayDeque<>();
    private final Deque<NavEntry> forward = new ArrayDeque<>();
    private NavEntry current;
    private static final String CONTROLLER_KEY = NavigationService.class.getName() + ".fxmlController";

    private volatile boolean restoring = false;

    public NavigationService(
            ContextFXMLLoader fxmlLoader,
            @Value("${app.nav.maxDepth:10}") int maxDepth
    ) {
        this.fxmlLoader = fxmlLoader;
        this.maxDepth = Math.max(1, maxDepth);
    }

    public void bindRoot(BorderPane root) {
        this.root = Objects.requireNonNull(root, "root");
    }

    public boolean isRestoring() {
        return restoring;
    }

    public NavEntry getCurrent() {
        return current;
    }

    public void navigate(String fxmlFileName) {
        navigate(fxmlFileName, Map.of());
    }


    public void navigate(String fxmlFileName, Map<String, Object> state) {
        ensureRoot();

        NavEntry next = new NavEntry(fxmlFileName, state == null ? Map.of() : state);
        if (next.equals(current)) return;

        // pre nego što napustimo trenutni ekran, uhvati realan state (npr. tab index)
        syncCurrentStateFromController();

        if (current != null) {
            pushBack(current);
        }
        forward.clear();
        activate(next);
    }

    private void syncCurrentStateFromController() {
        if (root == null || current == null) return;

        try {
            javafx.scene.Node center = root.getCenter();
            if (!(center instanceof Parent p)) return;

            Object controller = tryGetController(p);
            if (controller instanceof NavigationStateful ns) {
                Map<String, Object> st = ns.captureState();
                if (st != null) {
                    current = current.withState(st);
                }
            }
        } catch (Exception ignored) {
            // tiho ponašanje (bez stacktrace-a)
        }
    }

    /**
     * Record an in-place state change (e.g., Tab change) as a new history entry
     * without navigating to a different FXML.
     */
    public void recordStateChange(Map<String, Object> newState) {
        if (restoring) return;
        if (current == null) return;

        NavEntry next = current.withState(newState);
        if (next.equals(current)) return;

        pushBack(current);
        forward.clear();
        current = next;
    }

    public void goBack() {
        if (!canGoBack()) return;
        ensureRoot();

        // sačuvaj state pre povratka (npr. trenutni tab)
        syncCurrentStateFromController();

        NavEntry prev = back.removeLast();
        if (current != null) forward.addLast(current);

        activate(prev);
    }


    public void goForward() {
        if (!canGoForward()) return;
        ensureRoot();

        // sačuvaj state pre odlaska napred
        syncCurrentStateFromController();

        NavEntry next = forward.removeLast();
        if (current != null) back.addLast(current);
        trimBack();

        activate(next);
    }


    public boolean canGoBack() { return !back.isEmpty(); }
    public boolean canGoForward() { return !forward.isEmpty(); }

    public void installGlobalHandlers(Scene scene) {
        Objects.requireNonNull(scene, "scene");

        // Mouse button 4/5
        scene.addEventFilter(MouseEvent.MOUSE_PRESSED, e -> {
            if (e.getButton() == MouseButton.BACK) {
                goBack();
                e.consume();
            } else if (e.getButton() == MouseButton.FORWARD) {
                goForward();
                e.consume();
            }
        });

        // Touchpad gestures
        scene.addEventFilter(SwipeEvent.SWIPE_LEFT, e -> {
            goBack();
            e.consume();
        });
        scene.addEventFilter(SwipeEvent.SWIPE_RIGHT, e -> {
            goForward();
            e.consume();
        });

        // Keyboard shortcuts: Ctrl+[ and Ctrl+]
        final KeyCombination backCombo = new KeyCodeCombination(KeyCode.OPEN_BRACKET, KeyCombination.CONTROL_DOWN);
        final KeyCombination forwardCombo = new KeyCodeCombination(KeyCode.CLOSE_BRACKET, KeyCombination.CONTROL_DOWN);

        scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (backCombo.match(e)) {
                goBack();
                e.consume();
            } else if (forwardCombo.match(e)) {
                goForward();
                e.consume();
            }
        });
    }

    private void activate(NavEntry entry) {
        ensureRoot();
        restoring = true;

        try {
            Parent node = loadFxmlIntoParent(entry.getFxml());
            root.setCenter(node);

            Object controller = tryGetController(node);

            NavEntry effective = entry;

            if (controller instanceof NavigationStateful ns) {
                try {
                    ns.applyState(entry.getState());
                    // posle applyState, uhvati realan state (ako controller postavlja default-e)
                    Map<String, Object> captured = ns.captureState();
                    if (captured != null) effective = entry.withState(captured);
                } catch (Exception ignored) {
                    // tiho ponašanje
                }
            }

            current = effective;
        } finally {
            restoring = false;
        }
    }


    private Parent loadFxmlIntoParent(String fxmlFileName) {
        String fullPath = "/fxml/" + fxmlFileName;
        URL url = NavigationService.class.getResource(fullPath);
        if (url == null) {
            throw new IllegalStateException("FXML nije pronađen: " + fullPath);
        }

        try {
            FXMLLoader loader = fxmlLoader.get(url);
            Parent rootNode = loader.load();

            // veži controller za root node da ga kasnije možemo dohvatiti (state capture/apply)
            Object controller = loader.getController();
            if (rootNode != null) {
                rootNode.getProperties().put(CONTROLLER_KEY, controller);
            }

            return rootNode;
        } catch (Exception e) {
            throw new RuntimeException("Ne mogu da učitam FXML: " + fullPath, e);
        }
    }


    private Object tryGetController(Parent node) {
        if (node == null) return null;
        try {
            return node.getProperties().get(CONTROLLER_KEY);
        } catch (Exception ignored) {
            return null;
        }
    }


    private void pushBack(NavEntry entry) {
        back.addLast(entry);
        trimBack();
    }

    private void trimBack() {
        while (back.size() > maxDepth) back.removeFirst();
    }

    private void ensureRoot() {
        if (root == null) throw new IllegalStateException("NavigationService root nije bindovan (MainView.createScene mora pozvati bindRoot).");
    }
}
