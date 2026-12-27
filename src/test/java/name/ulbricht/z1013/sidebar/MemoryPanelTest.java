package name.ulbricht.z1013.sidebar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.ResourceBundle;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import name.ulbricht.z1013.JavaFx;
import name.ulbricht.z1013.machine.RamSize;
import name.ulbricht.z1013.machine.Z1013;

final class MemoryPanelTest {

    private final ResourceBundle messages = ResourceBundle.getBundle("name.ulbricht.z1013.messages");

    @BeforeAll
    static void startPlatform() {
        JavaFx.startHeadless();
    }

    @Test
    void addressErrorGoesWhenThePanelFollowsThePc() throws Exception {
        JavaFx.run(() -> {
            final var memory = new MemoryPanel(new Z1013(RamSize.SIXTEEN_KB), this.messages);
            memory.goTo("XYZ");
            assertEquals(this.messages.getString("memory.invalid"), memory.info());
            memory.follow().fire();
            assertNotEquals(this.messages.getString("memory.invalid"), memory.info());
        });
    }
}
