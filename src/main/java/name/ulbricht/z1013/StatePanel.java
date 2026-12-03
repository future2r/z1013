package name.ulbricht.z1013;

import java.util.ResourceBundle;
import java.util.stream.Collectors;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/// The State tab of the sidebar: CPU registers and flags, the program around PC, the memory
/// map, the PIO with the keyboard, and the performance.
final class StatePanel {

    private static final String[] REGISTERS = {"AF", "BC", "DE", "HL", "IX", "IY", "SP", "PC", "AF'", "BC'", "DE'",
        "HL'", "I", "R"};
    private static final int PC = 7;
    // The first twelve registers are pairs, I and R are bytes
    private static final int PAIRS = 12;
    private static final int REGISTER_COLUMNS = 4;
    private static final String[] FLAGS = {"S", "Z", "H", "P/V", "N", "C"};
    private static final int[] FLAG_BITS = {0x80, 0x40, 0x10, 0x04, 0x02, 0x01};
    private static final int LINES = 10;
    private static final int LINES_BEFORE = 3;
    private static final int GAP = 6;
    private static final double MEGA = 1e6;
    private static final double PERCENT = 100.0;
    private static final int ADDRESS_SPACE = 0x10000;
    private static final int UNMAPPED = 0x0800;

    private final Z1013 computer;
    private final ResourceBundle messages;
    private final Disassembler disassembler;
    private final Label[] registerValues = new Label[REGISTERS.length];
    private final Label[] flags = new Label[FLAGS.length];
    private final Label interrupts = new Label();
    private final HBox[] lines = new HBox[LINES];
    private final Label[] lineAddresses = new Label[LINES];
    private final Label[] lineBytes = new Label[LINES];
    private final Label[] lineTexts = new Label[LINES];
    private final GridPane memoryBar = new GridPane();
    private final Label ram = new Label();
    private final Label free = new Label();
    private final Label portA = new Label();
    private final Label portB = new Label();
    private final Label column = new Label();
    private final Label pressed = new Label();
    private final Label clock = new Label();
    private final Label frames = new Label();
    private final Label cycles = new Label();
    private final ScrollPane root;
    private RamSize shownRamSize;

    /// Creates the panel.
    ///
    /// @param computer the computer to show
    /// @param messages the texts of the user interface
    StatePanel(final Z1013 computer, final ResourceBundle messages) {
        this.computer = computer;
        this.messages = messages;
        this.disassembler = new Disassembler(computer::read);
        final var content = new VBox(18, cpu(), program(), memory(), pio(), performance());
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

    /// Shows the current state.
    ///
    /// @param clockHz the clock rate measured over the last second
    /// @param framesPerSecond the frames shown in the last second
    void update(final double clockHz, final double framesPerSecond) {
        final var cpu = this.computer.cpu();
        final int[] values = {cpu.af(), cpu.bc(), cpu.de(), cpu.hl(), cpu.ix(), cpu.iy(), cpu.sp(), cpu.pc(),
            cpu.af2(), cpu.bc2(), cpu.de2(), cpu.hl2(), cpu.i(), cpu.r()};
        for (var index = 0; index < values.length; index++) {
            this.registerValues[index].setText(String.format(index < PAIRS ? "%04X" : "%02X", values[index]));
        }
        for (var index = 0; index < FLAGS.length; index++) {
            setClass(this.flags[index], "set", (cpu.af() & FLAG_BITS[index]) != 0);
        }
        final var on = text(cpu.iff1() ? "state.on" : "state.off");
        this.interrupts.setText(String.format(text("state.interrupts"), cpu.interruptMode(), on)
                + (cpu.halted() ? " · " + text("state.halted") : ""));

        final var pc = cpu.pc();
        final var instructions = this.disassembler.around(pc, LINES_BEFORE, LINES);
        for (var index = 0; index < LINES; index++) {
            final var instruction = instructions.get(index);
            final var bytes = new StringBuilder();
            for (var offset = 0; offset < instruction.length(); offset++) {
                bytes.append(offset > 0 ? " " : "")
                        .append(String.format("%02X", this.computer.read((instruction.address() + offset) & 0xFFFF)));
            }
            this.lineAddresses[index].setText(String.format("%04X", instruction.address() & 0xFFFF));
            this.lineBytes[index].setText(bytes.toString());
            this.lineTexts[index].setText(instruction.text());
            setClass(this.lines[index], "current", instruction.address() == pc);
        }

        updateMemoryMap();
        final var pio = this.computer.pio();
        this.portA.setText(port(pio.a()));
        this.portB.setText(port(pio.b()));
        final var keyboard = this.computer.keyboard();
        this.column.setText(String.valueOf(keyboard.column()));
        final var keys = keyboard.pressedKeys();
        this.pressed.setText(keys.isEmpty() ? text("state.none")
                : keys.stream().map(Keyboard::keyName).collect(Collectors.joining(" + ")));

        this.clock.setText(String.format("%.2f MHz", clockHz / MEGA));
        this.frames.setText(String.format("%.0f", framesPerSecond));
        this.cycles.setText(String.format("%.1f M", cpu.cycles() / MEGA));
    }

    private Node cpu() {
        final var grid = new GridPane(GAP, GAP);
        for (var index = 0; index < REGISTERS.length; index++) {
            final var name = new Label(REGISTERS[index]);
            name.getStyleClass().add("register-name");
            this.registerValues[index] = new Label();
            this.registerValues[index].getStyleClass().add("register-value");
            final var box = new VBox(2, name, this.registerValues[index]);
            box.getStyleClass().add("register");
            if (index == PC) {
                box.getStyleClass().add("current");
            }
            box.setMaxWidth(Double.MAX_VALUE);
            grid.add(box, index % REGISTER_COLUMNS, index / REGISTER_COLUMNS);
        }
        for (var index = 0; index < REGISTER_COLUMNS; index++) {
            final var constraints = new ColumnConstraints();
            constraints.setPercentWidth(PERCENT / REGISTER_COLUMNS);
            grid.getColumnConstraints().add(constraints);
        }
        final var flagRow = new HBox(GAP);
        flagRow.setAlignment(Pos.CENTER_LEFT);
        for (var index = 0; index < FLAGS.length; index++) {
            this.flags[index] = new Label(FLAGS[index]);
            this.flags[index].getStyleClass().add("flag");
            flagRow.getChildren().add(this.flags[index]);
        }
        final var spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        this.interrupts.getStyleClass().add("secondary");
        flagRow.getChildren().addAll(spacer, this.interrupts);
        return section("state.cpu", grid, flagRow);
    }

    private Node program() {
        final var list = new VBox();
        list.getStyleClass().add("disassembly");
        for (var index = 0; index < LINES; index++) {
            this.lineAddresses[index] = mono("line-address");
            this.lineBytes[index] = mono("line-bytes");
            this.lineTexts[index] = mono("line-text");
            this.lines[index] = new HBox(this.lineAddresses[index], this.lineBytes[index], this.lineTexts[index]);
            this.lines[index].getStyleClass().add("line");
            list.getChildren().add(this.lines[index]);
        }
        return section("state.program", list);
    }

    private Node memory() {
        this.memoryBar.getStyleClass().add("memory-bar");
        final var video = new Label("■ " + text("state.video"));
        video.getStyleClass().add("memory-video");
        final var rom = new Label("■ " + text("state.rom"));
        rom.getStyleClass().add("memory-rom");
        this.ram.getStyleClass().add("memory-ram");
        this.free.getStyleClass().add("secondary");
        return section("state.memory", this.ram, this.memoryBar, this.free, video, rom);
    }

    // The bar shows the address space to scale; the small areas keep a minimum width
    private void updateMemoryMap() {
        final var size = this.computer.ramSize();
        if (size == this.shownRamSize) {
            return;
        }
        this.shownRamSize = size;
        this.ram.setText("■ " + String.format(text("state.ram"), 0, size.bytes() - 1));
        this.free.setText(size.bytes() < Z1013.VIDEO_RAM ? String.format(text("state.free"), size.bytes()) : "");
        this.free.setVisible(size.bytes() < Z1013.VIDEO_RAM);
        this.free.setManaged(size.bytes() < Z1013.VIDEO_RAM);
        this.memoryBar.getChildren().clear();
        this.memoryBar.getColumnConstraints().clear();
        final int[] sizes = {size.bytes(), Z1013.VIDEO_RAM - size.bytes(), Z1013.VIDEO_RAM_SIZE, Rom.MONITOR_SIZE,
            UNMAPPED};
        final String[] classes = {"ram", "free", "video", "rom", "unmapped"};
        var position = 0;
        for (var index = 0; index < sizes.length; index++) {
            if (sizes[index] == 0) {
                continue;
            }
            final var constraints = new ColumnConstraints();
            constraints.setPercentWidth(PERCENT * sizes[index] / ADDRESS_SPACE);
            constraints.setMinWidth(GAP);
            this.memoryBar.getColumnConstraints().add(constraints);
            final var segment = new Region();
            segment.getStyleClass().addAll("segment", classes[index]);
            segment.setMaxWidth(Double.MAX_VALUE);
            this.memoryBar.add(segment, position++, 0);
        }
    }

    private Node pio() {
        final var grid = new GridPane(12, 4);
        grid.addColumn(0, secondary("state.portA"), secondary("state.portB"), secondary("state.column"),
                secondary("state.pressed"));
        grid.addColumn(1, this.portA, this.portB, this.column, this.pressed);
        return section("state.pio", grid);
    }

    private Node performance() {
        final var grid = new GridPane(12, 4);
        grid.addColumn(0, secondary("state.clock"), secondary("state.frames"), secondary("state.cycles"));
        grid.addColumn(1, this.clock, this.frames, this.cycles);
        return section("state.performance", grid);
    }

    private String port(final Pio.Port port) {
        return String.format(text("state.port"), port.mode(), port.output(), port.ioMask());
    }

    private VBox section(final String title, final Node... content) {
        final var heading = new Label(text(title));
        heading.getStyleClass().add("section-title");
        final var box = new VBox(8, heading);
        box.getChildren().addAll(content);
        return box;
    }

    private Label secondary(final String key) {
        final var label = new Label(text(key));
        label.getStyleClass().add("secondary");
        return label;
    }

    private static Label mono(final String styleClass) {
        final var label = new Label();
        label.getStyleClass().addAll("mono", styleClass);
        return label;
    }

    private static void setClass(final Node node, final String styleClass, final boolean on) {
        if (on && !node.getStyleClass().contains(styleClass)) {
            node.getStyleClass().add(styleClass);
        } else if (!on) {
            node.getStyleClass().remove(styleClass);
        }
    }

    private String text(final String key) {
        return this.messages.getString(key);
    }
}
