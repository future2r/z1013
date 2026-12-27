package name.ulbricht.z1013.machine;

/// Helpers for tests that run a whole Z1013.
public final class Computers {

    /// The clock cycles of one second at 2 MHz.
    public static final long ONE_SECOND = 2_000_000;

    private Computers() {
    }

    /// Types a text and runs the computer until the last key is up.
    ///
    /// @param computer the computer
    /// @param text the characters to type
    public static void type(final Z1013 computer, final String text) {
        computer.keyboard().type(text);
        while (computer.keyboard().typing()) {
            computer.run(ONE_SECOND / 10);
        }
    }

    /// Returns the screen as text, one line per row; codes that are not printable ASCII become dots.
    ///
    /// @param computer the computer
    /// @return 32 lines of 32 characters
    public static String screenText(final Z1013 computer) {
        final var videoRam = new byte[Z1013.VIDEO_RAM_SIZE];
        computer.copyVideoRam(videoRam);
        final var text = new StringBuilder();
        for (var row = 0; row < Display.CHARACTERS; row++) {
            for (var column = 0; column < Display.CHARACTERS; column++) {
                final var code = videoRam[row * Display.CHARACTERS + column] & 0xFF;
                text.append(code >= 0x20 && code < 0x7F ? (char) code : '.');
            }
            text.append('\n');
        }
        return text.toString();
    }
}
