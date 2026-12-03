package name.ulbricht.z1013;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.function.Consumer;

import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/// The Commands tab of the sidebar: the monitor commands with their syntax and the control keys.
/// Clicking a command types its letter, followed by a space if it takes parameters.
final class CommandsPanel {

    // Syntax as in the original manual; the descriptions are in the messages ("command.<letter>")
    private static final String[] COMMANDS = {"A", "B hadr", "C adr1 adr2 anz", "D aadr eadr", "E sadr",
        "F aadr anz bb …", "G", "H", "I", "J sadr", "K aadr eadr bb", "L aadr eadr", "M aadr", "N", "R rg · R :",
        "S aadr eadr", "T aadr zadr anz", "W aaaa eeee"};
    private static final String[] CONTROL_KEYS = {"A", "G", "T", "U", "P", "Q"};

    private record Row(Node node, String text) {
    }

    private final ResourceBundle messages;
    private final List<Row> rows = new ArrayList<>();
    private final ScrollPane root;

    /// Creates the panel.
    ///
    /// @param messages the texts of the user interface
    /// @param type types text on the Z1013 keyboard
    /// @param leave gives the keyboard focus back to the Z1013 (Escape in the search field)
    CommandsPanel(final ResourceBundle messages, final Consumer<String> type, final Runnable leave) {
        this.messages = messages;
        final var search = new TextField();
        search.setPromptText(text("commands.search"));
        search.textProperty().addListener((_, _, value) -> filter(value));
        search.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                search.clear();
                leave.run();
            }
        });

        final var form = new Label("X aaaa bbbb cccc ⏎");
        form.getStyleClass().addAll("mono", "form");
        final var formText = new Label(text("commands.form"));
        formText.setWrapText(true);
        formText.getStyleClass().add("secondary");

        final var list = new VBox();
        list.getStyleClass().add("command-list");
        for (final var syntax : COMMANDS) {
            final var letter = syntax.substring(0, 1);
            final var description = text("command." + letter);
            final var row = row(syntax, description);
            row.getStyleClass().add("command");
            row.setOnMouseClicked(_ -> {
                type.accept(syntax.length() > 1 ? letter + " " : letter);
                leave.run();
            });
            list.getChildren().add(row);
            this.rows.add(new Row(row, (syntax + " " + description).toLowerCase(Locale.ROOT)));
        }

        final var controls = new GridPane(12, 4);
        for (var index = 0; index < CONTROL_KEYS.length; index++) {
            final var key = new Label("S4 " + CONTROL_KEYS[index]);
            key.getStyleClass().add("mono");
            controls.addRow(index, key, new Label(text("control." + CONTROL_KEYS[index])));
        }
        final var controlTitle = new Label(text("commands.control"));
        controlTitle.getStyleClass().add("section-title");
        final var click = new Label(text("commands.click"));
        click.setWrapText(true);
        click.getStyleClass().add("secondary");
        final var title = new Label(text("commands.title"));
        title.getStyleClass().add("section-title");

        final var content = new VBox(12, search, form, formText, title, list, controlTitle, controls, click);
        content.getStyleClass().add("panel");
        this.root = new ScrollPane(content);
        this.root.setFitToWidth(true);
        this.root.getStyleClass().add("panel-scroll");
    }

    /// Returns the panel.
    ///
    /// @return the node to put into the tab
    Node node() {
        return this.root;
    }

    private static HBox row(final String syntax, final String description) {
        final var syntaxLabel = new Label(syntax);
        syntaxLabel.getStyleClass().addAll("mono", "command-syntax");
        final var descriptionLabel = new Label(description);
        descriptionLabel.setWrapText(true);
        HBox.setHgrow(descriptionLabel, Priority.ALWAYS);
        return new HBox(10, syntaxLabel, descriptionLabel);
    }

    // Shows the commands whose syntax or description contains the search text
    private void filter(final String search) {
        final var needle = search.strip().toLowerCase(Locale.ROOT);
        for (final var row : this.rows) {
            final var visible = needle.isEmpty() || row.text().contains(needle);
            row.node().setVisible(visible);
            row.node().setManaged(visible);
        }
    }

    private String text(final String key) {
        return this.messages.getString(key);
    }
}
