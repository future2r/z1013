package name.ulbricht.z1013;

import java.util.ResourceBundle;
import java.util.function.Function;

import javafx.event.ActionEvent;
import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Slider;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/// The settings dialog with the groups monitor (fixed), memory, clock, keyboard input, image and sound. Its
/// result is the settings chosen, or nothing when it is cancelled; Defaults puts the defaults into
/// the controls without closing it.
final class SettingsDialog extends Dialog<Settings> {

    private static final double GAP = 10;
    private static final double GROUP_GAP = 18;
    private static final double VOLUME_WIDTH = 200;

    private final ResourceBundle messages;
    private final ToggleGroup ramSize = new ToggleGroup();
    private final ToggleGroup clockRate = new ToggleGroup();
    private final ToggleGroup keyboardMode = new ToggleGroup();
    private final ToggleGroup typingSpeed = new ToggleGroup();
    private final ToggleGroup phosphor = new ToggleGroup();
    private final ToggleGroup scaling = new ToggleGroup();
    private final CheckBox keyboardVisible;
    private final CheckBox glow;
    private final CheckBox scanLines;
    private final CheckBox sound;
    private final Slider volume = new Slider(0, Settings.MAX_VOLUME, Settings.DEFAULTS.volume());

    /// Creates the dialog.
    ///
    /// @param current the settings to show; the sidebar setting passes through unchanged
    /// @param messages the texts of the user interface
    SettingsDialog(final Settings current, final ResourceBundle messages) {
        this.messages = messages;
        this.keyboardVisible = new CheckBox(text("settings.keyboard.visible"));
        this.glow = new CheckBox(text("settings.glow"));
        this.scanLines = new CheckBox(text("settings.scanLines"));
        this.sound = new CheckBox(text("settings.sound.on"));
        this.volume.setPrefWidth(VOLUME_WIDTH);
        this.volume.disableProperty().bind(this.sound.selectedProperty().not());

        final var grid = new GridPane(GROUP_GAP, GAP);
        grid.getStyleClass().add("settings");
        row(grid, "settings.monitor", new Label(text("settings.monitor.text")));
        row(grid, "settings.memory", choices(this.ramSize, RamSize.values(), size -> size.kilobytes() + " KB"));
        row(grid, "settings.clock", choices(this.clockRate, ClockRate.values(),
                rate -> text(rate == ClockRate.UNLIMITED ? "settings.unlimited" : "clock." + rate.name())));
        final var typing = new HBox(GROUP_GAP, new Label(text("settings.typing")), choices(this.typingSpeed,
                TypingSpeed.values(), speed -> text("settings.typing." + speed.name())));
        // The keyboard modes are long texts and go one under the other
        final var modes = new VBox(GAP, buttons(this.keyboardMode, KeyboardMode.values(),
                mode -> text("settings.keyboard." + mode.name())));
        final var keyboard = new VBox(GAP, modes, typing, this.keyboardVisible);
        row(grid, "settings.keyboard", keyboard);
        row(grid, "settings.image", new VBox(GAP,
                choices(this.phosphor, Phosphor.values(), colour -> text("settings.phosphor." + colour.name())),
                choices(this.scaling, Scaling.values(), kind -> text("settings.scaling." + kind.name())),
                new HBox(GROUP_GAP, this.glow, this.scanLines)));
        row(grid, "settings.sound", new HBox(GROUP_GAP, this.sound, new Label(text("settings.volume")), this.volume));
        final var footer = new Label(text("settings.footer"));
        footer.getStyleClass().add("settings-footer");
        grid.add(footer, 0, grid.getRowCount(), 2, 1);

        setTitle(text("settings.title"));
        final var pane = getDialogPane();
        pane.setContent(grid);
        final var defaults = new ButtonType(text("settings.defaults"), ButtonBar.ButtonData.LEFT);
        final var apply = new ButtonType(text("settings.apply"), ButtonBar.ButtonData.OK_DONE);
        pane.getButtonTypes().addAll(defaults, ButtonType.CANCEL, apply);
        pane.lookupButton(defaults).addEventFilter(ActionEvent.ACTION, event -> {
            show(Settings.DEFAULTS);
            event.consume();
        });
        setResultConverter(button -> button == apply ? chosen(current) : null);
        show(current);
    }

    private void show(final Settings settings) {
        select(this.ramSize, settings.ramSize());
        select(this.clockRate, settings.clockRate());
        select(this.keyboardMode, settings.keyboardMode());
        select(this.typingSpeed, settings.typingSpeed());
        select(this.phosphor, settings.phosphor());
        select(this.scaling, settings.scaling());
        this.keyboardVisible.setSelected(settings.keyboardVisible());
        this.glow.setSelected(settings.glow());
        this.scanLines.setSelected(settings.scanLines());
        this.sound.setSelected(settings.sound());
        this.volume.setValue(settings.volume());
    }

    private Settings chosen(final Settings current) {
        return new Settings(selected(this.ramSize, RamSize.class), selected(this.clockRate, ClockRate.class),
                selected(this.keyboardMode, KeyboardMode.class), selected(this.typingSpeed, TypingSpeed.class),
                this.keyboardVisible.isSelected(),
                current.sidebarVisible(), current.pictureOnly(), selected(this.phosphor, Phosphor.class),
                selected(this.scaling, Scaling.class), this.glow.isSelected(), this.scanLines.isSelected(),
                this.sound.isSelected(),
                (int) Math.round(this.volume.getValue()));
    }

    private void row(final GridPane grid, final String title, final Node content) {
        final var label = new Label(text(title));
        label.getStyleClass().add("settings-group");
        GridPane.setValignment(label, VPos.TOP);
        grid.addRow(grid.getRowCount(), label, content);
    }

    // Choices side by side
    private static <E extends Enum<E>> Node choices(final ToggleGroup group, final E[] values,
            final Function<E, String> label) {
        return new HBox(GROUP_GAP, buttons(group, values, label));
    }

    private static <E extends Enum<E>> RadioButton[] buttons(final ToggleGroup group, final E[] values,
            final Function<E, String> label) {
        final var buttons = new RadioButton[values.length];
        for (var index = 0; index < values.length; index++) {
            buttons[index] = new RadioButton(label.apply(values[index]));
            buttons[index].setUserData(values[index]);
            buttons[index].setToggleGroup(group);
        }
        return buttons;
    }

    private static void select(final ToggleGroup group, final Object value) {
        group.getToggles().stream().filter(toggle -> toggle.getUserData() == value).findFirst()
                .ifPresent(toggle -> toggle.setSelected(true));
    }

    private static <E extends Enum<E>> E selected(final ToggleGroup group, final Class<E> type) {
        return type.cast(group.getSelectedToggle().getUserData());
    }

    private String text(final String key) {
        return this.messages.getString(key);
    }
}
