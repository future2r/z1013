package name.ulbricht.z1013;

import static name.ulbricht.z1013.machine.Computers.ONE_SECOND;
import static name.ulbricht.z1013.machine.Computers.type;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.ResourceBundle;

import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ToolBar;
import javafx.scene.image.PixelFormat;
import javafx.scene.layout.StackPane;

import org.junit.jupiter.api.Test;

import name.ulbricht.z1013.dialog.About;
import name.ulbricht.z1013.dialog.AboutDialog;
import name.ulbricht.z1013.dialog.SettingsDialog;
import name.ulbricht.z1013.files.Png;
import name.ulbricht.z1013.machine.Display;
import name.ulbricht.z1013.machine.Keyboard;
import name.ulbricht.z1013.machine.Phosphor;
import name.ulbricht.z1013.machine.RamSize;
import name.ulbricht.z1013.machine.Rom;
import name.ulbricht.z1013.machine.Z1013;
import name.ulbricht.z1013.settings.Scaling;
import name.ulbricht.z1013.settings.Settings;
import name.ulbricht.z1013.sidebar.CommandsPanel;
import name.ulbricht.z1013.sidebar.MemoryPanel;
import name.ulbricht.z1013.sidebar.StatePanel;
import name.ulbricht.z1013.surface.WorkSurface;
import name.ulbricht.z1013.ui.Theme;

/// Writes PNGs to look at without opening a window: the whole window as in the application, with
/// the monitor having shown a memory dump, with `mvnw test -Dtest=ScreenshotTest -Dscreenshot=<file>`
/// (the picture at the top of the README); the work surface, the toolbar, the status
/// bar, the settings and the About dialog and the tabs of the sidebar in the light and the dark theme with
/// `-Dshots=<directory>`. Without the properties the tests are skipped.
final class ScreenshotTest {

    private static final String WINDOW_COMMAND = "D F000 F07F\r";
    private static final double WINDOW_WIDTH = 1480;
    private static final double WINDOW_HEIGHT = 1100;
    private static final double SIDEBAR_WIDTH = 420;
    private static final double SIDEBAR_HEIGHT = 1000;
    private static final double SMALL_SURFACE = 0.6;
    private static final double STATUS_WIDTH = 1480;
    private static final double STATUS_HEIGHT = 32;
    private static final double TOOLBAR_HEIGHT = 44;
    private static final double SETTINGS_WIDTH = 720;
    private static final double SETTINGS_HEIGHT = 370;
    private static final double ABOUT_WIDTH = 480;
    private static final double ABOUT_HEIGHT = 260;

    @Test
    void window() throws Exception {
        final var file = System.getProperty("screenshot");
        assumeTrue(file != null && !file.isBlank(), "no -Dscreenshot=<file>");
        JavaFx.start();
        // The default settings, whatever other tests stored
        InMemoryPreferencesFactory.reset();
        // In English like the README
        final var locale = Locale.getDefault();
        Locale.setDefault(Locale.ROOT);
        try {
            JavaFx.run(() -> {
                // The window of the application with the default settings, in the light theme
                final var app = new Z1013App();
                final var computer = app.computer();
                computer.run(ONE_SECOND);
                type(computer, WINDOW_COMMAND);
                computer.run(ONE_SECOND);
                final var root = app.root();
                final var scene = new Scene(root, WINDOW_WIDTH, WINDOW_HEIGHT);
                scene.getStylesheets().add(Theme.stylesheet());
                root.applyCss();
                root.layout();
                // After the layout, so that the status bar knows the size of the screen
                app.refresh(1_998_000, 60);
                root.applyCss();
                root.layout();
                writeSnapshot(scene, Path.of(file));
            });
        } finally {
            Locale.setDefault(locale);
        }
    }

    private static int[] screen(final Z1013 computer, final Phosphor phosphor) {
        final var videoRam = new byte[Z1013.VIDEO_RAM_SIZE];
        computer.copyVideoRam(videoRam);
        final var pixels = new int[Display.SIZE * Display.SIZE];
        new Display(Rom.charset()).render(videoRam, pixels, phosphor);
        return pixels;
    }

    @Test
    void userInterface() throws Exception {
        final var directory = System.getProperty("shots");
        assumeTrue(directory != null && !directory.isBlank(), "no -Dshots=<directory>");
        Files.createDirectories(Path.of(directory));
        JavaFx.start();
        JavaFx.run(() -> new Shots(Path.of(directory)).write());
    }

    /// The parts of the user interface, shown by one computer after its start, and their pictures.
    private static final class Shots {

        private final Path directory;
        private final ResourceBundle messages = ResourceBundle.getBundle("name.ulbricht.z1013.messages");
        private final Z1013 computer = new Z1013(RamSize.SIXTEEN_KB);
        private final ToolBar toolBar = new Z1013App().toolBar();
        private final StatePanel state = new StatePanel(this.computer, this.messages);
        private final CommandsPanel commands = new CommandsPanel(this.messages, _ -> { }, () -> { });
        private final MemoryPanel memory = new MemoryPanel(this.computer, this.messages);
        private final WorkSurface surface = new WorkSurface(() -> { }, this.computer.keyboard(), this.messages);
        private final StatusBar status = new StatusBar(this.computer, this.surface.screen(), this.messages);

        Shots(final Path directory) {
            this.directory = directory;
            this.computer.run(ONE_SECOND);
        }

        void write() throws IOException {
            this.state.update(2_000_000, 60);
            // Two bytes written at 0100, the next one half typed
            this.memory.goTo("100");
            "3E2A1".chars().forEach(c -> this.memory.editor().type((char) c));
            this.memory.update();
            this.surface.screen().show(screen(this.computer, Phosphor.WHITE));
            writeParts(false);
            writeParts(true);
            writeSmallSurface();
            writeAmberSurface();
            writeSurfaceWithLayer();
            writePictureOnly();
        }

        // Everything in one theme
        private void writeParts(final boolean dark) throws IOException {
            final var suffix = dark ? "-dark.png" : "-light.png";
            snapshot(this.toolBar, dark, STATUS_WIDTH, TOOLBAR_HEIGHT, file("toolbar" + suffix));
            snapshot(this.state.node(), dark, SIDEBAR_WIDTH, SIDEBAR_HEIGHT, file("state" + suffix));
            snapshot(this.commands.node(), dark, SIDEBAR_WIDTH, SIDEBAR_HEIGHT, file("commands" + suffix));
            snapshot(this.memory.node(), dark, SIDEBAR_WIDTH, SIDEBAR_HEIGHT, file("memory" + suffix));
            snapshot(this.surface, dark, WorkSurface.DESIGN_WIDTH, WorkSurface.DESIGN_HEIGHT,
                    file("surface" + suffix));
            // After the work surface, so that the screen has its size; running in the light theme, paused in the dark
            this.status.update(dark ? 0 : 1_998_000, 60, dark);
            snapshot(this.status.node(), dark, STATUS_WIDTH, STATUS_HEIGHT, file("status" + suffix));
            // A dialog pane gets the theme itself, as in the application
            final var settings = new SettingsDialog(Settings.DEFAULTS, this.messages).getDialogPane();
            Theme.setDark(settings, dark);
            snapshot(settings, dark, SETTINGS_WIDTH, SETTINGS_HEIGHT, file("settings" + suffix));
            final var about = new AboutDialog(About.current(this.messages), this.messages).getDialogPane();
            Theme.setDark(about, dark);
            snapshot(about, dark, ABOUT_WIDTH, ABOUT_HEIGHT, file("about" + suffix));
        }

        private void writeSmallSurface() throws IOException {
            snapshot(this.surface, false, WorkSurface.DESIGN_WIDTH * SMALL_SURFACE,
                    WorkSurface.DESIGN_HEIGHT * SMALL_SURFACE, file("surface-small.png"));
        }

        // Amber, whole multiples only, glowing, with scan lines
        private void writeAmberSurface() throws IOException {
            final var screen = this.surface.screen();
            screen.show(screen(this.computer, Phosphor.AMBER));
            screen.setScaling(Scaling.INTEGER);
            screen.setGlow(true);
            screen.setScanLines(true);
            snapshot(this.surface, true, WorkSurface.DESIGN_WIDTH, WorkSurface.DESIGN_HEIGHT,
                    file("surface-amber.png"));
            screen.show(screen(this.computer, Phosphor.WHITE));
            screen.setScaling(Scaling.SMOOTH);
            screen.setGlow(false);
            screen.setScanLines(false);
        }

        // The S1 layer selected and a key held down
        private void writeSurfaceWithLayer() throws IOException {
            this.surface.keyboard().click(Keyboard.S1);
            this.computer.keyboard().press(Keyboard.ENTER);
            this.surface.keyboard().update();
            snapshot(this.surface, true, WorkSurface.DESIGN_WIDTH, WorkSurface.DESIGN_HEIGHT,
                    file("surface-layer.png"));
        }

        // Only the picture, in a wide space, green
        private void writePictureOnly() throws IOException {
            this.surface.screen().show(screen(this.computer, Phosphor.GREEN));
            this.surface.setPictureOnly(true);
            snapshot(this.surface, true, WorkSurface.DESIGN_WIDTH * 1.4, WorkSurface.DESIGN_HEIGHT,
                    file("surface-picture.png"));
        }

        private Path file(final String name) {
            return this.directory.resolve(name);
        }
    }

    private static void snapshot(final Node node, final boolean dark, final double width, final double height,
            final Path file) throws IOException {
        final var root = new StackPane(node);
        final var scene = new Scene(root, width, height);
        scene.getStylesheets().add(Theme.stylesheet());
        Theme.setDark(root, dark);
        root.applyCss();
        root.layout();
        writeSnapshot(scene, file);
        root.getChildren().clear();
    }

    private static void writeSnapshot(final Scene scene, final Path file) throws IOException {
        final var image = scene.snapshot(null);
        final var imageWidth = (int) image.getWidth();
        final var imageHeight = (int) image.getHeight();
        final var pixels = new int[imageWidth * imageHeight];
        image.getPixelReader().getPixels(0, 0, imageWidth, imageHeight, PixelFormat.getIntArgbInstance(), pixels, 0,
                imageWidth);
        writePng(file, pixels, imageWidth, imageHeight);
    }

    private static void writePng(final Path file, final int[] argb, final int width, final int height)
            throws IOException {
        final var parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.write(file, Png.encode(argb, width, height, 1));
    }
}
