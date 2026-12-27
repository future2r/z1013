package name.ulbricht.z1013.machine;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

final class WaveTest {

    @Test
    void writtenSamplesAreReadBackAsLevels() {
        final var wave = Wave.read(Wave.write(new byte[] {(byte) 0xC0, (byte) 0xC0, 0x40, 0x40, (byte) 0xC0}, 22_050));
        assertEquals(22_050, wave.rate());
        assertArrayEquals(new boolean[] {true, true, false, false, true}, wave.levels());
    }

    @Test
    void sixteenBitStereoUsesTheFirstChannelWithHysteresis() {
        // Left: 1000, 50 (noise near zero keeps the level), -1000, -50, 1000; right is ignored
        final short[] left = {1000, 50, -1000, -50, 1000};
        final var data = ByteBuffer.allocate(left.length * 4).order(ByteOrder.LITTLE_ENDIAN);
        for (final var sample : left) {
            data.putShort(sample).putShort((short) -sample);
        }
        final var wave = Wave.read(file(2, 16, 44_100, data.array()));
        assertEquals(44_100, wave.rate());
        assertArrayEquals(new boolean[] {true, true, false, false, true}, wave.levels());
    }

    @Test
    void otherFilesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> Wave.read(new byte[100]));
        assertThrows(IllegalArgumentException.class, () -> Wave.read(file(1, 24, 44_100, new byte[30])));
    }

    @Test
    void chunkLongerThanTheFileIsRejected() {
        // The size of the fmt chunk: start + size overflows an int
        final var bytes = file(1, 8, 44_100, new byte[30]);
        ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).putInt(16, Integer.MAX_VALUE);
        assertThrows(IllegalArgumentException.class, () -> Wave.read(bytes));
    }

    @Test
    void dataOfACutOffRecordingEndsWithTheFile() {
        for (final var size : new int[] {1000, -1}) {
            final var bytes = file(1, 8, 44_100, new byte[] {(byte) 0xC0, 0x40});
            ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).putInt(40, size);
            assertArrayEquals(new boolean[] {true, false}, Wave.read(bytes).levels());
        }
    }

    @Test
    void emptyRecordingIsAValidFile() {
        assertEquals(0, Wave.read(Wave.write(new byte[0], 22_050)).length());
    }

    private static byte[] file(final int channels, final int bits, final int rate, final byte[] samples) {
        final var buffer = ByteBuffer.allocate(44 + samples.length).order(ByteOrder.LITTLE_ENDIAN);
        buffer.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36 + samples.length)
                .put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16).putShort((short) 1)
                .putShort((short) channels).putInt(rate).putInt(rate * channels * bits / 8)
                .putShort((short) (channels * bits / 8)).putShort((short) bits)
                .put("data".getBytes(StandardCharsets.US_ASCII)).putInt(samples.length).put(samples);
        return buffer.array();
    }
}
