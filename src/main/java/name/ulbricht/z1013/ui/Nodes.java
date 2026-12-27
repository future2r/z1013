package name.ulbricht.z1013.ui;

import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;

/// Small helpers for nodes.
public final class Nodes {

    private Nodes() {
    }

    /// Creates an empty label in the monospaced font.
    ///
    /// @param styleClass a further style class
    /// @return the label with the style classes `mono` and `styleClass`
    public static Label mono(final String styleClass) {
        final var label = new Label();
        label.getStyleClass().addAll("mono", styleClass);
        return label;
    }

    /// Creates a label.
    ///
    /// @param text the text
    /// @param styleClass the style class
    /// @return the label
    public static Label label(final String text, final String styleClass) {
        final var label = new Label(text);
        label.getStyleClass().add(styleClass);
        return label;
    }

    /// Creates a label for a longer text that may take several lines.
    ///
    /// @param text the text
    /// @param styleClass the style class
    /// @return the label
    public static Label wrappedLabel(final String text, final String styleClass) {
        final var label = label(text, styleClass);
        label.setWrapText(true);
        return label;
    }

    /// Creates the content of a sidebar tab, which scrolls when it is too high.
    ///
    /// @param spacing the space between the parts
    /// @param parts the parts from top to bottom
    /// @return the content
    public static ScrollPane scrollingPanel(final double spacing, final Node... parts) {
        final var content = new VBox(spacing, parts);
        content.getStyleClass().add("panel");
        final var panel = new ScrollPane(content);
        panel.setFitToWidth(true);
        panel.getStyleClass().add("panel-scroll");
        return panel;
    }

    /// Sets the inline style of a node, but only when it changes: a new style applies the CSS again
    /// and lays the node out again.
    ///
    /// @param node the node
    /// @param style the inline style
    public static void restyle(final Node node, final String style) {
        if (!style.equals(node.getStyle())) {
            node.setStyle(style);
        }
    }

    /// Adds or removes a style class, keeping it at most once.
    ///
    /// @param node the node
    /// @param styleClass the style class
    /// @param on `true` to add it, `false` to remove it
    public static void setClass(final Node node, final String styleClass, final boolean on) {
        if (on && !node.getStyleClass().contains(styleClass)) {
            node.getStyleClass().add(styleClass);
        } else if (!on) {
            node.getStyleClass().remove(styleClass);
        }
    }
}
