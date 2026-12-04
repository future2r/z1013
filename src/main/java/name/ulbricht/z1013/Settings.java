package name.ulbricht.z1013;

import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/// The settings of the emulator, stored in a preferences node. Missing or unknown values fall back
/// to the defaults.
///
/// @param ramSize the amount of RAM, effective after a reset
/// @param clockRate the clock rate
/// @param keyboardMode how the PC keyboard drives the Z1013 keyboard
/// @param typingSpeed how fast translated characters are typed
/// @param keyboardVisible whether the on-screen keyboard is shown
/// @param sidebarVisible whether the sidebar is shown
/// @param pictureOnly whether the work surface shows only the picture, without board, television and keyboard
/// @param phosphor the colour of the characters
/// @param scaling how the screen is scaled
/// @param glow whether the characters glow
/// @param scanLines whether the lines of the picture show, as on a tube
/// @param sound whether the sound is on
/// @param volume the volume, 0 to 100
record Settings(RamSize ramSize, ClockRate clockRate, KeyboardMode keyboardMode, TypingSpeed typingSpeed,
        boolean keyboardVisible, boolean sidebarVisible, boolean pictureOnly, Phosphor phosphor, Scaling scaling,
        boolean glow, boolean scanLines,
        boolean sound, int volume) {

    /// The defaults: 16 KB, 2 MHz, translated characters typed at normal speed, keyboard and sidebar
    /// shown, the whole work surface, white as on the black-and-white television most Z1013 were connected to,
    /// smooth scaling, no glow, no scan lines, sound on at half volume.
    static final Settings DEFAULTS = new Settings(RamSize.SIXTEEN_KB, ClockRate.TWO_MHZ, KeyboardMode.TRANSLATE,
            TypingSpeed.NORMAL, true, true, false, Phosphor.WHITE, Scaling.SMOOTH, false, false, true,
            50);

    /// The loudest volume.
    static final int MAX_VOLUME = 100;

    private static final String RAM_SIZE = "ramSize";
    private static final String CLOCK_RATE = "clockRate";
    private static final String KEYBOARD_MODE = "keyboardMode";
    private static final String TYPING_SPEED = "typingSpeed";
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
    static Settings load(final Preferences node) {
        return new Settings(read(node, RAM_SIZE, DEFAULTS.ramSize),
                read(node, CLOCK_RATE, DEFAULTS.clockRate),
                read(node, KEYBOARD_MODE, DEFAULTS.keyboardMode),
                read(node, TYPING_SPEED, DEFAULTS.typingSpeed),
                node.getBoolean(KEYBOARD_VISIBLE, DEFAULTS.keyboardVisible),
                node.getBoolean(SIDEBAR_VISIBLE, DEFAULTS.sidebarVisible),
                node.getBoolean(PICTURE_ONLY, DEFAULTS.pictureOnly),
                read(node, PHOSPHOR, DEFAULTS.phosphor),
                read(node, SCALING, DEFAULTS.scaling),
                node.getBoolean(GLOW, DEFAULTS.glow),
                node.getBoolean(SCAN_LINES, DEFAULTS.scanLines),
                node.getBoolean(SOUND, DEFAULTS.sound),
                Math.clamp(node.getInt(VOLUME, DEFAULTS.volume), 0, MAX_VOLUME));
    }

    /// Writes the settings.
    ///
    /// @param node the preferences node
    void save(final Preferences node) {
        node.put(RAM_SIZE, this.ramSize.name());
        node.put(CLOCK_RATE, this.clockRate.name());
        node.put(KEYBOARD_MODE, this.keyboardMode.name());
        node.put(TYPING_SPEED, this.typingSpeed.name());
        node.putBoolean(KEYBOARD_VISIBLE, this.keyboardVisible);
        node.putBoolean(SIDEBAR_VISIBLE, this.sidebarVisible);
        node.putBoolean(PICTURE_ONLY, this.pictureOnly);
        node.put(PHOSPHOR, this.phosphor.name());
        node.put(SCALING, this.scaling.name());
        node.putBoolean(GLOW, this.glow);
        node.putBoolean(SCAN_LINES, this.scanLines);
        node.putBoolean(SOUND, this.sound);
        node.putInt(VOLUME, this.volume);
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
    Settings withClockRate(final ClockRate rate) {
        return new Settings(this.ramSize, rate, this.keyboardMode, this.typingSpeed, this.keyboardVisible,
                this.sidebarVisible, this.pictureOnly, this.phosphor, this.scaling, this.glow, this.scanLines,
                this.sound, this.volume);
    }

    /// Returns these settings with the on-screen keyboard shown or hidden.
    ///
    /// @param visible whether the keyboard is shown
    /// @return the changed settings
    Settings withKeyboardVisible(final boolean visible) {
        return new Settings(this.ramSize, this.clockRate, this.keyboardMode, this.typingSpeed, visible,
                this.sidebarVisible, this.pictureOnly, this.phosphor, this.scaling, this.glow, this.scanLines,
                this.sound, this.volume);
    }

    /// Returns these settings with the sidebar shown or hidden.
    ///
    /// @param visible whether the sidebar is shown
    /// @return the changed settings
    Settings withSidebarVisible(final boolean visible) {
        return new Settings(this.ramSize, this.clockRate, this.keyboardMode, this.typingSpeed,
                this.keyboardVisible, visible, this.pictureOnly, this.phosphor, this.scaling, this.glow,
                this.scanLines, this.sound, this.volume);
    }

    /// Returns these settings with only the picture shown, or the whole work surface.
    ///
    /// @param only whether only the picture is shown
    /// @return the changed settings
    Settings withPictureOnly(final boolean only) {
        return new Settings(this.ramSize, this.clockRate, this.keyboardMode, this.typingSpeed,
                this.keyboardVisible, this.sidebarVisible, only, this.phosphor, this.scaling, this.glow,
                this.scanLines, this.sound, this.volume);
    }

    private static <E extends Enum<E>> E read(final Preferences node, final String key, final E fallback) {
        try {
            return Enum.valueOf(fallback.getDeclaringClass(), node.get(key, fallback.name()));
        } catch (final IllegalArgumentException e) {
            return fallback;
        }
    }
}
