package name.ulbricht.z1013.settings;

/// How the PC keyboard drives the Z1013 keyboard.
public enum KeyboardMode {

    /// The characters typed are translated into the keys that give them on the Z1013.
    TRANSLATE,

    /// A PC key holds the Z1013 key with the same label; F1 to F4 are S1 to S4.
    POSITIONS
}
