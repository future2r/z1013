package name.ulbricht.z1013.settings;

import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

import name.ulbricht.z1013.machine.ClockRate;
import name.ulbricht.z1013.machine.Phosphor;
import name.ulbricht.z1013.machine.RamSize;

/// The settings of the emulator, stored in a preferences node. Missing or unknown values fall back
/// to the defaults.
///
/// @param ramSize the amount of RAM, effective after a reset
/// @param clockRate the clock rate
/// @param keyboardMode how the PC keyboard drives the Z1013 keyboard
/// @param view the parts of the window shown
/// @param image how the screen looks
/// @param sound the tone of the tape output
public record Settings(RamSize ramSize, ClockRate clockRate, KeyboardMode keyboardMode, View view, Image image,
        Sound sound) {

    /// The parts of the window shown.
    ///
    /// @param keyboard whether the on-screen keyboard is shown
    /// @param sidebar whether the sidebar is shown
    /// @param pictureOnly whether the work surface shows only the picture, without board, television and keyboard
    public record View(boolean keyboard, boolean sidebar, boolean pictureOnly) {
    }

    /// How the screen looks.
    ///
    /// @param phosphor the colour of the characters
    /// @param scaling how the screen is scaled
    /// @param glow whether the characters glow
    /// @param scanLines whether the lines of the picture show, as on a tube
    public record Image(Phosphor phosphor, Scaling scaling, boolean glow, boolean scanLines) {
    }

    /// The tone of the tape output.
    ///
    /// @param on whether the sound is on
    /// @param volume the volume, 0 to 100
    public record Sound(boolean on, int volume) {
    }

    /// The defaults: 16 KB, 2 MHz, translated characters, keyboard and sidebar
    /// shown, the whole work surface, white as on the black-and-white television most Z1013 were connected to,
    /// smooth scaling, no glow, no scan lines, sound on at half volume.
    public static final Settings DEFAULTS = new Settings(RamSize.SIXTEEN_KB, ClockRate.TWO_MHZ, KeyboardMode.TRANSLATE,
            new View(true, true, false), new Image(Phosphor.WHITE, Scaling.SMOOTH, false, false),
            new Sound(true, 50));

    /// The loudest volume.
    public static final int MAX_VOLUME = 100;

    private static final String RAM_SIZE = "ramSize";
    private static final String CLOCK_RATE = "clockRate";
    private static final String KEYBOARD_MODE = "keyboardMode";
    private static final String KEYBOARD_VISIBLE = "keyboardVisible";
    private static final String SIDEBAR_VISIBLE = "sidebarVisible";
    private static final String PICTURE_ONLY = "pictureOnly";
    private static final String PHOSPHOR = "phosphor";
    private static final String SCALING = "scaling";
    private static final String GLOW = "glow";
    private static final String SCAN_LINES = "scanLines";
    private static final String SOUND = "sound";
    private static final String VOLUME = "volume";

    /// Reads the settings.
    ///
    /// @param node the preferences node
    /// @return the settings stored, the defaults where nothing (valid) is stored
    public static Settings load(final Preferences node) {
        final var view = new View(node.getBoolean(KEYBOARD_VISIBLE, DEFAULTS.view.keyboard),
                node.getBoolean(SIDEBAR_VISIBLE, DEFAULTS.view.sidebar),
                node.getBoolean(PICTURE_ONLY, DEFAULTS.view.pictureOnly));
        final var image = new Image(read(node, PHOSPHOR, DEFAULTS.image.phosphor),
                read(node, SCALING, DEFAULTS.image.scaling),
                node.getBoolean(GLOW, DEFAULTS.image.glow),
                node.getBoolean(SCAN_LINES, DEFAULTS.image.scanLines));
        final var sound = new Sound(node.getBoolean(SOUND, DEFAULTS.sound.on),
                Math.clamp(node.getInt(VOLUME, DEFAULTS.sound.volume), 0, MAX_VOLUME));
        return new Settings(read(node, RAM_SIZE, DEFAULTS.ramSize),
                read(node, CLOCK_RATE, DEFAULTS.clockRate),
                read(node, KEYBOARD_MODE, DEFAULTS.keyboardMode),
                view, image, sound);
    }

    /// Writes the settings.
    ///
    /// @param node the preferences node
    public void save(final Preferences node) {
        node.put(RAM_SIZE, this.ramSize.name());
        node.put(CLOCK_RATE, this.clockRate.name());
        node.put(KEYBOARD_MODE, this.keyboardMode.name());
        node.putBoolean(KEYBOARD_VISIBLE, this.view.keyboard);
        node.putBoolean(SIDEBAR_VISIBLE, this.view.sidebar);
        node.putBoolean(PICTURE_ONLY, this.view.pictureOnly);
        node.put(PHOSPHOR, this.image.phosphor.name());
        node.put(SCALING, this.image.scaling.name());
        node.putBoolean(GLOW, this.image.glow);
        node.putBoolean(SCAN_LINES, this.image.scanLines);
        node.putBoolean(SOUND, this.sound.on);
        node.putInt(VOLUME, this.sound.volume);
        try {
            node.flush();
        } catch (final BackingStoreException e) {
            System.err.println("Cannot write settings " + node.absolutePath() + ": " + e);
        }
    }

    /// Returns these settings with another clock rate.
    ///
    /// @param rate the clock rate
    /// @return the changed settings
    public Settings withClockRate(final ClockRate rate) {
        return new Settings(this.ramSize, rate, this.keyboardMode, this.view, this.image, this.sound);
    }

    /// Returns these settings with the on-screen keyboard shown or hidden.
    ///
    /// @param visible whether the keyboard is shown
    /// @return the changed settings
    public Settings withKeyboardVisible(final boolean visible) {
        return withView(new View(visible, this.view.sidebar, this.view.pictureOnly));
    }

    /// Returns these settings with the sidebar shown or hidden.
    ///
    /// @param visible whether the sidebar is shown
    /// @return the changed settings
    public Settings withSidebarVisible(final boolean visible) {
        return withView(new View(this.view.keyboard, visible, this.view.pictureOnly));
    }

    /// Returns these settings with only the picture shown, or the whole work surface.
    ///
    /// @param only whether only the picture is shown
    /// @return the changed settings
    public Settings withPictureOnly(final boolean only) {
        return withView(new View(this.view.keyboard, this.view.sidebar, only));
    }

    private Settings withView(final View changed) {
        return new Settings(this.ramSize, this.clockRate, this.keyboardMode, changed, this.image, this.sound);
    }

    private static <E extends Enum<E>> E read(final Preferences node, final String key, final E fallback) {
        try {
            return Enum.valueOf(fallback.getDeclaringClass(), node.get(key, fallback.name()));
        } catch (final IllegalArgumentException e) {
            return fallback;
        }
    }
}
