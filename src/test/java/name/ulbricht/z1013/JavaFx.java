package name.ulbricht.z1013;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import javafx.application.Platform;

/// Runs tests of the user interface on the JavaFX thread.
public final class JavaFx {

    /// What a test does on the JavaFX thread.
    @FunctionalInterface
    public interface Action {

        /// Does it.
        ///
        /// @throws Exception what fails the test
        void run() throws Exception;
    }

    private JavaFx() {
    }

    /// Starts JavaFX unless it runs already.
    public static void start() {
        try {
            Platform.startup(() -> { });
        } catch (final IllegalStateException e) {
            // already running
        }
    }

    /// Starts JavaFX without a display, so that nothing appears on the screen and a build server needs
    /// none.
    public static void startHeadless() {
        System.setProperty("glass.platform", "Headless");
        System.setProperty("prism.order", "sw");
        start();
    }

    /// Runs an action on the JavaFX thread and waits for it.
    ///
    /// @param action the action; what it throws fails the test
    /// @throws Exception what the action threw
    public static void run(final Action action) throws Exception {
        final var done = new CompletableFuture<Void>();
        Platform.runLater(() -> {
            try {
                action.run();
                done.complete(null);
            } catch (final Throwable e) {
                done.completeExceptionally(e);
            }
        });
        done.get(30, TimeUnit.SECONDS);
    }
}
