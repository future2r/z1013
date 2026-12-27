package name.ulbricht.z1013.settings;

/// How the screen fills the space behind the glass of the television.
public enum Scaling {

    /// Only whole multiples of 256 pixels; the rest of the glass stays dark.
    INTEGER,

    /// Any size: enlarged to the next whole multiple, then scaled down smoothly.
    SMOOTH
}
