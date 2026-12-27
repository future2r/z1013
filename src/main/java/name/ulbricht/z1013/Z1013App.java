package name.ulbricht.z1013;

import java.util.ResourceBundle;
import java.util.function.UnaryOperator;
import java.util.prefs.Preferences;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.ToolBar;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.stage.Screen;
import javafx.stage.Stage;

import name.ulbricht.z1013.dialog.About;
import name.ulbricht.z1013.dialog.AboutDialog;
import name.ulbricht.z1013.dialog.SettingsDialog;
import name.ulbricht.z1013.files.Examples;
import name.ulbricht.z1013.files.Folders;
import name.ulbricht.z1013.files.Png;
import name.ulbricht.z1013.files.ProgramFiles;
import name.ulbricht.z1013.files.TapeDeck;
import name.ulbricht.z1013.files.UserFiles;
import name.ulbricht.z1013.machine.ClockRate;
import name.ulbricht.z1013.machine.Display;
import name.ulbricht.z1013.machine.Rom;
import name.ulbricht.z1013.machine.Z1013;
import name.ulbricht.z1013.settings.KeyboardMode;
import name.ulbricht.z1013.settings.Settings;
import name.ulbricht.z1013.sidebar.CommandsPanel;
import name.ulbricht.z1013.sidebar.MemoryPanel;
import name.ulbricht.z1013.sidebar.StatePanel;
import name.ulbricht.z1013.surface.KeyboardView;
import name.ulbricht.z1013.surface.WorkSurface;
import name.ulbricht.z1013.ui.AppIcons;
import name.ulbricht.z1013.ui.Dialogs;
import name.ulbricht.z1013.ui.Theme;

/// The main window of the emulator.
public final class Z1013App extends Application {

    private static final double PREFERRED_WIDTH = 1480;
    private static final double PREFERRED_HEIGHT = 1100;
    // Largest part of the screen the window takes at start
    private static final double SCREEN_SHARE = 0.9;
    private static final long STATE_INTERVAL_NANOS = 100_000_000;
    private static final int SCREENSHOT_FACTOR = 2;

    private final Preferences preferences = Preferences.userRoot().node("name/ulbricht/z1013/settings");
    private Settings settings = Settings.load(this.preferences);
    private final ResourceBundle messages = ResourceBundle.getBundle("name.ulbricht.z1013.messages");
    private final Dialogs dialogs = new Dialogs(this.messages);
    // The file dialogs open in the examples until a file is used, then where the last one was
    private final UserFiles files = new UserFiles(
            new Folders(Preferences.userRoot().node("name/ulbricht/z1013/files"), Examples.directory()), this.dialogs);

    private final Z1013 computer = new Z1013(this.settings.ramSize());
    private final Pacemaker pacemaker = new Pacemaker(this.computer);
    private final Display display = new Display(Rom.charset());
    private final byte[] videoRam = new byte[Z1013.VIDEO_RAM_SIZE];
    private final int[] pixels = new int[Display.SIZE * Display.SIZE];
    private final ProgramFiles programFiles = new ProgramFiles(this.computer, this.files, this.dialogs);
    private final TapeDeck tapeDeck = new TapeDeck(this.computer, this.files, this.dialogs);
    private final KeyRepeat keyRepeat = new KeyRepeat();
    private SoundOutput sound;

    private final MainToolBar toolBar = new MainToolBar(new ToolBarActions(), this.tapeDeck.menu(), this.messages);
    private final WorkSurface surface = new WorkSurface(this::reset, this.computer.keyboard(), this.messages);
    private final StatePanel statePanel = new StatePanel(this.computer, this.messages);
    private final MemoryPanel memoryPanel = new MemoryPanel(this.computer, this.messages);
    private final StatusBar statusBar = new StatusBar(this.computer, this.surface.screen(), this.messages);
    private Stage stage;
    private long lastStateUpdate;

    /// Created by the JavaFX launcher.
    public Z1013App() {
    }

    @Override
    public void start(final Stage stage) {
        this.stage = stage;
        this.dialogs.setOwner(stage);
        this.sound = SoundOutput.open();
        final var root = root();
        // Light or dark, following the system
        Platform.getPreferences().colorSchemeProperty().addListener((_, _, _) -> Theme.followSystem(root));
        Theme.followSystem(root);

        final var bounds = Screen.getPrimary().getVisualBounds();
        final var scale = Math.min(1, Math.min(bounds.getWidth() * SCREEN_SHARE / PREFERRED_WIDTH,
                bounds.getHeight() * SCREEN_SHARE / PREFERRED_HEIGHT));
        stage.setTitle(text("app.title"));
        AppIcons.apply(stage);
        final var scene = scene(root, PREFERRED_WIDTH * scale, PREFERRED_HEIGHT * scale);
        listenTo(stage);
        stage.setScene(scene);
        stage.show();

        new AnimationTimer() {
            @Override
            public void handle(final long now) {
                frame(now);
            }
        }.start();
    }

    private void listenTo(final Stage window) {
        // Keys held in positional mode would stay down while another window has the focus
        window.focusedProperty().addListener((_, _, focused) -> {
            if (!focused) {
                this.keyRepeat.released();
                this.computer.keyboard().releaseAll();
            }
        });
        // Esc belongs to the sidebar (search and hex bytes): only F11 leaves the full screen
        window.setFullScreenExitKeyCombination(KeyCombination.NO_MATCH);
        window.setFullScreenExitHint(text("fullscreen.hint"));
        window.fullScreenProperty().addListener((_, _, full) -> this.toolBar.showFullScreen(full));
        window.setOnCloseRequest(event -> {
            if (!this.tapeDeck.finishRecording()) {
                event.consume();
            }
        });
    }

    @Override
    public void stop() {
        if (this.sound != null) {
            this.sound.close();
        }
    }

    /// Builds the content of the window with the settings applied: the toolbar, the work surface, the
    /// sidebar and the status bar. The theme is left to the caller.
    ///
    /// @return the root of the scene
    BorderPane root() {
        final var root = new BorderPane(this.surface);
        root.setTop(this.toolBar.node());
        root.setRight(sidebar());
        root.setBottom(this.statusBar.node());
        this.surface.keyboard().visibleProperty().bind(this.toolBar.keyboardVisible());
        apply(this.settings);
        return root;
    }

    private TabPane sidebar() {
        final var commands = new CommandsPanel(this.messages, text -> this.computer.keyboard().type(text),
                this.surface::requestFocus);
        final var tabs = new TabPane(new Tab(text("sidebar.state"), this.statePanel.node()),
                new Tab(text("sidebar.commands"), commands.node()),
                new Tab(text("sidebar.memory"), this.memoryPanel.node()));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getStyleClass().add("sidebar");
        tabs.visibleProperty().bind(this.toolBar.sidebarVisible());
        tabs.managedProperty().bind(this.toolBar.sidebarVisible());
        return tabs;
    }

    /// Puts the content into a scene whose keys go to the Z1013.
    ///
    /// @param root the content from [#root]
    /// @param width the width of the scene
    /// @param height the height of the scene
    /// @return the scene
    Scene scene(final BorderPane root, final double width, final double height) {
        final var scene = new Scene(root, width, height);
        scene.getStylesheets().add(Theme.stylesheet());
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

    /// Returns the toolbar.
    ///
    /// @return the toolbar of the window
    ToolBar toolBar() {
        return this.toolBar.node();
    }

    /// Returns the tape deck.
    ///
    /// @return the tapes of the Z1013
    TapeDeck tapeDeck() {
        return this.tapeDeck;
    }

    /// Shows the screen and, with the given measurements, the state, as each frame does.
    ///
    /// @param clockHz the clock rate measured over the last second
    /// @param framesPerSecond the frames shown over the last second
    void refresh(final double clockHz, final double framesPerSecond) {
        showScreen();
        showState(clockHz, framesPerSecond);
    }

    // Saves the Z1013 screen as it is now, each pixel doubled
    private void saveScreenshot() {
        final var picture = this.pixels.clone();
        this.files.chooseToWriteAs(text("screenshot.title"), "z1013.png", this.files.pictures())
                .ifPresent(file -> this.files.write(file,
                        Png.encode(picture, Display.SIZE, Display.SIZE, SCREENSHOT_FACTOR)));
    }

    private void pause(final boolean paused) {
        this.toolBar.showPaused(paused);
        this.pacemaker.restart();
        showState();
    }

    // One instruction while paused (with the interrupt it may take), shown at once
    private void step() {
        if (this.toolBar.paused()) {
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
        this.toolBar.showFullScreen(this.stage != null && this.stage.isFullScreen());
    }

    // The reset key: the typed text is dropped as well
    private void reset() {
        this.computer.keyboard().clear();
        this.computer.reset();
        this.memoryPanel.clearChanges();
    }

    // Takes new settings: shows them and stores them
    private void change(final Settings changed) {
        apply(changed);
        changed.save(this.preferences);
    }

    private void apply(final Settings changed) {
        if (changed.keyboardMode() != this.settings.keyboardMode()) {
            this.computer.keyboard().releaseAll();
        }
        this.settings = changed;
        this.computer.setRamSize(changed.ramSize());
        // Unlimited, the tape still runs at the original's speed in clock cycles
        final var rate = changed.clockRate();
        this.computer.cassette().setClock(rate == ClockRate.UNLIMITED ? ClockRate.ORIGINAL_HZ : rate.hertz(),
                this.computer.cpu().cycles());
        this.pacemaker.dropBudget();
        final var screen = this.surface.screen();
        screen.setScaling(changed.image().scaling());
        screen.setGlow(changed.image().glow());
        screen.setScanLines(changed.image().scanLines());
        this.surface.setPictureOnly(changed.view().pictureOnly());
        this.statusBar.showKeyboardMode(changed.keyboardMode());
        this.toolBar.show(changed);
    }

    private void keyPressed(final KeyEvent event) {
        final var firstPress = this.keyRepeat.first(event.getCode());
        if (shortcut(event, firstPress) || !editing() && pressKey(event)) {
            event.consume();
        }
    }

    // The keys of the application itself. Those that switch something on and off ignore the repeated presses
    private boolean shortcut(final KeyEvent event, final boolean firstPress) {
        if (KeyInput.control(event) && event.getCode() == KeyCode.R) {
            reset();
            return true;
        }
        switch (event.getCode()) {
            case F5 -> {
                if (firstPress) {
                    pause(!this.toolBar.paused());
                }
            }
            case F9 -> {
                if (firstPress) {
                    change(this.settings.withPictureOnly(!this.settings.view().pictureOnly()));
                }
            }
            case F10 -> step();
            case F11 -> {
                if (firstPress) {
                    fullScreen(!this.toolBar.fullScreen());
                }
            }
            case F12 -> saveScreenshot();
            default -> {
                return false;
            }
        }
        return true;
    }

    // Enter, the arrows and Ctrl+letter, which type no printable character; with key positions kept, every key
    // that has a place on the Z1013 keyboard
    private boolean pressKey(final KeyEvent event) {
        final var keyboard = this.computer.keyboard();
        if (keepsPositions()) {
            final var key = KeyboardView.keyAt(event.getCode());
            if (key < 0) {
                return false;
            }
            keyboard.press(key);
            return true;
        }
        final var text = KeyInput.pressed(event);
        if (text == null) {
            return false;
        }
        keyboard.type(text);
        return true;
    }

    // Printable characters
    private void keyTyped(final KeyEvent event) {
        if (editing() || keepsPositions()) {
            return;
        }
        final var text = KeyInput.typed(event);
        if (text != null) {
            this.computer.keyboard().type(text);
            event.consume();
        }
    }

    // With key positions kept, releasing a PC key releases its Z1013 key
    private void keyReleased(final KeyEvent event) {
        this.keyRepeat.released();
        final var key = KeyboardView.keyAt(event.getCode());
        if (keepsPositions() && key >= 0) {
            this.computer.keyboard().release(key);
            event.consume();
        }
    }

    private boolean keepsPositions() {
        return this.settings.keyboardMode() == KeyboardMode.POSITIONS;
    }

    // While a text field (the command search, the address) or the hex bytes have the focus, the keys belong to them
    private boolean editing() {
        final var owner = this.surface.getScene().getFocusOwner();
        return owner instanceof TextInputControl || this.memoryPanel.owns(owner);
    }

    // Runs the computer for the time since the last frame, plays its sound and shows the screen
    private void frame(final long now) {
        if (this.toolBar.paused()) {
            this.pacemaker.rest(now);
        } else {
            this.pacemaker.run(now, this.settings.clockRate());
        }
        playSound();
        if (now - this.lastStateUpdate >= STATE_INTERVAL_NANOS) {
            this.lastStateUpdate = now;
            showState();
        }
        showScreen();
        if (this.toolBar.keyboardVisible().get()) {
            this.surface.keyboard().update();
        }
    }

    // The tone of the tape output, at the pitch of the clock rate chosen; silent while paused and
    // unlimited
    private void playSound() {
        final var cycle = this.computer.cpu().cycles();
        final var rate = this.settings.clockRate();
        final var tone = this.settings.sound();
        if (tone.on() && rate != ClockRate.UNLIMITED && !this.toolBar.paused()) {
            this.sound.play(this.computer.speaker(), cycle, rate.hertz(),
                    (double) tone.volume() / Settings.MAX_VOLUME);
        } else {
            this.computer.speaker().skip(cycle);
        }
    }

    private void showScreen() {
        this.computer.copyVideoRam(this.videoRam);
        this.display.render(this.videoRam, this.pixels, this.settings.image().phosphor());
        this.surface.screen().show(this.pixels);
    }

    private void showState() {
        showState(this.pacemaker.clockHz(), this.pacemaker.framesPerSecond());
    }

    private void showState(final double clockHz, final double framesPerSecond) {
        this.tapeDeck.update();
        this.statusBar.update(clockHz, framesPerSecond, this.toolBar.paused());
        if (this.toolBar.sidebarVisible().get()) {
            this.statePanel.update(clockHz, framesPerSecond);
            this.memoryPanel.update();
        }
    }

    private String text(final String key) {
        return this.messages.getString(key);
    }

    private final class ToolBarActions implements MainToolBar.Actions {

        @Override
        public void pause(final boolean paused) {
            Z1013App.this.pause(paused);
        }

        @Override
        public void step() {
            Z1013App.this.step();
        }

        @Override
        public void loadProgram() {
            Z1013App.this.programFiles.load();
        }

        @Override
        public void saveProgram() {
            Z1013App.this.programFiles.save();
        }

        @Override
        public void saveScreenshot() {
            Z1013App.this.saveScreenshot();
        }

        @Override
        public void change(final UnaryOperator<Settings> change) {
            Z1013App.this.change(change.apply(Z1013App.this.settings));
        }

        @Override
        public void fullScreen(final boolean on) {
            Z1013App.this.fullScreen(on);
        }

        @Override
        public void showSettings() {
            final var app = Z1013App.this;
            app.dialogs.prepare(new SettingsDialog(app.settings, app.messages)).showAndWait().ifPresent(app::change);
        }

        @Override
        public void showAbout() {
            final var texts = Z1013App.this.messages;
            Z1013App.this.dialogs.prepare(new AboutDialog(About.current(texts), texts)).showAndWait();
        }
    }
}
