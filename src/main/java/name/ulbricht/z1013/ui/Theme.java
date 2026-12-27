package name.ulbricht.z1013.ui;

import java.util.Objects;

import javafx.application.ColorScheme;
import javafx.application.Platform;
import javafx.scene.Node;

/// The look of the application: its style sheet and the light or dark theme.
public final class Theme {

    private static final String DARK = "dark";

    private Theme() {
    }

    /// Returns the style sheet of the application.
    ///
    /// @return the URL of the style sheet
    public static String stylesheet() {
        return Objects.requireNonNull(Theme.class.getResource("z1013.css")).toExternalForm();
    }

    /// Gives a node and everything in it the theme of the system.
    ///
    /// @param node the root of a scene or a dialog pane
    public static void followSystem(final Node node) {
        setDark(node, Platform.getPreferences().getColorScheme() == ColorScheme.DARK);
    }

    /// Gives a node and everything in it the light or the dark theme.
    ///
    /// @param node the root of a scene or a dialog pane
    /// @param dark `true` for the dark theme, `false` for the light one
    public static void setDark(final Node node, final boolean dark) {
        Nodes.setClass(node, DARK, dark);
    }
}
