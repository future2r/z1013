package name.ulbricht.z1013;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.prefs.Preferences;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.application.ColorScheme;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Control;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.Tooltip;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.ToolBar;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.stage.FileChooser;
import javafx.stage.Screen;
import javafx.stage.Stage;

/// The main window of the emulator.
public final class Z1013App extends Application {

    private static final double PREFERRED_WIDTH = 1480;
    private static final double PREFERRED_HEIGHT = 1100;
    // Largest part of the screen the window takes at start
    private static final double SCREEN_SHARE = 0.9;
    // Longest time caught up after a pause of the window (e.g. while it is dragged)
    private static final long MAX_CATCH_UP_NANOS = 100_000_000;
    private static final double NANOS_PER_SECOND = 1e9;
    private static final long STATE_INTERVAL_NANOS = 100_000_000;
    // Unlimited clock: the computer runs in slices for this long per frame, leaving time to draw
    private static final long UNLIMITED_NANOS_PER_FRAME = 12_000_000;
    private static final int UNLIMITED_SLICE = 20_000;
    private static final long MEGAHERTZ = 1_000_000;
    private static final int SCREENSHOT_FACTOR = 2;
    private static final double PERCENT = 100;
    private static final String STYLESHEET = Objects.requireNonNull(Z1013App.class.getResource("z1013.css"))
            .toExternalForm();

    private final Preferences preferences = Preferences.userRoot().node("name/ulbricht/z1013/settings");
    private final Preferences files = Preferences.userRoot().node("name/ulbricht/z1013/files");
    private Settings settings = Settings.load(this.preferences);
    private final Z1013 computer = new Z1013(this.settings.ramSize());
    private final Display display = new Display(Rom.charset());
    private final byte[] videoRam = new byte[Z1013.VIDEO_RAM_SIZE];
    private final int[] pixels = new int[Display.SIZE * Display.SIZE];
    private final ResourceBundle messages = ResourceBundle.getBundle("name.ulbricht.z1013.messages");
    private final WorkSurface surface = new WorkSurface(this::reset, this.computer.keyboard(), this.messages);
    private final MenuButton tapeMenu = new MenuButton();
    private final StatePanel statePanel = new StatePanel(this.computer, this.messages);
    private final MemoryPanel memoryPanel = new MemoryPanel(this.computer, this.messages);
    private final StatusBar statusBar = new StatusBar(this.computer, this.surface.screen(), this.messages);
    private final ToggleButton keyboardToggle = new ToggleButton();
    private final ToggleButton sidebarToggle = new ToggleButton();
    private final ToggleButton pictureToggle = new ToggleButton();
    private final ToggleButton fullScreenToggle = new ToggleButton();
    private final ToggleGroup clockGroup = new ToggleGroup();
    private final ToggleButton pauseToggle = new ToggleButton();
    private final Button stepButton = new Button();
    private long measureStart = -1;
    private long measuredCycles;
    private int measuredFrames;
    private double clockHz;
    private double framesPerSecond;
    private long lastStateUpdate;
    private Stage stage;
    private SoundOutput sound;
    private Path tapeInput;
    private Path tapeOutput;
    // The file dialogs open in the examples until a file is used, then where the last one was
    private final Folders folders = new Folders(this.files, Examples.directory());
    private final KeyRepeat keyRepeat = new KeyRepeat();
    private long lastNanos = -1;
    private double cycleBudget;

    /// Created by the JavaFX launcher.
    public Z1013App() {
    }

    @Override
    public void start(final Stage stage) {
        this.stage = stage;
        this.sound = SoundOutput.open();
        final var root = root();
        // Light or dark, following the system
        final var scheme = Platform.getPreferences().colorSchemeProperty();
        scheme.addListener((_, _, _) -> applyTheme(root));
        applyTheme(root);

        final var bounds = Screen.getPrimary().getVisualBounds();
        final var scale = Math.min(1, Math.min(bounds.getWidth() * SCREEN_SHARE / PREFERRED_WIDTH,
                bounds.getHeight() * SCREEN_SHARE / PREFERRED_HEIGHT));
        stage.setTitle(text("app.title"));
        AppIcons.apply(stage);
        final var scene = scene(root, PREFERRED_WIDTH * scale, PREFERRED_HEIGHT * scale);
        // Keys held in positional mode would stay down while another window has the focus
        stage.focusedProperty().addListener((_, _, focused) -> {
            if (!focused) {
                this.keyRepeat.released();
                this.computer.keyboard().release();
            }
        });
        // Esc belongs to the sidebar (search and hex bytes): only F11 leaves the full screen
        stage.setFullScreenExitKeyCombination(KeyCombination.NO_MATCH);
        stage.setFullScreenExitHint(text("fullscreen.hint"));
        stage.fullScreenProperty().addListener((_, _, full) -> this.fullScreenToggle.setSelected(full));
        stage.setOnCloseRequest(event -> {
            if (!finishRecording()) {
                event.consume();
            }
        });
        stage.setScene(scene);
        stage.show();

        new AnimationTimer() {
            @Override
            public void handle(final long now) {
                frame(now);
            }
        }.start();
    }

    /// Builds the content of the window with the settings applied: the toolbar, the work surface, the
    /// sidebar and the status bar. The theme is left to the caller.
    ///
    /// @return the root of the scene
    BorderPane root() {
        final var commands = new CommandsPanel(this.messages, text -> this.computer.keyboard().type(text),
                this.surface::requestFocus);
        final var tabs = new TabPane(new Tab(text("sidebar.state"), this.statePanel.node()),
                new Tab(text("sidebar.commands"), commands.node()), new Tab(text("sidebar.memory"),
                this.memoryPanel.node()));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getStyleClass().add("sidebar");
        tabs.visibleProperty().bind(this.sidebarToggle.selectedProperty());
        tabs.managedProperty().bind(this.sidebarToggle.selectedProperty());
        final var root = new BorderPane(this.surface);
        root.setTop(toolBar());
        root.setRight(tabs);
        root.setBottom(this.statusBar.node());
        apply(this.settings);
        return root;
    }

    /// Puts the content into a scene whose keys go to the Z1013.
    ///
    /// @param root the content from [#root]
    /// @param width the width of the scene
    /// @param height the height of the scene
    /// @return the scene
    Scene scene(final BorderPane root, final double width, final double height) {
        final var scene = new Scene(root, width, height);
        scene.getStylesheets().add(STYLESHEET);
        scene.addEventFilter(KeyEvent.KEY_PRESSED, this::keyPressed);
        scene.addEventFilter(KeyEvent.KEY_TYPED, this::keyTyped);
        scene.addEventFilter(KeyEvent.KEY_RELEASED, this::keyReleased);
        return scene;
    }

    /// Returns the computer.
    ///
    /// @return the Z1013 the window runs
    Z1013 computer() {
        return this.computer;
    }

    /// Shows the screen and, with the given measurements, the state, as each frame does.
    ///
    /// @param measuredHz the clock rate measured over the last second
    /// @param measuredFrames the frames shown over the last second
    void refresh(final double measuredHz, final double measuredFrames) {
        this.clockHz = measuredHz;
        this.framesPerSecond = measuredFrames;
        showScreen();
        showState();
    }

    /// Builds the toolbar: run control, programs and screenshot, tape, clock rate, the view and About.
    ///
    /// @return the toolbar
    ToolBar toolBar() {
        icon(this.pauseToggle, Icons.PAUSE, "pause.tooltip");
        this.pauseToggle.selectedProperty().addListener((_, _, paused) ->
                this.pauseToggle.setGraphic((paused ? Icons.PLAY : Icons.PAUSE).create()));
        this.pauseToggle.setOnAction(_ -> pause(this.pauseToggle.isSelected()));
        icon(this.stepButton, Icons.STEP, "step.tooltip");
        this.stepButton.disableProperty().bind(this.pauseToggle.selectedProperty().not());
        this.stepButton.setOnAction(_ -> step());
        final var load = icon(new Button(), Icons.LOAD, "program.load");
        load.setOnAction(_ -> loadProgram());
        final var save = icon(new Button(), Icons.SAVE, "program.save");
        save.setOnAction(_ -> saveProgram());
        final var screenshot = icon(new Button(), Icons.SCREENSHOT, "screenshot.tooltip");
        screenshot.setOnAction(_ -> saveScreenshot());
        final var input = new MenuItem(text("tape.input"));
        input.setOnAction(_ -> chooseTapeInput());
        final var output = new MenuItem(text("tape.output"));
        output.setOnAction(_ -> chooseTapeOutput());
        final var rewind = new MenuItem(text("tape.rewind"));
        rewind.setOnAction(_ -> insertTapeInput(this.tapeInput));
        final var eject = new MenuItem(text("tape.eject"));
        eject.setOnAction(_ -> {
            if (finishRecording()) {
                insertTapeInput(null);
                insertTapeOutput(null);
            }
        });
        this.tapeMenu.getItems().setAll(input, output, new SeparatorMenuItem(), rewind, eject);
        // An underscore in a file name marks no key
        this.tapeMenu.setMnemonicParsing(false);
        this.tapeMenu.setGraphic(Icons.TAPE.create());
        this.tapeMenu.setTooltip(new Tooltip(text("tape")));
        this.tapeMenu.setFocusTraversable(false);
        updateTapeState();
        icon(this.keyboardToggle, Icons.KEYBOARD, "keyboard.tooltip");
        this.surface.keyboard().visibleProperty().bind(this.keyboardToggle.selectedProperty());
        this.keyboardToggle.setOnAction(_ ->
                change(this.settings.withKeyboardVisible(this.keyboardToggle.isSelected())));
        icon(this.sidebarToggle, Icons.SIDEBAR, "sidebar.tooltip");
        this.sidebarToggle.setOnAction(_ ->
                change(this.settings.withSidebarVisible(this.sidebarToggle.isSelected())));
        icon(this.pictureToggle, Icons.PICTURE, "picture.tooltip");
        this.pictureToggle.setOnAction(_ -> change(this.settings.withPictureOnly(this.pictureToggle.isSelected())));
        // Without the work surface there is no keyboard to show
        this.keyboardToggle.disableProperty().bind(this.pictureToggle.selectedProperty());
        icon(this.fullScreenToggle, Icons.FULL_SCREEN, "fullscreen.tooltip");
        this.fullScreenToggle.setOnAction(_ -> fullScreen(this.fullScreenToggle.isSelected()));
        final var settingsButton = icon(new Button(), Icons.SETTINGS, "settings");
        settingsButton.setOnAction(_ -> {
            final var dialog = new SettingsDialog(this.settings, this.messages);
            themed(dialog);
            dialog.showAndWait().ifPresent(this::change);
        });
        final var aboutButton = icon(new Button(), Icons.ABOUT, "about.title");
        aboutButton.setOnAction(_ -> {
            final var dialog = new AboutDialog(About.current(this.messages), this.messages);
            themed(dialog);
            dialog.showAndWait();
        });
        final var megahertz = new Label(text("clock.unit"));
        megahertz.getStyleClass().add("tool-unit");
        final var spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return new ToolBar(group(this.pauseToggle, this.stepButton), group(load, save, screenshot),
                group(this.tapeMenu), group(clockSegments()), megahertz, spacer,
                group(this.pictureToggle, this.fullScreenToggle),
                group(this.keyboardToggle, this.sidebarToggle, settingsButton), group(aboutButton));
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

    // Controls that belong together, joined into one bar with rounded ends
    private static HBox group(final Control... controls) {
        for (var index = 0; index < controls.length; index++) {
            final var position = controls.length == 1 ? "only" : index == 0 ? "first"
                    : index == controls.length - 1 ? "last" : "middle";
            controls[index].getStyleClass().add("tool-" + position);
        }
        final var group = new HBox(controls);
        group.getStyleClass().add("tool-group");
        return group;
    }

    // The clock rate as segments; one segment is always selected
    private ToggleButton[] clockSegments() {
        final var rates = ClockRate.values();
        final var segments = new ToggleButton[rates.length];
        for (var index = 0; index < rates.length; index++) {
            final var rate = rates[index];
            final var segment = new ToggleButton(rate == ClockRate.UNLIMITED ? text("clock.UNLIMITED")
                    : String.valueOf(rate.hertz() / MEGAHERTZ));
            segment.setUserData(rate);
            segment.setToggleGroup(this.clockGroup);
            segment.setFocusTraversable(false);
            segment.setTooltip(new Tooltip(text(rate == ClockRate.UNLIMITED ? "settings.unlimited"
                    : "clock." + rate.name())));
            segment.setOnAction(_ -> {
                if (segment.isSelected()) {
                    change(this.settings.withClockRate(rate));
                } else {
                    segment.setSelected(true);
                }
            });
            segments[index] = segment;
        }
        return segments;
    }

    // Saves the Z1013 screen as it is now, each pixel doubled
    private void saveScreenshot() {
        final var picture = this.pixels.clone();
        final var chooser = fileChooser(text("screenshot.title"));
        chooser.getExtensionFilters().setAll(new FileChooser.ExtensionFilter(text("screenshot.files"), "*.png"));
        chooser.setInitialFileName("z1013.png");
        final var file = chooser.showSaveDialog(this.stage);
        if (file != null) {
            writeFile(file.toPath(), Png.encode(picture, Display.SIZE, Display.SIZE, SCREENSHOT_FACTOR), false);
        }
    }

    // Stops or continues the emulation; when it continues, the time paused is not caught up
    private void pause(final boolean paused) {
        this.pauseToggle.setSelected(paused);
        this.lastNanos = -1;
        this.cycleBudget = 0;
        showState();
    }

    // One instruction while paused (with the interrupt it may take), shown at once
    private void step() {
        if (this.pauseToggle.isSelected()) {
            this.computer.run(1);
            showScreen();
            showState();
        }
    }

    // The window fills the screen or goes back; the toggle follows the stage
    private void fullScreen(final boolean on) {
        if (this.stage != null) {
            this.stage.setFullScreen(on);
        }
        this.fullScreenToggle.setSelected(this.stage != null && this.stage.isFullScreen());
    }

    // Takes new settings: shows them and stores them
    private void change(final Settings changed) {
        apply(changed);
        changed.save(this.preferences);
    }

    private void apply(final Settings changed) {
        if (changed.keyboardMode() != this.settings.keyboardMode()) {
            this.computer.keyboard().release();
        }
        this.settings = changed;
        this.computer.setRamSize(changed.ramSize());
        // Unlimited, the tape still runs at the original's speed in clock cycles
        final var hertz = changed.clockRate().hertz();
        this.computer.cassette().setClock(hertz == 0 ? ClockRate.ORIGINAL_HZ : hertz,
                this.computer.cpu().cycles());
        this.surface.screen().setScaling(changed.scaling());
        this.surface.screen().setGlow(changed.glow());
        this.surface.screen().setScanLines(changed.scanLines());
        this.statusBar.showKeyboardMode(changed.keyboardMode());
        this.keyboardToggle.setSelected(changed.keyboardVisible());
        this.sidebarToggle.setSelected(changed.sidebarVisible());
        this.pictureToggle.setSelected(changed.pictureOnly());
        this.surface.setPictureOnly(changed.pictureOnly());
        this.clockGroup.getToggles()
                .forEach(toggle -> toggle.setSelected(toggle.getUserData() == changed.clockRate()));
        this.cycleBudget = 0;
    }

    private void applyTheme(final Node node) {
        final var dark = Platform.getPreferences().getColorScheme() == ColorScheme.DARK;
        node.getStyleClass().remove("dark");
        if (dark) {
            node.getStyleClass().add("dark");
        }
    }

    // Dialogs have scenes of their own: they get the style sheet and the theme too
    private void themed(final Dialog<?> dialog) {
        dialog.initOwner(this.stage);
        dialog.setHeaderText(null);
        final var pane = dialog.getDialogPane();
        pane.getStylesheets().add(STYLESHEET);
        applyTheme(pane);
    }

    private void loadProgram() {
        final var chooser = fileChooser(text("program.load"));
        final var file = chooser.showOpenDialog(this.stage);
        if (file == null) {
            return;
        }
        final var bytes = readFile(file.toPath());
        if (bytes == null) {
            return;
        }
        final Program program;
        if (Program.hasHeader(bytes)) {
            try {
                program = Program.read(bytes);
            } catch (final IllegalArgumentException e) {
                showError(String.format(text("error.read"), file, e.getMessage()));
                return;
            }
        } else if (bytes.length == 0 || bytes.length > Program.MAX_SIZE) {
            showError(text("program.size"));
            return;
        } else {
            final var dialog = new TextInputDialog("0100");
            themed(dialog);
            dialog.setTitle(text("program.address.title"));
            dialog.setContentText(text("program.address.text"));
            final var address = dialog.showAndWait().stream().mapToInt(Z1013App::parseAddress).findFirst();
            if (address.isEmpty()) {
                return;
            }
            if (address.getAsInt() < 0) {
                showError(text("program.invalid"));
                return;
            }
            program = Program.raw(bytes, address.getAsInt(), file.getName());
        }
        program.load(this.computer);
        final var start = new ButtonType(text("program.start"), ButtonBar.ButtonData.OK_DONE);
        final var close = new ButtonType(text("program.close"), ButtonBar.ButtonData.CANCEL_CLOSE);
        // Only machine code can be started at its run address; BASIC programs and data cannot
        final var buttons = program.machineCode() ? new ButtonType[] {start, close} : new ButtonType[] {close};
        final var loaded = String.format(text("program.loaded.text"), program.name(), program.type(),
                program.start(), program.end(), program.run());
        final var alert = program.fits(this.computer)
                ? new Alert(Alert.AlertType.INFORMATION, loaded, buttons)
                : new Alert(Alert.AlertType.WARNING, loaded + "\n\n" + text("program.outside"), buttons);
        themed(alert);
        alert.setTitle(text("program.loaded.title"));
        // Started with the monitor command J, as one would on the Z1013
        if (alert.showAndWait().orElse(close) == start) {
            this.computer.keyboard().type(String.format("J %04X\r", program.run()));
        }
    }

    private void saveProgram() {
        final var start = new TextField("0100");
        final var end = new TextField();
        final var run = new TextField("0100");
        final var name = new TextField();
        final var type = new TextField("C");
        type.setPrefColumnCount(2);
        final var grid = new GridPane(8, 8);
        grid.addColumn(0, new Label(text("program.start.address")), new Label(text("program.end.address")),
                new Label(text("program.run.address")), new Label(text("program.name")),
                new Label(text("program.type")));
        grid.addColumn(1, start, end, run, name, type);
        final var dialog = new Dialog<ButtonType>();
        themed(dialog);
        dialog.setTitle(text("program.save.title"));
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        if (dialog.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }
        final var addresses = new int[] {parseAddress(start.getText()), parseAddress(end.getText()),
            parseAddress(run.getText())};
        if (Arrays.stream(addresses).anyMatch(address -> address < 0)) {
            showError(text("program.invalid"));
            return;
        }
        if (addresses[1] < addresses[0]) {
            showError(text("program.order"));
            return;
        }
        final var typeText = type.getText().strip();
        final var program = Program.save(this.computer, addresses[0], addresses[1], addresses[2],
                typeText.isEmpty() ? ' ' : typeText.charAt(0), name.getText().strip());
        final var chooser = fileChooser(text("program.save"));
        chooser.setInitialFileName(program.name().isEmpty() ? "program.z80" : program.name() + ".z80");
        final var file = chooser.showSaveDialog(this.stage);
        if (file != null) {
            writeFile(file.toPath(), program.toBytes(), false);
        }
    }

    private void chooseTapeInput() {
        final var file = tapeChooser(text("tape.input")).showOpenDialog(this.stage);
        if (file != null) {
            insertTapeInput(file.toPath());
        }
    }

    private void chooseTapeOutput() {
        final var file = tapeChooser(text("tape.output")).showSaveDialog(this.stage);
        // The recording of the last tape first: it may go into the same file
        if (file == null || !finishRecording()) {
            return;
        }
        // A new tape: the file starts empty, each S appends to it
        final var path = file.toPath();
        final var empty = wave(path) ? Wave.write(new byte[0], Cassette.RECORD_RATE) : new byte[0];
        if (writeFile(path, empty, false)) {
            insertTapeOutput(path);
        }
    }

    /// Inserts a tape for `L`. A WAV file plays its signal into the tape input from the beginning, for the
    /// monitor's own routines and programs with tape routines of their own; other files are copied by the `L`
    /// trap. When the file cannot be read, the tape inserted before stays.
    ///
    /// @param file the file, or `null` to take the tape out
    void insertTapeInput(final Path file) {
        final var bytes = file == null ? null : readFile(file);
        if (file != null && bytes == null) {
            return;
        }
        final Wave wave;
        try {
            wave = bytes != null && wave(file) ? Wave.read(bytes) : null;
        } catch (final IllegalArgumentException e) {
            showError(String.format(text("error.read"), file, e.getMessage()));
            return;
        }
        this.computer.cassette().stopPlaying();
        this.computer.tape().setInput(null);
        this.tapeInput = file;
        if (wave != null) {
            this.computer.cassette().play(wave, this.computer.cpu().cycles());
        } else if (bytes != null) {
            this.computer.tape().setInput(bytes);
        }
        updateTapeState();
    }

    /// Inserts a tape for `S`. A WAV file records the tape output; other files take the blocks of the `S` trap.
    /// A recording made before has to be finished first ([#finishRecording]).
    ///
    /// @param file the file, or `null` to take the tape out
    void insertTapeOutput(final Path file) {
        this.computer.cassette().stopRecording();
        this.tapeOutput = file;
        final var recording = file != null && wave(file);
        if (recording) {
            this.computer.cassette().record(this.computer.cpu().cycles());
        }
        this.computer.tape().setOutput(file == null || recording ? null : bytes -> {
            if (!writeFile(file, bytes, true)) {
                insertTapeOutput(null);
            }
        });
        updateTapeState();
    }

    // Writes the recording made so far into its WAV file, whole. After an error it is kept and goes into
    // the file with the next change, or when the tape is taken out
    private void saveRecording() throws IOException {
        final var cassette = this.computer.cassette();
        if (cassette.unsaved()) {
            Files.write(this.tapeOutput, cassette.wav(this.computer.cpu().cycles()));
            cassette.saved();
        }
    }

    /// Saves the recording before its tape is taken out or the window closes. When the file cannot be
    /// written, the user chooses whether to discard the recording.
    ///
    /// @return `false` if the recording is neither saved nor discarded, so that its tape has to stay
    boolean finishRecording() {
        try {
            saveRecording();
            return true;
        } catch (final IOException e) {
            final var discard = new ButtonType(text("tape.discard"), ButtonBar.ButtonData.NO);
            final var keep = new ButtonType(text("tape.keep"), ButtonBar.ButtonData.CANCEL_CLOSE);
            final var alert = new Alert(Alert.AlertType.WARNING,
                    String.format(text("tape.unsaved"), this.tapeOutput, e.getMessage()), discard, keep);
            themed(alert);
            alert.setTitle(text("error.title"));
            if (alert.showAndWait().orElse(keep) == keep) {
                return false;
            }
            this.computer.cassette().saved();
            return true;
        }
    }

    private static boolean wave(final Path file) {
        return file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".wav");
    }

    private void updateTapeState() {
        final var none = text("tape.none");
        final var progress = this.computer.cassette().progress(this.computer.cpu().cycles());
        final var input = this.tapeInput == null ? none : progress < 0 ? this.tapeInput.getFileName().toString()
                : String.format(text("tape.playing"), this.tapeInput.getFileName(), progress * PERCENT);
        this.tapeMenu.setText(String.format(text("tape.state"), input,
                this.tapeOutput == null ? none : this.tapeOutput.getFileName()));
    }

    // Tape files: Z1013 programs, memory images and WAV recordings of the tape signal
    private FileChooser tapeChooser(final String title) {
        final var chooser = fileChooser(title);
        chooser.getExtensionFilters().add(chooser.getExtensionFilters().size() - 1,
                new FileChooser.ExtensionFilter(text("tape.waves"), "*.wav"));
        return chooser;
    }

    private FileChooser fileChooser(final String title) {
        final var chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().addAll(new FileChooser.ExtensionFilter(text("program.files"), "*.z80"),
                new FileChooser.ExtensionFilter(text("program.rawFiles"), "*.bin"),
                new FileChooser.ExtensionFilter(text("program.allFiles"), "*.*"));
        this.folders.initial().ifPresent(folder -> chooser.setInitialDirectory(folder.toFile()));
        return chooser;
    }

    private byte[] readFile(final Path file) {
        try {
            final var bytes = Files.readAllBytes(file);
            this.folders.used(file);
            return bytes;
        } catch (final IOException e) {
            showError(String.format(text("error.read"), file, e.getMessage()));
            return null;
        }
    }

    private boolean writeFile(final Path file, final byte[] bytes, final boolean append) {
        try {
            if (append) {
                Files.write(file, bytes, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } else {
                Files.write(file, bytes);
            }
            this.folders.used(file);
            return true;
        } catch (final IOException e) {
            showError(String.format(text("error.write"), file, e.getMessage()));
            return false;
        }
    }

    private void showError(final String message) {
        final var alert = new Alert(Alert.AlertType.ERROR, message);
        themed(alert);
        alert.setTitle(text("error.title"));
        // Without waiting: the emulation goes on
        alert.show();
    }

    // A hex address from 0000 to FFFF, or -1
    private static int parseAddress(final String text) {
        try {
            final var address = Integer.parseInt(text.strip(), 16);
            return address <= 0xFFFF ? address : -1;
        } catch (final NumberFormatException e) {
            return -1;
        }
    }

    private String text(final String key) {
        return this.messages.getString(key);
    }

    // Keys without a printable character: Ctrl+R (reset), F5 (pause), F9 (picture only), F10 (step),
    // F11 (full screen), F12 (screenshot),
    // Enter, the arrows and Ctrl+letter; with key positions kept, every key that has a place on the
    // Z1013 keyboard
    private void keyPressed(final KeyEvent event) {
        final var keyboard = this.computer.keyboard();
        final var code = event.getCode();
        final var first = this.keyRepeat.first(code);
        if (KeyInput.control(event) && code == KeyCode.R) {
            reset();
        } else if (code == KeyCode.F5) {
            if (first) {
                pause(!this.pauseToggle.isSelected());
            }
        } else if (code == KeyCode.F9) {
            if (first) {
                change(this.settings.withPictureOnly(!this.settings.pictureOnly()));
            }
        } else if (code == KeyCode.F11) {
            if (first) {
                fullScreen(!this.fullScreenToggle.isSelected());
            }
        } else if (code == KeyCode.F10) {
            step();
        } else if (code == KeyCode.F12) {
            saveScreenshot();
        } else if (editing()) {
            return;
        } else if (positions()) {
            final var key = KeyboardView.keyAt(code);
            if (key < 0) {
                return;
            }
            keyboard.set(key, true);
        } else {
            final var text = KeyInput.pressed(event);
            if (text == null) {
                return;
            }
            keyboard.type(text);
        }
        event.consume();
    }

    // Printable characters
    private void keyTyped(final KeyEvent event) {
        final var text = editing() || positions() ? null : KeyInput.typed(event);
        if (text != null) {
            this.computer.keyboard().type(text);
            event.consume();
        }
    }

    // With key positions kept, releasing a PC key releases its Z1013 key
    private void keyReleased(final KeyEvent event) {
        this.keyRepeat.released();
        final var key = KeyboardView.keyAt(event.getCode());
        if (positions() && key >= 0) {
            this.computer.keyboard().set(key, false);
            event.consume();
        }
    }

    private boolean positions() {
        return this.settings.keyboardMode() == KeyboardMode.POSITIONS;
    }

    // While a text field (the command search, the address) or the hex bytes have the focus, the keys belong to them
    private boolean editing() {
        final var owner = this.surface.getScene().getFocusOwner();
        return owner instanceof TextInputControl || this.memoryPanel.owns(owner);
    }

    // Runs the computer for the time since the last frame and shows the screen
    private void frame(final long now) {
        final var hertz = this.settings.clockRate().hertz();
        if (this.pauseToggle.isSelected()) {
            this.cycleBudget = 0;
        } else if (hertz == 0) {
            final var start = System.nanoTime();
            do {
                this.measuredCycles += this.computer.run(UNLIMITED_SLICE);
            } while (System.nanoTime() - start < UNLIMITED_NANOS_PER_FRAME);
        } else if (this.lastNanos >= 0) {
            final var elapsed = Math.min(now - this.lastNanos, MAX_CATCH_UP_NANOS);
            this.cycleBudget += elapsed * hertz / NANOS_PER_SECOND;
            final var executed = this.computer.run((long) this.cycleBudget);
            this.cycleBudget -= executed;
            this.measuredCycles += executed;
        }
        this.lastNanos = now;
        playSound(hertz);
        measure(now);
        showScreen();
        if (this.keyboardToggle.isSelected()) {
            this.surface.keyboard().update();
        }
    }

    @Override
    public void stop() {
        if (this.sound != null) {
            this.sound.close();
        }
    }

    // The tone of the tape output, at the pitch of the clock rate chosen; silent while paused and
    // unlimited
    private void playSound(final long hertz) {
        final var cycle = this.computer.cpu().cycles();
        if (this.settings.sound() && hertz > 0 && !this.pauseToggle.isSelected()) {
            this.sound.play(this.computer.speaker(), cycle, hertz,
                    (double) this.settings.volume() / Settings.MAX_VOLUME);
        } else {
            this.computer.speaker().skip(cycle);
        }
    }

    private void showScreen() {
        this.computer.copyVideoRam(this.videoRam);
        this.display.render(this.videoRam, this.pixels, this.settings.phosphor());
        this.surface.screen().show(this.pixels);
    }

    // The reset key: the typed text is dropped as well
    private void reset() {
        this.computer.keyboard().clear();
        this.computer.reset();
        this.memoryPanel.clearChanges();
    }

    // Clock rate and frame rate over the last second; the status bar and the State tab show them ten
    // times a second
    private void measure(final long now) {
        this.measuredFrames++;
        if (this.measureStart < 0) {
            this.measureStart = now;
        } else if (now - this.measureStart >= NANOS_PER_SECOND) {
            final var seconds = (now - this.measureStart) / NANOS_PER_SECOND;
            this.clockHz = this.measuredCycles / seconds;
            this.framesPerSecond = this.measuredFrames / seconds;
            this.measureStart = now;
            this.measuredCycles = 0;
            this.measuredFrames = 0;
        }
        if (now - this.lastStateUpdate >= STATE_INTERVAL_NANOS) {
            this.lastStateUpdate = now;
            showState();
        }
    }

    private void showState() {
        if (this.computer.cassette().restingUnsaved(this.computer.cpu().cycles())) {
            try {
                saveRecording();
            } catch (final IOException e) {
                showError(String.format(text("error.write"), this.tapeOutput, e.getMessage()));
            }
        }
        if (this.tapeInput != null && wave(this.tapeInput)) {
            updateTapeState();
        }
        this.statusBar.update(this.clockHz, this.framesPerSecond, this.pauseToggle.isSelected());
        if (this.sidebarToggle.isSelected()) {
            this.statePanel.update(this.clockHz, this.framesPerSecond);
            this.memoryPanel.update();
        }
    }
}
