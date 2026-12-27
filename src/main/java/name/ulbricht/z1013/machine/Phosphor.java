package name.ulbricht.z1013.machine;

/// The colour of the characters on the black screen.
public enum Phosphor {

    /// White, as on a television set.
    WHITE(0xFFEDEDE8),

    /// Green, as on a monochrome monitor.
    GREEN(0xFF5CFF7A),

    /// Amber, as on a monochrome monitor.
    AMBER(0xFFFFB43C);

    private final int argb;

    Phosphor(final int argb) {
        this.argb = argb;
    }

    /// Returns the colour of a lit pixel.
    ///
    /// @return the colour as opaque ARGB
    int argb() {
        return this.argb;
    }
}
