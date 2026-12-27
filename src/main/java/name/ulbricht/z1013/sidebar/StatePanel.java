package name.ulbricht.z1013.sidebar;

import static name.ulbricht.z1013.ui.Nodes.label;
import static name.ulbricht.z1013.ui.Nodes.mono;
import static name.ulbricht.z1013.ui.Nodes.scrollingPanel;
import static name.ulbricht.z1013.ui.Nodes.setClass;

import java.util.ResourceBundle;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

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

import name.ulbricht.z1013.disassembler.Disassembler;
import name.ulbricht.z1013.machine.Keyboard;
import name.ulbricht.z1013.machine.Pio;
import name.ulbricht.z1013.machine.RamSize;
import name.ulbricht.z1013.machine.Rom;
import name.ulbricht.z1013.machine.Z1013;

/// The State tab of the sidebar: CPU registers and flags, the program around PC, the memory
/// map, the PIO with the keyboard, and the performance.
public final class StatePanel {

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
    public StatePanel(final Z1013 computer, final ResourceBundle messages) {
        this.computer = computer;
        this.messages = messages;
        this.disassembler = new Disassembler(computer::read);
        this.root = scrollingPanel(18, cpu(), program(), memory(), pio(), performance());
    }

    /// Returns the panel.
    ///
    /// @return the node to put into the tab
    public Node node() {
        return this.root;
    }

    /// Shows the current state.
    ///
    /// @param clockHz the clock rate measured over the last second
    /// @param framesPerSecond the frames shown in the last second
    public void update(final double clockHz, final double framesPerSecond) {
        updateCpu();
        updateProgram();
        updateMemoryMap();
        updatePio();
        this.clock.setText(String.format("%.2f MHz", clockHz / MEGA));
        this.frames.setText(String.format("%.0f", framesPerSecond));
        this.cycles.setText(String.format("%.1f M", this.computer.cpu().cycles() / MEGA));
    }

    private void updateCpu() {
        final var cpu = this.computer.cpu();
        // In the order of REGISTERS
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
    }

    private void updateProgram() {
        final var pc = this.computer.cpu().pc();
        final var instructions = this.disassembler.around(pc, LINES_BEFORE, LINES);
        for (var index = 0; index < LINES; index++) {
            final var instruction = instructions.get(index);
            this.lineAddresses[index].setText(String.format("%04X", instruction.address() & 0xFFFF));
            this.lineBytes[index].setText(hexBytes(instruction));
            this.lineTexts[index].setText(instruction.text());
            setClass(this.lines[index], "current", instruction.address() == pc);
        }
    }

    private String hexBytes(final Disassembler.Instruction instruction) {
        return IntStream.range(0, instruction.length())
                .map(offset -> this.computer.read((instruction.address() + offset) & 0xFFFF))
                .mapToObj("%02X"::formatted)
                .collect(Collectors.joining(" "));
    }

    private void updatePio() {
        final var pio = this.computer.pio();
        this.portA.setText(port(pio.a()));
        this.portB.setText(port(pio.b()));
        final var keyboard = this.computer.keyboard();
        this.column.setText(String.valueOf(keyboard.column()));
        final var keys = keyboard.pressedKeys();
        this.pressed.setText(keys.isEmpty() ? text("state.none")
                : keys.stream().map(Keyboard::keyName).collect(Collectors.joining(" + ")));
    }

    private Node cpu() {
        final var grid = new GridPane(GAP, GAP);
        for (var index = 0; index < REGISTERS.length; index++) {
            grid.add(register(index), index % REGISTER_COLUMNS, index / REGISTER_COLUMNS);
        }
        for (var index = 0; index < REGISTER_COLUMNS; index++) {
            final var constraints = new ColumnConstraints();
            constraints.setPercentWidth(PERCENT / REGISTER_COLUMNS);
            grid.getColumnConstraints().add(constraints);
        }
        return section("state.cpu", grid, flags());
    }

    private Node register(final int index) {
        this.registerValues[index] = label("", "register-value");
        final var box = new VBox(2, label(REGISTERS[index], "register-name"), this.registerValues[index]);
        box.getStyleClass().add("register");
        if (index == PC) {
            box.getStyleClass().add("current");
        }
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }

    // The flags on the left, the state of the interrupts on the right
    private Node flags() {
        final var row = new HBox(GAP);
        row.setAlignment(Pos.CENTER_LEFT);
        for (var index = 0; index < FLAGS.length; index++) {
            this.flags[index] = label(FLAGS[index], "flag");
            row.getChildren().add(this.flags[index]);
        }
        final var spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        this.interrupts.getStyleClass().add("secondary");
        row.getChildren().addAll(spacer, this.interrupts);
        return row;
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
        this.ram.getStyleClass().add("memory-ram");
        this.free.getStyleClass().add("secondary");
        return section("state.memory", this.ram, this.memoryBar, this.free,
                label("■ " + text("state.video"), "memory-video"), label("■ " + text("state.rom"), "memory-rom"));
    }

    // The bar shows the address space to scale; the small areas keep a minimum width
    private void updateMemoryMap() {
        final var size = this.computer.ramSize();
        if (size == this.shownRamSize) {
            return;
        }
        this.shownRamSize = size;
        this.ram.setText("■ " + String.format(text("state.ram"), 0, size.bytes() - 1));
        final var gap = size.bytes() < Z1013.VIDEO_RAM;
        this.free.setText(gap ? String.format(text("state.free"), size.bytes()) : "");
        this.free.setVisible(gap);
        this.free.setManaged(gap);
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
        final var box = new VBox(8, label(text(title), "section-title"));
        box.getChildren().addAll(content);
        return box;
    }

    private Label secondary(final String key) {
        return label(text(key), "secondary");
    }

    private String text(final String key) {
        return this.messages.getString(key);
    }
}
