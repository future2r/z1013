package name.ulbricht.z1013.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.zip.CRC32;

import org.junit.jupiter.api.Test;

final class RomTest {

    @Test
    void monitorIsVersion202() {
        assertEquals(0x5884edabL, crc(Rom.monitor()));
    }

    @Test
    void charsetIsOriginal() {
        assertEquals(0x7023088fL, crc(Rom.charset()));
    }

    @Test
    void returnsCopies() {
        final var first = Rom.monitor();
        first[0] = (byte) ~first[0];
        assertEquals(0x5884edabL, crc(Rom.monitor()));
    }

    private static long crc(final byte[] data) {
        final var crc = new CRC32();
        crc.update(data);
        return crc.getValue();
    }
}
