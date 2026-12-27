package name.ulbricht.z1013.files;

import java.nio.file.Path;
import java.util.Optional;
import java.util.OptionalInt;

import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.GridPane;

import name.ulbricht.z1013.machine.Program;
import name.ulbricht.z1013.machine.Z1013;
import name.ulbricht.z1013.ui.Dialogs;

/// Loads programs from files into the memory and saves parts of the memory as programs, with the
/// dialogs for both.
public final class ProgramFiles {

    private static final String DEFAULT_ADDRESS = "0100";
    private static final String DEFAULT_TYPE = "C";
    private static final String EXTENSION = ".z80";
    private static final int MAX_ADDRESS = 0xFFFF;
    private static final double GAP = 8;

    private final Z1013 computer;
    private final UserFiles files;
    private final Dialogs dialogs;

    /// Creates the access to the program files.
    ///
    /// @param computer the Z1013
    /// @param files the files the user chooses
    /// @param dialogs the dialogs of the main window
    public ProgramFiles(final Z1013 computer, final UserFiles files, final Dialogs dialogs) {
        this.computer = computer;
        this.files = files;
        this.dialogs = dialogs;
    }

    /// Lets the user choose a program and loads it.
    public void load() {
        this.files.chooseToRead(text("program.load"), this.files.programs())
                .flatMap(this::read)
                .ifPresent(program -> {
                    program.load(this.computer);
                    offerStart(program);
                });
    }

    /// Lets the user enter what to save and saves it.
    public void save() {
        final var form = new SaveForm();
        final var dialog = this.dialogs.prepare(new Dialog<ButtonType>());
        dialog.setTitle(text("program.save.title"));
        dialog.getDialogPane().setContent(form.node());
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            form.program().ifPresent(this::write);
        }
    }

    private Optional<Program> read(final Path file) {
        return this.files.read(file).flatMap(bytes ->
                Program.hasHeader(bytes) ? withHeader(file, bytes) : withoutHeader(file, bytes));
    }

    private Optional<Program> withHeader(final Path file, final byte[] bytes) {
        try {
            return Optional.of(Program.read(bytes));
        } catch (final IllegalArgumentException e) {
            this.files.showReadError(file, e);
            return Optional.empty();
        }
    }

    // A memory image: the user enters the address it belongs to
    private Optional<Program> withoutHeader(final Path file, final byte[] bytes) {
        if (bytes.length == 0 || bytes.length > Program.MAX_SIZE) {
            this.dialogs.showError(text("program.size"));
            return Optional.empty();
        }
        final var dialog = this.dialogs.prepare(new TextInputDialog(DEFAULT_ADDRESS));
        dialog.setTitle(text("program.address.title"));
        dialog.setContentText(text("program.address.text"));
        final var typed = dialog.showAndWait();
        if (typed.isEmpty()) {
            return Optional.empty();
        }
        final var address = parseAddress(typed.get());
        if (address.isEmpty()) {
            this.dialogs.showError(text("program.invalid"));
            return Optional.empty();
        }
        return Optional.of(Program.raw(bytes, address.getAsInt(), file.getFileName().toString()));
    }

    // Shows what was loaded. Only machine code can be started at its run address; BASIC programs and data cannot
    private void offerStart(final Program program) {
        final var start = new ButtonType(text("program.start"), ButtonBar.ButtonData.OK_DONE);
        final var close = new ButtonType(text("program.close"), ButtonBar.ButtonData.CANCEL_CLOSE);
        final var buttons = program.machineCode() ? new ButtonType[] {start, close} : new ButtonType[] {close};
        final var loaded = String.format(text("program.loaded.text"), program.name(), program.type(),
                program.start(), program.end(), program.run());
        final var title = text("program.loaded.title");
        final var alert = program.fits(this.computer)
                ? this.dialogs.alert(Alert.AlertType.INFORMATION, title, loaded, buttons)
                : this.dialogs.alert(Alert.AlertType.WARNING, title, loaded + "\n\n" + text("program.outside"),
                        buttons);
        // Started with the monitor command J, as one would on the Z1013
        if (alert.showAndWait().orElse(close) == start) {
            this.computer.keyboard().type(String.format("J %04X\r", program.run()));
        }
    }

    private void write(final Program program) {
        final var name = program.name().isEmpty() ? "program" : program.name();
        this.files.chooseToWriteAs(text("program.save"), name + EXTENSION, this.files.programs())
                .ifPresent(file -> this.files.write(file, program.toBytes()));
    }

    // A hex address from 0000 to FFFF
    private static OptionalInt parseAddress(final String text) {
        try {
            final var address = Integer.parseInt(text.strip(), 16);
            return address >= 0 && address <= MAX_ADDRESS ? OptionalInt.of(address) : OptionalInt.empty();
        } catch (final NumberFormatException e) {
            return OptionalInt.empty();
        }
    }

    private String text(final String key) {
        return this.dialogs.text(key);
    }

    /// The fields that describe the program to save.
    private final class SaveForm {

        private final TextField start = new TextField(DEFAULT_ADDRESS);
        private final TextField end = new TextField();
        private final TextField run = new TextField(DEFAULT_ADDRESS);
        private final TextField name = new TextField();
        private final TextField type = new TextField(DEFAULT_TYPE);

        Node node() {
            this.type.setPrefColumnCount(2);
            final var grid = new GridPane(GAP, GAP);
            grid.addRow(0, new Label(text("program.start.address")), this.start);
            grid.addRow(1, new Label(text("program.end.address")), this.end);
            grid.addRow(2, new Label(text("program.run.address")), this.run);
            grid.addRow(3, new Label(text("program.name")), this.name);
            grid.addRow(4, new Label(text("program.type")), this.type);
            return grid;
        }

        // The program in the memory, empty after an error in the addresses, which is shown
        Optional<Program> program() {
            final var first = parseAddress(this.start.getText());
            final var last = parseAddress(this.end.getText());
            final var entry = parseAddress(this.run.getText());
            if (first.isEmpty() || last.isEmpty() || entry.isEmpty()) {
                ProgramFiles.this.dialogs.showError(text("program.invalid"));
                return Optional.empty();
            }
            if (last.getAsInt() < first.getAsInt()) {
                ProgramFiles.this.dialogs.showError(text("program.order"));
                return Optional.empty();
            }
            final var typed = this.type.getText().strip();
            return Optional.of(Program.save(ProgramFiles.this.computer, first.getAsInt(), last.getAsInt(),
                    entry.getAsInt(), typed.isEmpty() ? ' ' : typed.charAt(0), this.name.getText().strip()));
        }
    }
}
