package name.ulbricht.z1013;

import java.util.ResourceBundle;

import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.shape.Circle;

import name.ulbricht.z1013.machine.ClockRate;
import name.ulbricht.z1013.machine.Z1013;
import name.ulbricht.z1013.settings.KeyboardMode;
import name.ulbricht.z1013.surface.ScreenView;

/// The status bar under the work surface: run state, measured clock rate and speed (in percent of
/// the original 2 MHz), frames per second, RAM size and monitor on the left; keyboard input and
/// screen scaling on the right.
final class StatusBar {

    private static final double MEGA = 1_000_000;
    private static final double PERCENT = 100;
    private static final double DOT_RADIUS = 4;
    private static final double GAP = 18;
    private static final PseudoClass HALTED = PseudoClass.getPseudoClass("halted");

    private final Z1013 computer;
    private final ScreenView screen;
    private final ResourceBundle messages;
    private final Label runState = new Label();
    private final Label clock = new Label();
    private final Label frames = new Label();
    private final Label memory = new Label();
    private final Label keyboard = new Label();
    private final Label scale = new Label();
    private final HBox node;

    /// Creates the status bar.
    ///
    /// @param computer the Z1013
    /// @param screen the screen, for its scaling
    /// @param messages the texts of the user interface
    StatusBar(final Z1013 computer, final ScreenView screen, final ResourceBundle messages) {
        this.computer = computer;
        this.screen = screen;
        this.messages = messages;
        final var dot = new Circle(DOT_RADIUS);
        dot.getStyleClass().add("run-dot");
        this.runState.setGraphic(dot);
        this.runState.getStyleClass().add("run-state");
        final var spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        this.node = new HBox(GAP, this.runState, this.clock, this.frames, this.memory, spacer, this.keyboard,
                this.scale);
        this.node.getStyleClass().add("status-bar");
        showKeyboardMode(KeyboardMode.TRANSLATE);
        update(0, 0, false);
    }

    /// Returns the node to show.
    ///
    /// @return the status bar
    Node node() {
        return this.node;
    }

    /// Shows the current values.
    ///
    /// @param clockHz the clock rate measured over the last second
    /// @param framesPerSecond the frames shown over the last second
    /// @param paused whether the emulation is paused
    void update(final double clockHz, final double framesPerSecond, final boolean paused) {
        final var halted = this.computer.cpu().halted();
        this.runState.setText(text(runStateKey(paused, halted)));
        this.runState.pseudoClassStateChanged(HALTED, paused || halted);
        this.clock.setText(String.format(text("status.clock"), clockHz / MEGA,
                clockHz / ClockRate.ORIGINAL_HZ * PERCENT));
        this.frames.setText(String.format(text("status.frames"), framesPerSecond));
        this.memory.setText(String.format(text("status.memory"), this.computer.ramSize().kilobytes()));
        this.scale.setText(String.format(text("status.scale"), this.screen.scale()));
    }

    private static String runStateKey(final boolean paused, final boolean halted) {
        if (paused) {
            return "status.paused";
        }
        return halted ? "status.halted" : "status.running";
    }

    /// Shows how the PC keyboard drives the Z1013 keyboard.
    ///
    /// @param mode the keyboard mode
    void showKeyboardMode(final KeyboardMode mode) {
        this.keyboard.setText(text("status.keyboard." + mode.name()));
    }

    private String text(final String key) {
        return this.messages.getString(key);
    }
}
