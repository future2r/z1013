package name.ulbricht.z1013;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ResourceBundle;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.zip.CRC32;
import java.util.zip.DeflaterOutputStream;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.image.PixelFormat;
import javafx.scene.layout.StackPane;

import org.junit.jupiter.api.Test;

/// Writes PNGs to look at without opening a window: the Z1013 screen with
/// `mvnw test -Dtest=ScreenshotTest -Dscreenshot=<file>`, the work surface, the status bar, the
/// settings dialog and the tabs of the sidebar in the light and the dark theme with
/// `-Dshots=<directory>`. Without the properties the tests are skipped.
final class ScreenshotTest {

    private static final long ONE_SECOND = 2_000_000;
    private static final double SIDEBAR_WIDTH = 420;
    private static final double SIDEBAR_HEIGHT = 1000;
    private static final double SMALL_SURFACE = 0.6;
    private static final double STATUS_WIDTH = 1480;
    private static final double STATUS_HEIGHT = 32;
    private static final double SETTINGS_WIDTH = 720;
    private static final double SETTINGS_HEIGHT = 340;

    @Test
    void monitorScreen() throws IOException {
        final var file = System.getProperty("screenshot");
        assumeTrue(file != null && !file.isBlank(), "no -Dscreenshot=<file>");

        final var computer = new Z1013(RamSize.SIXTEEN_KB);
        computer.run(ONE_SECOND);
        writePng(Path.of(file), screen(computer), Display.SIZE, Display.SIZE);
    }

    private static int[] screen(final Z1013 computer) {
        final var videoRam = new byte[Z1013.VIDEO_RAM_SIZE];
        computer.copyVideoRam(videoRam);
        final var pixels = new int[Display.SIZE * Display.SIZE];
        new Display(Rom.charset()).render(videoRam, pixels, Phosphor.GREEN);
        return pixels;
    }

    @Test
    void userInterface() throws Exception {
        final var directory = System.getProperty("shots");
        assumeTrue(directory != null && !directory.isBlank(), "no -Dshots=<directory>");
        Files.createDirectories(Path.of(directory));
        try {
            Platform.startup(() -> { });
        } catch (final IllegalStateException e) {
            // already running
        }
        final var computer = new Z1013(RamSize.SIXTEEN_KB);
        computer.run(ONE_SECOND);
        final var messages = ResourceBundle.getBundle("name.ulbricht.z1013.messages");
        final var done = new CompletableFuture<Void>();
        Platform.runLater(() -> {
            try {
                final var state = new StatePanel(computer, messages);
                state.update(2_000_000, 60);
                final var commands = new CommandsPanel(messages, _ -> { }, () -> { });
                final var surface = new WorkSurface(() -> { }, computer.keyboard(), messages);
                surface.screen().show(screen(computer));
                final var status = new StatusBar(computer, surface.screen(), messages);
                for (final var dark : new boolean[] {false, true}) {
                    final var theme = dark ? "dark" : "light";
                    snapshot(state.node(), dark, SIDEBAR_WIDTH, SIDEBAR_HEIGHT,
                            Path.of(directory, "state-" + theme + ".png"));
                    snapshot(commands.node(), dark, SIDEBAR_WIDTH, SIDEBAR_HEIGHT,
                            Path.of(directory, "commands-" + theme + ".png"));
                    snapshot(surface, dark, WorkSurface.DESIGN_WIDTH, WorkSurface.DESIGN_HEIGHT,
                            Path.of(directory, "surface-" + theme + ".png"));
                    // After the work surface, so that the screen has its size
                    // Running in the light theme, paused in the dark one
                    status.update(dark ? 0 : 1_998_000, 60, dark);
                    snapshot(status.node(), dark, STATUS_WIDTH, STATUS_HEIGHT,
                            Path.of(directory, "status-" + theme + ".png"));
                    // The dialog pane gets the theme itself, as in the application
                    final var settings = new SettingsDialog(Settings.DEFAULTS, messages).getDialogPane();
                    if (dark) {
                        settings.getStyleClass().add("dark");
                    }
                    snapshot(settings, dark, SETTINGS_WIDTH, SETTINGS_HEIGHT,
                            Path.of(directory, "settings-" + theme + ".png"));
                }
                snapshot(surface, false, WorkSurface.DESIGN_WIDTH * SMALL_SURFACE,
                        WorkSurface.DESIGN_HEIGHT * SMALL_SURFACE, Path.of(directory, "surface-small.png"));
                // Amber, whole multiples only, glowing
                final var amber = new int[Display.SIZE * Display.SIZE];
                final var videoRam = new byte[Z1013.VIDEO_RAM_SIZE];
                computer.copyVideoRam(videoRam);
                new Display(Rom.charset()).render(videoRam, amber, Phosphor.AMBER);
                surface.screen().show(amber);
                surface.screen().setScaling(Scaling.INTEGER);
                surface.screen().setGlow(true);
                snapshot(surface, true, WorkSurface.DESIGN_WIDTH, WorkSurface.DESIGN_HEIGHT,
                        Path.of(directory, "surface-amber.png"));
                surface.screen().show(screen(computer));
                surface.screen().setScaling(Scaling.SMOOTH);
                surface.screen().setGlow(false);
                // The S1 layer selected and a key held down
                surface.keyboard().click(Keyboard.S1);
                computer.keyboard().set(Keyboard.ENTER, true);
                surface.keyboard().update();
                snapshot(surface, true, WorkSurface.DESIGN_WIDTH, WorkSurface.DESIGN_HEIGHT,
                        Path.of(directory, "surface-layer.png"));
                done.complete(null);
            } catch (final IOException | RuntimeException e) {
                done.completeExceptionally(e);
            }
        });
        done.get(30, TimeUnit.SECONDS);
    }

    private static void snapshot(final Node node, final boolean dark, final double width, final double height,
            final Path file) throws IOException {
        final var root = new StackPane(node);
        final var scene = new Scene(root, width, height);
        scene.getStylesheets().add(ScreenshotTest.class.getResource("z1013.css").toExternalForm());
        if (dark) {
            root.getStyleClass().add("dark");
        }
        root.applyCss();
        root.layout();
        final var image = scene.snapshot(null);
        final var imageWidth = (int) image.getWidth();
        final var imageHeight = (int) image.getHeight();
        final var pixels = new int[imageWidth * imageHeight];
        image.getPixelReader().getPixels(0, 0, imageWidth, imageHeight, PixelFormat.getIntArgbInstance(), pixels, 0,
                imageWidth);
        writePng(file, pixels, imageWidth, imageHeight);
        root.getChildren().clear();
    }

    // A minimal PNG encoder: 8-bit RGB, no filter
    private static void writePng(final Path file, final int[] argb, final int width, final int height)
            throws IOException {
        final var raw = new ByteArrayOutputStream();
        try (var deflater = new DeflaterOutputStream(raw)) {
            for (var y = 0; y < height; y++) {
                deflater.write(0);
                for (var x = 0; x < width; x++) {
                    final var pixel = argb[y * width + x];
                    deflater.write(pixel >> 16);
                    deflater.write(pixel >> 8);
                    deflater.write(pixel);
                }
            }
        }
        final var header = new ByteArrayOutputStream();
        final var data = new DataOutputStream(header);
        data.writeInt(width);
        data.writeInt(height);
        data.write(new byte[] {8, 2, 0, 0, 0});

        final var png = new ByteArrayOutputStream();
        png.write(new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'});
        chunk(png, "IHDR", header.toByteArray());
        chunk(png, "IDAT", raw.toByteArray());
        chunk(png, "IEND", new byte[0]);
        final var parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.write(file, png.toByteArray());
    }

    private static void chunk(final ByteArrayOutputStream png, final String type, final byte[] content)
            throws IOException {
        final var out = new DataOutputStream(png);
        final var typeBytes = type.getBytes(StandardCharsets.US_ASCII);
        out.writeInt(content.length);
        out.write(typeBytes);
        out.write(content);
        final var crc = new CRC32();
        crc.update(typeBytes);
        crc.update(content);
        out.writeInt((int) crc.getValue());
    }
}
