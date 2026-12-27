package name.ulbricht.z1013.machine;

/// Turns the video RAM into pixels: 32 rows of 32 characters, each 8 × 8 pixels from the
/// character ROM, the leftmost pixel in bit 7.
public final class Display {

    /// Characters per row and rows on the screen.
    static final int CHARACTERS = 32;

    /// Width and height of the picture in pixels.
    public static final int SIZE = CHARACTERS * 8;

    /// The colour of the background: always black.
    public static final int BLACK = 0xFF000000;

    private final byte[] charset;

    /// Creates a display with the given character set.
    ///
    /// @param charset 256 characters of eight bytes, one per pixel row
    public Display(final byte[] charset) {
        this.charset = charset.clone();
    }

    /// Draws the video RAM.
    ///
    /// @param videoRam the 1024 character codes, row by row
    /// @param pixels receives 256 × 256 ARGB pixels, row by row
    /// @param phosphor the colour of the characters
    public void render(final byte[] videoRam, final int[] pixels, final Phosphor phosphor) {
        final var lit = phosphor.argb();
        for (var position = 0; position < CHARACTERS * CHARACTERS; position++) {
            final var glyph = (videoRam[position] & 0xFF) << 3;
            var pixel = (position / CHARACTERS) * 8 * SIZE + (position % CHARACTERS) * 8;
            for (var line = 0; line < 8; line++) {
                final var bits = this.charset[glyph + line];
                for (var bit = 0; bit < 8; bit++) {
                    pixels[pixel + bit] = (bits << bit & 0x80) != 0 ? lit : BLACK;
                }
                pixel += SIZE;
            }
        }
    }
}
