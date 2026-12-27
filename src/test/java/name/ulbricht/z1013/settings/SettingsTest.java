package name.ulbricht.z1013.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.prefs.Preferences;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import name.ulbricht.z1013.InMemoryPreferencesFactory;
import name.ulbricht.z1013.machine.ClockRate;
import name.ulbricht.z1013.machine.Phosphor;
import name.ulbricht.z1013.machine.RamSize;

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
                new Settings.View(false, false, true),
                new Settings.Image(Phosphor.AMBER, Scaling.INTEGER, true, true), new Settings.Sound(false, 80));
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
        assertEquals(Settings.MAX_VOLUME, Settings.load(this.node).sound().volume());
    }

    @Test
    void withersChangeOneValue() {
        final var settings = Settings.DEFAULTS.withClockRate(ClockRate.FOUR_MHZ).withKeyboardVisible(false)
                .withSidebarVisible(false).withPictureOnly(true);
        assertEquals(new Settings(RamSize.SIXTEEN_KB, ClockRate.FOUR_MHZ, KeyboardMode.TRANSLATE,
                new Settings.View(false, false, true),
                new Settings.Image(Phosphor.WHITE, Scaling.SMOOTH, false, false), new Settings.Sound(true, 50)),
                settings);
    }
}
