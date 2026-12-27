package name.ulbricht.z1013;

import java.util.Arrays;
import java.util.ResourceBundle;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.ToolBar;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

import name.ulbricht.z1013.machine.ClockRate;
import name.ulbricht.z1013.settings.Settings;
import name.ulbricht.z1013.ui.Icons;

/// The toolbar: run control, programs and screenshot, tape, clock rate, the view and About.
final class MainToolBar {

    private static final long MEGAHERTZ = 1_000_000;

    /// What the buttons do.
    interface Actions {

        /// Stops or continues the emulation.
        ///
        /// @param paused `true` to stop it
        void pause(boolean paused);

        /// Runs one instruction while the emulation is paused.
        void step();

        /// Loads a program from a file.
        void loadProgram();

        /// Saves a part of the memory as a program.
        void saveProgram();

        /// Saves the Z1013 screen as a picture.
        void saveScreenshot();

        /// Changes the settings.
        ///
        /// @param change makes the new settings from the current ones
        void change(UnaryOperator<Settings> change);

        /// Fills the screen with the window or goes back.
        ///
        /// @param on `true` to fill the screen
        void fullScreen(boolean on);

        /// Shows the settings dialog.
        void showSettings();

        /// Shows the About dialog.
        void showAbout();
    }

    private final Actions actions;
    private final ResourceBundle messages;
    private final ToggleButton pause;
    private final ToggleGroup clockRate = new ToggleGroup();
    private final ToggleButton picture;
    private final ToggleButton fullScreen;
    private final ToggleButton keyboard;
    private final ToggleButton sidebar;
    private final ToolBar node;

    /// Creates the toolbar.
    ///
    /// @param actions what the buttons do
    /// @param tape the menu of the tape deck
    /// @param messages the texts of the user interface
    MainToolBar(final Actions actions, final MenuButton tape, final ResourceBundle messages) {
        this.actions = actions;
        this.messages = messages;
        this.pause = toggle(Icons.PAUSE, "pause.tooltip", actions::pause);
        this.pause.selectedProperty().addListener((_, _, paused) ->
                this.pause.setGraphic((paused ? Icons.PLAY : Icons.PAUSE).create()));
        final var step = button(Icons.STEP, "step.tooltip", actions::step);
        step.disableProperty().bind(this.pause.selectedProperty().not());
        this.picture = toggle(Icons.PICTURE, "picture.tooltip",
                on -> actions.change(settings -> settings.withPictureOnly(on)));
        this.fullScreen = toggle(Icons.FULL_SCREEN, "fullscreen.tooltip", actions::fullScreen);
        this.keyboard = toggle(Icons.KEYBOARD, "keyboard.tooltip",
                on -> actions.change(settings -> settings.withKeyboardVisible(on)));
        // Without the work surface there is no keyboard to show
        this.keyboard.disableProperty().bind(this.picture.selectedProperty());
        this.sidebar = toggle(Icons.SIDEBAR, "sidebar.tooltip",
                on -> actions.change(settings -> settings.withSidebarVisible(on)));

        final var megahertz = new Label(text("clock.unit"));
        megahertz.getStyleClass().add("tool-unit");
        final var spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        this.node = new ToolBar(
                group(this.pause, step),
                group(button(Icons.LOAD, "program.load", actions::loadProgram),
                        button(Icons.SAVE, "program.save", actions::saveProgram),
                        button(Icons.SCREENSHOT, "screenshot.tooltip", actions::saveScreenshot)),
                group(tape),
                group(clockSegments()), megahertz,
                spacer,
                group(this.picture, this.fullScreen),
                group(this.keyboard, this.sidebar, button(Icons.SETTINGS, "settings", actions::showSettings)),
                group(button(Icons.ABOUT, "about.title", actions::showAbout)));
    }

    /// Returns the node to show.
    ///
    /// @return the toolbar
    ToolBar node() {
        return this.node;
    }

    /// Shows the settings that have a button.
    ///
    /// @param settings the current settings
    void show(final Settings settings) {
        this.keyboard.setSelected(settings.view().keyboard());
        this.sidebar.setSelected(settings.view().sidebar());
        this.picture.setSelected(settings.view().pictureOnly());
        this.clockRate.getToggles()
                .forEach(toggle -> toggle.setSelected(toggle.getUserData() == settings.clockRate()));
    }

    /// Returns whether the emulation is paused.
    ///
    /// @return `true` while paused
    boolean paused() {
        return this.pause.isSelected();
    }

    /// Shows whether the emulation is paused.
    ///
    /// @param paused `true` while paused
    void showPaused(final boolean paused) {
        this.pause.setSelected(paused);
    }

    /// Returns whether the button shows that the window fills the screen.
    ///
    /// @return `true` for the full screen
    boolean fullScreen() {
        return this.fullScreen.isSelected();
    }

    /// Shows whether the window fills the screen.
    ///
    /// @param on `true` for the full screen
    void showFullScreen(final boolean on) {
        this.fullScreen.setSelected(on);
    }

    /// Returns whether the on-screen keyboard is to be shown.
    ///
    /// @return the state of its button
    ReadOnlyBooleanProperty keyboardVisible() {
        return this.keyboard.selectedProperty();
    }

    /// Returns whether the sidebar is to be shown.
    ///
    /// @return the state of its button
    ReadOnlyBooleanProperty sidebarVisible() {
        return this.sidebar.selectedProperty();
    }

    private Button button(final Icons symbol, final String key, final Runnable action) {
        final var button = icon(new Button(), symbol, key);
        button.setOnAction(_ -> action.run());
        return button;
    }

    private ToggleButton toggle(final Icons symbol, final String key, final Consumer<Boolean> action) {
        final var toggle = icon(new ToggleButton(), symbol, key);
        toggle.setOnAction(_ -> action.accept(toggle.isSelected()));
        return toggle;
    }

    // A button with a symbol only; its text is the tooltip, also for screen readers. The toolbar does
    // not take the focus, so that all keys go to the Z1013.
    private <B extends ButtonBase> B icon(final B button, final Icons symbol, final String key) {
        button.setGraphic(symbol.create());
        button.setTooltip(new Tooltip(text(key)));
        button.setAccessibleText(text(key));
        button.setFocusTraversable(false);
        return button;
    }

    private ToggleButton[] clockSegments() {
        return Arrays.stream(ClockRate.values()).map(this::clockSegment).toArray(ToggleButton[]::new);
    }

    // A clock rate to choose; one of them is always selected
    private ToggleButton clockSegment(final ClockRate rate) {
        final var unlimited = rate == ClockRate.UNLIMITED;
        final var segment = new ToggleButton(
                unlimited ? text("clock.UNLIMITED") : String.valueOf(rate.hertz() / MEGAHERTZ));
        segment.setUserData(rate);
        segment.setToggleGroup(this.clockRate);
        segment.setFocusTraversable(false);
        segment.setTooltip(new Tooltip(text(unlimited ? "settings.unlimited" : "clock." + rate.name())));
        segment.setOnAction(_ -> {
            if (segment.isSelected()) {
                this.actions.change(settings -> settings.withClockRate(rate));
            } else {
                segment.setSelected(true);
            }
        });
        return segment;
    }

    // Controls that belong together, joined into one bar with rounded ends
    private static HBox group(final Control... controls) {
        for (var index = 0; index < controls.length; index++) {
            controls[index].getStyleClass().add(positionStyle(index, controls.length));
        }
        final var group = new HBox(controls);
        group.getStyleClass().add("tool-group");
        return group;
    }

    private static String positionStyle(final int index, final int count) {
        if (count == 1) {
            return "tool-only";
        }
        if (index == 0) {
            return "tool-first";
        }
        return index == count - 1 ? "tool-last" : "tool-middle";
    }

    private String text(final String key) {
        return this.messages.getString(key);
    }
}
