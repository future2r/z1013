package name.ulbricht.z1013;

import javafx.scene.Node;
import javafx.scene.control.Label;

/// Small helpers for the nodes of the sidebar tabs.
final class Nodes {

    private Nodes() {
    }

    /// Creates an empty label in the monospaced font.
    ///
    /// @param styleClass a further style class
    /// @return the label with the style classes `mono` and `styleClass`
    static Label mono(final String styleClass) {
        final var label = new Label();
        label.getStyleClass().addAll("mono", styleClass);
        return label;
    }

    /// Adds or removes a style class, keeping it at most once.
    ///
    /// @param node the node
    /// @param styleClass the style class
    /// @param on `true` to add it, `false` to remove it
    static void setClass(final Node node, final String styleClass, final boolean on) {
        if (on && !node.getStyleClass().contains(styleClass)) {
            node.getStyleClass().add(styleClass);
        } else if (!on) {
            node.getStyleClass().remove(styleClass);
        }
    }
}
