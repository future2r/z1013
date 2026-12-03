package name.ulbricht.z1013;

import java.util.ResourceBundle;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.layout.BorderPane;
import javafx.stage.Screen;
import javafx.stage.Stage;

/// The main window of the emulator.
public final class Z1013App extends Application {

    private static final double PREFERRED_WIDTH = 1480;
    private static final double PREFERRED_HEIGHT = 1100;
    // Largest part of the screen the window takes at start
    private static final double SCREEN_SHARE = 0.9;

    /// Created by the JavaFX launcher.
    public Z1013App() {
    }

    @Override
    public void start(final Stage stage) {
        final var messages = ResourceBundle.getBundle("name.ulbricht.z1013.messages");
        final var bounds = Screen.getPrimary().getVisualBounds();
        final var scale = Math.min(1, Math.min(bounds.getWidth() * SCREEN_SHARE / PREFERRED_WIDTH,
                bounds.getHeight() * SCREEN_SHARE / PREFERRED_HEIGHT));
        stage.setTitle(messages.getString("app.title"));
        stage.setScene(new Scene(new BorderPane(), PREFERRED_WIDTH * scale, PREFERRED_HEIGHT * scale));
        stage.show();
    }
}
