package name.ulbricht.z1013;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import javafx.application.Platform;

/// Runs tests of the user interface on the JavaFX thread.
final class JavaFx {

    private JavaFx() {
    }

    /// Starts JavaFX unless it runs already.
    static void start() {
        try {
            Platform.startup(() -> { });
        } catch (final IllegalStateException e) {
            // already running
        }
    }

    /// Starts JavaFX without a display, so that nothing appears on the screen and a build server needs
    /// none.
    static void startHeadless() {
        System.setProperty("glass.platform", "Headless");
        System.setProperty("prism.order", "sw");
        start();
    }

    /// Runs an action on the JavaFX thread and waits for it.
    ///
    /// @param action the action; what it throws fails the test
    /// @throws Exception what the action threw
    static void run(final Callable<?> action) throws Exception {
        final var done = new CompletableFuture<Void>();
        Platform.runLater(() -> {
            try {
                action.call();
                done.complete(null);
            } catch (final Throwable e) {
                done.completeExceptionally(e);
            }
        });
        done.get(30, TimeUnit.SECONDS);
    }
}
