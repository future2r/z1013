package name.ulbricht.z1013;

/// How the screen fills the space in its bezel.
enum Scaling {

    /// Only whole multiples of 256 pixels; the rest of the bezel stays black.
    INTEGER,

    /// Any size: enlarged to the next whole multiple, then scaled down smoothly.
    SMOOTH
}
