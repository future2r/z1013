package name.ulbricht.z1013.machine;

import static name.ulbricht.z1013.machine.Computers.ONE_SECOND;
import static name.ulbricht.z1013.machine.Computers.type;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CassetteTest {

    private static final int START = 0x0100;
    private static final int END = 0x01FF;
    private static final int MAX_SECONDS = 120;

    @Test
    void theMonitorLoadsWhatItSavedOnTape() {
        // Save with the monitor's own routine onto the recorder
        final var source = new Z1013(RamSize.SIXTEEN_KB);
        source.run(ONE_SECOND);
        for (var address = START; address <= END; address++) {
            source.write(address, address * 7 + 3);
        }
        final var cassette = source.cassette();
        cassette.record(source.cpu().cycles());
        type(source, "S 0100 01FF\r");
        var seconds = 0;
        while (!cassette.restingUnsaved(source.cpu().cycles()) && seconds++ < MAX_SECONDS) {
            source.run(ONE_SECOND);
        }
        final var file = cassette.wav(source.cpu().cycles());
        assertTrue(file.length > 1000, "recorded " + file.length);

        // Load it into another Z1013: type L first, then press play, as with a real recorder
        final var target = new Z1013(RamSize.SIXTEEN_KB);
        target.run(ONE_SECOND);
        type(target, "L 0100 01FF\r");
        target.cassette().play(Wave.read(file), target.cpu().cycles());
        seconds = 0;
        while (target.cassette().progress(target.cpu().cycles()) < 1 && seconds++ < MAX_SECONDS) {
            target.run(ONE_SECOND);
        }
        target.run(ONE_SECOND);
        assertArrayEquals(memory(source), memory(target));
    }

    @Test
    void recordingKeepsTheTimeBetweenChanges() {
        final var cassette = new Cassette();
        cassette.record(0);
        cassette.output(0, false);
        // 1/100 s low, then high
        cassette.output(ONE_SECOND / 100, true);
        final var wave = Wave.read(cassette.wav(ONE_SECOND / 50));
        assertEquals(Cassette.RECORD_RATE, wave.rate());
        assertEquals(Cassette.RECORD_RATE / 50, wave.length());
        assertFalse(wave.level(10));
        assertTrue(wave.level(wave.length() - 10));
    }

    @Test
    void aRecordingStaysUnsavedUntilTheFileIsWritten() {
        final var cassette = new Cassette();
        cassette.record(0);
        cassette.output(0, false);
        assertTrue(cassette.restingUnsaved(ONE_SECOND));
        cassette.wav(ONE_SECOND);
        // Writing failed: not tried again until the output changes, but nothing is lost
        assertTrue(cassette.unsaved());
        assertFalse(cassette.restingUnsaved(ONE_SECOND * 2));
        cassette.output(ONE_SECOND * 2, true);
        assertTrue(cassette.restingUnsaved(ONE_SECOND * 3));
        assertEquals(3 * Cassette.RECORD_RATE, Wave.read(cassette.wav(ONE_SECOND * 3)).length());
        cassette.saved();
        assertFalse(cassette.unsaved());
    }

    @Test
    void longRestsAreShortened() {
        final var cassette = new Cassette();
        cassette.record(0);
        cassette.output(0, false);
        cassette.output(ONE_SECOND * 60, true);
        assertEquals(2 * Cassette.RECORD_RATE, Wave.read(cassette.wav(ONE_SECOND * 60)).length());
    }

    @Test
    void aRestIsShortenedAsAWholeAlsoWhenItIsSavedInBetween() {
        final var cassette = new Cassette();
        cassette.record(0);
        cassette.output(0, false);
        assertEquals(Cassette.RECORD_RATE, Wave.read(cassette.wav(ONE_SECOND)).length());
        cassette.output(ONE_SECOND * 60, true);
        // The next rest counts from the change
        assertEquals(3 * Cassette.RECORD_RATE, Wave.read(cassette.wav(ONE_SECOND * 61)).length());
    }

    @Test
    void playingFollowsTheClockRate() {
        final var levels = new boolean[100];
        levels[50] = true;
        final var cassette = new Cassette();
        cassette.setClock(1000, 0);
        cassette.play(new Wave(levels, 100), 0);
        assertFalse(cassette.level(400));
        // At 1000 cycles per second and 100 samples per second, sample 50 is at cycle 500
        assertTrue(cassette.level(505));
        assertFalse(cassette.level(600));
        assertEquals(0.6, cassette.progress(600), 1e-9);
        assertFalse(cassette.level(5000));
    }

    @Test
    void aNewClockRateCountsFromItsChange() {
        final var levels = new boolean[100];
        final var cassette = new Cassette();
        cassette.setClock(1000, 0);
        cassette.play(new Wave(levels, 100), 0);
        cassette.record(0);
        cassette.output(0, false);
        // Half a second at 1000, then a quarter at 2000 cycles per second
        cassette.setClock(2000, 500);
        assertEquals(0.75, cassette.progress(1000), 1e-9);
        assertEquals(Cassette.RECORD_RATE * 3 / 4, Wave.read(cassette.wav(1000)).length());
    }

    private static byte[] memory(final Z1013 computer) {
        final var bytes = new byte[END - START + 1];
        for (var index = 0; index < bytes.length; index++) {
            bytes[index] = (byte) computer.read(START + index);
        }
        return bytes;
    }
}
