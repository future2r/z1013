package name.ulbricht.z1013.sidebar;

import static name.ulbricht.z1013.ui.Nodes.label;
import static name.ulbricht.z1013.ui.Nodes.mono;
import static name.ulbricht.z1013.ui.Nodes.scrollingPanel;
import static name.ulbricht.z1013.ui.Nodes.wrappedLabel;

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
public final class CommandsPanel {

    // Syntax as in the original manual; the descriptions are in the messages ("command.<letter>")
    private static final String[] COMMANDS = {"A", "B hadr", "C adr1 adr2 anz", "D aadr eadr", "E sadr",
        "F aadr anz bb …", "G", "H", "I", "J sadr", "K aadr eadr bb", "L aadr eadr", "M aadr", "N", "R rg · R :",
        "S aadr eadr", "T aadr zadr anz", "W aaaa eeee"};
    private static final String[] CONTROL_KEYS = {"A", "G", "T", "U", "P", "Q"};

    private record Row(Node node, String text) {
    }

    private final ResourceBundle messages;
    private final Consumer<String> type;
    private final Runnable leave;
    private final List<Row> rows = new ArrayList<>();
    private final ScrollPane root;

    /// Creates the panel.
    ///
    /// @param messages the texts of the user interface
    /// @param type types text on the Z1013 keyboard
    /// @param leave gives the keyboard focus back to the Z1013 (Escape in the search field)
    public CommandsPanel(final ResourceBundle messages, final Consumer<String> type, final Runnable leave) {
        this.messages = messages;
        this.type = type;
        this.leave = leave;
        final var form = new Label("X aaaa bbbb cccc ⏎");
        form.getStyleClass().addAll("mono", "form");
        this.root = scrollingPanel(12, search(), form, wrappedLabel(text("commands.form"), "secondary"),
                label(text("commands.title"), "section-title"), commands(),
                label(text("commands.control"), "section-title"), controlKeys(),
                wrappedLabel(text("commands.click"), "secondary"));
    }

    /// Returns the panel.
    ///
    /// @return the node to put into the tab
    public Node node() {
        return this.root;
    }

    private TextField search() {
        final var search = new TextField();
        search.setPromptText(text("commands.search"));
        search.textProperty().addListener((_, _, value) -> filter(value));
        search.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                search.clear();
                this.leave.run();
            }
        });
        return search;
    }

    private VBox commands() {
        final var list = new VBox();
        list.getStyleClass().add("command-list");
        for (final var syntax : COMMANDS) {
            list.getChildren().add(command(syntax));
        }
        return list;
    }

    // A command to click; the search finds its syntax and its description
    private HBox command(final String syntax) {
        final var letter = syntax.substring(0, 1);
        final var takesParameters = syntax.length() > 1;
        final var description = text("command." + letter);
        final var syntaxLabel = mono("command-syntax");
        syntaxLabel.setText(syntax);
        final var descriptionLabel = new Label(description);
        descriptionLabel.setWrapText(true);
        HBox.setHgrow(descriptionLabel, Priority.ALWAYS);
        final var row = new HBox(10, syntaxLabel, descriptionLabel);
        row.getStyleClass().add("command");
        row.setOnMouseClicked(_ -> {
            this.type.accept(takesParameters ? letter + " " : letter);
            this.leave.run();
        });
        this.rows.add(new Row(row, (syntax + " " + description).toLowerCase(Locale.ROOT)));
        return row;
    }

    private GridPane controlKeys() {
        final var grid = new GridPane(12, 4);
        for (var index = 0; index < CONTROL_KEYS.length; index++) {
            grid.addRow(index, label("S4 " + CONTROL_KEYS[index], "mono"),
                    new Label(text("control." + CONTROL_KEYS[index])));
        }
        return grid;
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
