package name.ulbricht.z1013.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

final class DisplayTest {

    @Test
    void drawsCharactersFromTheCharacterRom() {
        // Character 1: first line with the leftmost and rightmost pixel, last line with the rightmost
        final var charset = new byte[Rom.CHARSET_SIZE];
        charset[8] = (byte) 0x81;
        charset[15] = 0x01;
        final var videoRam = new byte[Z1013.VIDEO_RAM_SIZE];
        videoRam[Display.CHARACTERS + 2] = 1;
        final var pixels = new int[Display.SIZE * Display.SIZE];

        new Display(charset).render(videoRam, pixels, Phosphor.AMBER);

        final var left = 8 * Display.SIZE + 16;
        assertEquals(Phosphor.AMBER.argb(), pixels[left]);
        assertEquals(Display.BLACK, pixels[left + 1]);
        assertEquals(Phosphor.AMBER.argb(), pixels[left + 7]);
        assertEquals(Phosphor.AMBER.argb(), pixels[left + 7 * Display.SIZE + 7]);
        assertEquals(Display.BLACK, pixels[left + 7 * Display.SIZE]);
        assertEquals(Display.BLACK, pixels[0]);
    }

    @Test
    void spaceIsBlank() {
        final var videoRam = new byte[Z1013.VIDEO_RAM_SIZE];
        Arrays.fill(videoRam, (byte) ' ');
        final var pixels = new int[Display.SIZE * Display.SIZE];
        new Display(Rom.charset()).render(videoRam, pixels, Phosphor.WHITE);
        for (final var pixel : pixels) {
            assertEquals(Display.BLACK, pixel);
        }
    }
}
