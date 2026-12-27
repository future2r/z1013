package name.ulbricht.z1013.dialog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.ResourceBundle;

import javafx.scene.control.ButtonBar;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import name.ulbricht.z1013.JavaFx;

final class AboutDialogTest {

    private final ResourceBundle messages = ResourceBundle.getBundle("name.ulbricht.z1013.messages");

    @BeforeAll
    static void startPlatform() {
        JavaFx.startHeadless();
    }

    @Test
    void aboutDialogShowsTheFacts() throws Exception {
        JavaFx.run(() -> {
            final var about = new About("Version 9.8.7", "27+1", "27.0.1", "Testix 1.0 (z80)");
            final var dialog = new AboutDialog(about, this.messages);
            final var pane = dialog.getDialogPane();
            assertEquals(this.messages.getString("about.title"), dialog.getTitle());
            final var texts = pane.lookupAll(".label").stream().map(node -> ((Label) node).getText()).toList();
            assertTrue(texts.containsAll(List.of(this.messages.getString("app.title"), "Version 9.8.7",
                    this.messages.getString("about.description"), "27+1", "27.0.1", "Testix 1.0 (z80)")),
                    texts::toString);
            final var icon = (ImageView) pane.lookup(".image-view");
            assertEquals(AboutDialog.ICON_SIZE, icon.getImage().getWidth());
            final var close = pane.getButtonTypes().getFirst();
            assertEquals(1, pane.getButtonTypes().size());
            assertEquals(this.messages.getString("about.close"), close.getText());
            assertEquals(ButtonBar.ButtonData.CANCEL_CLOSE, close.getButtonData());
        });
    }
}
