package name.ulbricht.z1013;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.prefs.Preferences;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

final class SettingsTest {

    private Preferences node;

    @BeforeEach
    void emptyPreferences() {
        InMemoryPreferencesFactory.reset();
        this.node = Preferences.userRoot().node("name/ulbricht/z1013/settings");
    }

    @Test
    void nothingStoredGivesTheDefaults() {
        assertEquals(Settings.DEFAULTS, Settings.load(this.node));
    }

    @Test
    void savedSettingsAreReadBack() {
        final var settings = new Settings(RamSize.SIXTY_FOUR_KB, ClockRate.UNLIMITED, KeyboardMode.POSITIONS,
                TypingSpeed.SLOW, false, false, true, Phosphor.AMBER, Scaling.INTEGER, true, true, false, 80);
        settings.save(this.node);
        assertEquals(settings, Settings.load(this.node));
    }

    @Test
    void unknownValuesFallBackToTheDefaults() {
        this.node.put("clockRate", "EIGHT_MHZ");
        this.node.put("phosphor", "BLUE");
        this.node.put("glow", "maybe");
        assertEquals(Settings.DEFAULTS, Settings.load(this.node));
    }

    @Test
    void volumeIsKeptInItsRange() {
        this.node.putInt("volume", 250);
        assertEquals(Settings.MAX_VOLUME, Settings.load(this.node).volume());
    }

    @Test
    void withersChangeOneValue() {
        final var settings = Settings.DEFAULTS.withClockRate(ClockRate.FOUR_MHZ).withKeyboardVisible(false)
                .withSidebarVisible(false).withPictureOnly(true);
        assertEquals(new Settings(RamSize.SIXTEEN_KB, ClockRate.FOUR_MHZ, KeyboardMode.TRANSLATE,
                TypingSpeed.NORMAL, false, false, true, Phosphor.WHITE, Scaling.SMOOTH, false, false, true, 50),
                settings);
    }
}
