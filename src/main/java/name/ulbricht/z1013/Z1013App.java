package name.ulbricht.z1013;

import java.util.ResourceBundle;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import javafx.stage.Screen;
import javafx.stage.Stage;

/// The main window of the emulator.
public final class Z1013App extends Application {

    private static final double PREFERRED_WIDTH = 1480;
    private static final double PREFERRED_HEIGHT = 1100;
    // Largest part of the screen the window takes at start
    private static final double SCREEN_SHARE = 0.9;
    private static final long CLOCK_HZ = 2_000_000;
    // Longest time caught up after a pause of the window (e.g. while it is dragged)
    private static final long MAX_CATCH_UP_NANOS = 100_000_000;
    private static final double NANOS_PER_SECOND = 1e9;

    private final Z1013 computer = new Z1013(RamSize.SIXTEEN_KB);
    private final Display display = new Display(Rom.charset());
    private final byte[] videoRam = new byte[Z1013.VIDEO_RAM_SIZE];
    private final int[] pixels = new int[Display.SIZE * Display.SIZE];
    private final WritableImage image = new WritableImage(Display.SIZE,
            Display.SIZE);
    private final Phosphor phosphor = Phosphor.GREEN;
    private long lastNanos = -1;
    private double cycleBudget;

    /// Created by the JavaFX launcher.
    public Z1013App() {
    }

    @Override
    public void start(final Stage stage) {
        final var messages = ResourceBundle.getBundle("name.ulbricht.z1013.messages");
        final var view = new ImageView(this.image);
        view.setSmooth(false);
        final var root = new StackPane(view);
        root.setStyle("-fx-background-color: #121417;");
        // Integer scaling: the largest whole multiple of 256 pixels that fits
        final Runnable rescale = () -> {
            final var size = Display.SIZE;
            final var factor = Math.max(1, Math.floor(Math.min(root.getWidth(), root.getHeight()) / size));
            view.setFitWidth(size * factor);
            view.setFitHeight(size * factor);
        };
        root.widthProperty().addListener((_, _, _) -> rescale.run());
        root.heightProperty().addListener((_, _, _) -> rescale.run());

        final var bounds = Screen.getPrimary().getVisualBounds();
        final var scale = Math.min(1, Math.min(bounds.getWidth() * SCREEN_SHARE / PREFERRED_WIDTH,
                bounds.getHeight() * SCREEN_SHARE / PREFERRED_HEIGHT));
        stage.setTitle(messages.getString("app.title"));
        final var scene = new Scene(root, PREFERRED_WIDTH * scale, PREFERRED_HEIGHT * scale);
        scene.addEventFilter(KeyEvent.KEY_PRESSED, this::keyPressed);
        scene.addEventFilter(KeyEvent.KEY_TYPED, this::keyTyped);
        stage.setScene(scene);
        stage.show();

        new AnimationTimer() {
            @Override
            public void handle(final long now) {
                frame(now);
            }
        }.start();
    }

    // Keys without a printable character: Enter, the arrows, Ctrl+R (reset) and Ctrl+letter
    private void keyPressed(final KeyEvent event) {
        final var keyboard = this.computer.keyboard();
        final var code = event.getCode();
        if (event.isShortcutDown() && code == KeyCode.R) {
            keyboard.clear();
            this.computer.reset();
        } else if (event.isControlDown() && code.isLetterKey()) {
            keyboard.type(String.valueOf((char) (code.getChar().charAt(0) - '@')));
        } else if (code == KeyCode.ENTER) {
            keyboard.type("\r");
        } else if (code == KeyCode.BACK_SPACE || code == KeyCode.LEFT) {
            keyboard.type("\b");
        } else if (code == KeyCode.RIGHT) {
            keyboard.type("\t");
        } else {
            return;
        }
        event.consume();
    }

    // Printable characters; the monitor works in upper case, so the case is swapped
    private void keyTyped(final KeyEvent event) {
        final var text = event.getCharacter();
        if (text.length() != 1 || event.isControlDown()) {
            return;
        }
        final var character = Keyboard.swapCase(text.charAt(0));
        if (character >= ' ' && character < Keyboard.DELETE) {
            this.computer.keyboard().type(String.valueOf(character));
            event.consume();
        }
    }

    // Runs the computer for the time since the last frame and shows the screen
    private void frame(final long now) {
        if (this.lastNanos >= 0) {
            final var elapsed = Math.min(now - this.lastNanos, MAX_CATCH_UP_NANOS);
            this.cycleBudget += elapsed * CLOCK_HZ / NANOS_PER_SECOND;
            this.cycleBudget -= this.computer.run((long) this.cycleBudget);
        }
        this.lastNanos = now;
        this.computer.copyVideoRam(this.videoRam);
        this.display.render(this.videoRam, this.pixels, this.phosphor);
        final var size = Display.SIZE;
        this.image.getPixelWriter().setPixels(0, 0, size, size, PixelFormat.getIntArgbPreInstance(),
                this.pixels, 0, size);
    }
}
