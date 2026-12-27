package name.ulbricht.z1013.sidebar;

import static name.ulbricht.z1013.ui.Nodes.label;
import static name.ulbricht.z1013.ui.Nodes.mono;
import static name.ulbricht.z1013.ui.Nodes.scrollingPanel;
import static name.ulbricht.z1013.ui.Nodes.setClass;
import static name.ulbricht.z1013.ui.Nodes.wrappedLabel;

import java.util.ResourceBundle;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;

import name.ulbricht.z1013.disassembler.Symbols;
import name.ulbricht.z1013.machine.Rom;
import name.ulbricht.z1013.machine.Z1013;

/// The Memory tab of the sidebar: memory as hex bytes and characters, eight bytes per row, where a
/// clicked byte takes two hex digits. Bytes written here are marked, the byte at PC is underlined,
/// and the monitor ROM and addresses without memory are grey and cannot be written.
public final class MemoryPanel {

    private static final int START = 0x0100;
    private static final int SCROLL_ROWS = 3;
    private static final int FIRST_PRINTABLE = 0x20;
    private static final int LAST_PRINTABLE = 0x7E;
    private static final int GAP = 6;

    private final Z1013 computer;
    private final ResourceBundle messages;
    private final HexEditor editor;
    private final TextField address = new TextField();
    private final ToggleButton follow;
    private final GridPane grid = new GridPane();
    private final Label[] rowAddresses = new Label[HexEditor.ROWS];
    private final Label[][] bytes = new Label[HexEditor.ROWS][HexEditor.COLUMNS];
    private final Label[] rowTexts = new Label[HexEditor.ROWS];
    private final Label info = new Label();
    private final ScrollPane root;
    private int pc = -1;
    private String message;

    /// Creates the panel, following the PC.
    ///
    /// @param computer the computer whose memory it shows
    /// @param messages the texts of the user interface
    public MemoryPanel(final Z1013 computer, final ResourceBundle messages) {
        this.computer = computer;
        this.messages = messages;
        this.editor = new HexEditor(computer);
        this.follow = new ToggleButton(text("memory.follow"));
        this.follow.setOnAction(_ -> {
            this.editor.setFollowing(this.follow.isSelected());
            this.message = null;
            update();
        });
        fillGrid();
        this.info.getStyleClass().add("secondary");
        this.root = scrollingPanel(10, label(text("memory.title"), "section-title"), addressBar(), this.grid, this.info,
                wrappedLabel(text("memory.hint"), "secondary"));
        update();
    }

    private HBox addressBar() {
        this.address.setPromptText(text("memory.address"));
        this.address.setPrefColumnCount(5);
        this.address.setTooltip(new Tooltip(text("memory.address.tooltip")));
        this.address.setOnAction(_ -> goTo(this.address.getText()));
        final var bar = new HBox(GAP, this.address, jump(String.format("%04X", START), START),
                jump(text("memory.video"), Z1013.VIDEO_RAM), jump(text("memory.rom"), Z1013.MONITOR), this.follow);
        bar.setAlignment(Pos.CENTER_LEFT);
        return bar;
    }

    // Each row: its address, the bytes and their characters
    private void fillGrid() {
        this.grid.getStyleClass().add("hex-grid");
        this.grid.setFocusTraversable(true);
        for (var row = 0; row < HexEditor.ROWS; row++) {
            this.rowAddresses[row] = mono("hex-address");
            this.grid.add(this.rowAddresses[row], 0, row);
            for (var column = 0; column < HexEditor.COLUMNS; column++) {
                this.bytes[row][column] = byteLabel(row, column);
                this.grid.add(this.bytes[row][column], column + 1, row);
            }
            this.rowTexts[row] = mono("hex-text");
            this.grid.add(this.rowTexts[row], HexEditor.COLUMNS + 1, row);
        }
        this.grid.addEventHandler(KeyEvent.KEY_PRESSED, this::keyPressed);
        this.grid.addEventHandler(KeyEvent.KEY_TYPED, this::keyTyped);
        this.grid.addEventHandler(ScrollEvent.SCROLL, this::scrolled);
    }

    private Label byteLabel(final int row, final int column) {
        final var label = mono("hex-byte");
        label.setOnMouseClicked(event -> click(event, row, column));
        return label;
    }

    /// Returns the panel.
    ///
    /// @return the node to put into the tab
    public Node node() {
        return this.root;
    }

    /// Returns whether a node belongs to the hex bytes, which then take the keys.
    ///
    /// @param node the node with the keyboard focus
    /// @return `true` for the bytes
    public boolean owns(final Node node) {
        return node == this.grid;
    }

    /// Forgets which bytes were written here, as after a reset.
    public void clearChanges() {
        this.editor.clearChanges();
    }

    /// Returns the button that follows the PC.
    ///
    /// @return the button
    public ToggleButton follow() {
        return this.follow;
    }

    /// Returns the line under the bytes.
    ///
    /// @return the text of the selected byte, or an error
    public String info() {
        return this.info.getText();
    }

    /// Returns the editor behind the panel.
    ///
    /// @return the editor
    public HexEditor editor() {
        return this.editor;
    }

    /// Shows the current memory; with "Follow PC" on, the PC is kept in view.
    public void update() {
        this.pc = this.computer.cpu().pc();
        this.editor.follow(this.pc);
        this.follow.setSelected(this.editor.following());
        for (var row = 0; row < HexEditor.ROWS; row++) {
            updateRow(row);
        }
        this.info.setText(this.message != null ? this.message : selectedByte());
        setClass(this.info, "error", this.message != null);
    }

    private void updateRow(final int row) {
        this.rowAddresses[row].setText(String.format("%04X", this.editor.address(row, 0)));
        final var text = new StringBuilder();
        for (var column = 0; column < HexEditor.COLUMNS; column++) {
            final var at = this.editor.address(row, column);
            final var value = this.computer.read(at);
            updateByte(this.bytes[row][column], at, value);
            text.append(value >= FIRST_PRINTABLE && value <= LAST_PRINTABLE ? (char) value : '.');
        }
        this.rowTexts[row].setText(text.toString());
    }

    private void updateByte(final Label label, final int at, final int value) {
        final var selected = at == this.editor.selected();
        final var halfTyped = selected && this.editor.pending() >= 0;
        label.setText(halfTyped ? String.format("%X_", this.editor.pending()) : String.format("%02X", value));
        setClass(label, "selected", selected);
        setClass(label, "changed", this.editor.changed(at));
        setClass(label, "pc", at == this.pc);
        setClass(label, "readonly", !this.computer.writable(at));
    }

    // The selected byte with its region and, if it has one, the name of its address in the monitor
    private String selectedByte() {
        final var selected = this.editor.selected();
        final var value = this.computer.read(selected);
        final var name = Symbols.name(selected);
        return String.format(text("memory.info"), selected, value, value, region(selected))
                + (name.isEmpty() ? "" : " · " + name);
    }

    /// Shows memory from a typed address on.
    ///
    /// @param typed one to four hex digits
    public void goTo(final String typed) {
        final var trimmed = typed.strip();
        if (!trimmed.matches("[0-9A-Fa-f]{1,4}")) {
            this.message = text("memory.invalid");
            update();
            return;
        }
        show(Integer.parseInt(trimmed, 16));
    }

    private Button jump(final String label, final int target) {
        final var button = new Button(label);
        button.setOnAction(_ -> show(target));
        return button;
    }

    private void show(final int target) {
        this.message = null;
        this.editor.show(target);
        this.address.setText(String.format("%04X", target));
        this.grid.requestFocus();
        update();
    }

    private void click(final MouseEvent event, final int row, final int column) {
        this.message = null;
        this.editor.select(this.editor.address(row, column));
        this.grid.requestFocus();
        update();
        event.consume();
    }

    private void keyPressed(final KeyEvent event) {
        final var shown = HexEditor.ROWS * HexEditor.COLUMNS;
        switch (event.getCode()) {
            case LEFT -> this.editor.move(-1);
            case RIGHT -> this.editor.move(1);
            case UP -> this.editor.move(-HexEditor.COLUMNS);
            case DOWN -> this.editor.move(HexEditor.COLUMNS);
            case PAGE_UP -> this.editor.move(-shown);
            case PAGE_DOWN -> this.editor.move(shown);
            case ESCAPE -> this.editor.cancel();
            default -> {
                return;
            }
        }
        this.message = null;
        update();
        event.consume();
    }

    private void keyTyped(final KeyEvent event) {
        final var typed = event.getCharacter();
        if (typed.length() != 1 || Character.digit(typed.charAt(0), 16) < 0) {
            return;
        }
        this.message = this.editor.type(typed.charAt(0)) ? null
                : String.format(text("memory.readOnly"), this.editor.selected());
        update();
        event.consume();
    }

    private void scrolled(final ScrollEvent event) {
        if (event.getDeltaY() == 0) {
            return;
        }
        this.message = null;
        this.editor.scroll(event.getDeltaY() > 0 ? -SCROLL_ROWS : SCROLL_ROWS);
        update();
        event.consume();
    }

    private String region(final int at) {
        if (at < this.computer.ramSize().bytes()) {
            return text("memory.region.ram");
        } else if (at >= Z1013.VIDEO_RAM && at < Z1013.MONITOR) {
            return text("memory.region.video");
        } else if (at >= Z1013.MONITOR && at < Z1013.MONITOR + Rom.MONITOR_SIZE) {
            return text("memory.region.rom");
        }
        return text("memory.region.none");
    }

    private String text(final String key) {
        return this.messages.getString(key);
    }
}
