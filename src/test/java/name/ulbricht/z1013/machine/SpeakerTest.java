package name.ulbricht.z1013.machine;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

final class SpeakerTest {

    private static final float DELTA = 1e-6f;

    private final Speaker speaker = new Speaker();
    private final float[] samples = new float[8];

    @Test
    void levelsBecomeSamplesAveragedOverTheirTime() {
        this.speaker.render(0, 10, this.samples);
        this.speaker.set(15, false);
        this.speaker.set(30, true);
        assertEquals(4, this.speaker.render(40, 10, this.samples));
        // High, half high, low, high
        assertArrayEquals(new float[] {1, 0, -1, 1}, Arrays.copyOf(this.samples, 4), DELTA);
    }

    @Test
    void leftoverTimeGoesIntoTheNextCall() {
        this.speaker.render(0, 10, this.samples);
        this.speaker.set(5, false);
        assertEquals(1, this.speaker.render(15, 10, this.samples));
        assertEquals(0, this.samples[0], DELTA);
        assertEquals(1, this.speaker.render(20, 10, this.samples));
        assertEquals(-1, this.samples[0], DELTA);
    }

    @Test
    void skippedChangesLeaveTheLevel() {
        this.speaker.render(0, 10, this.samples);
        this.speaker.set(5, false);
        this.speaker.skip(100);
        assertEquals(2, this.speaker.render(120, 10, this.samples));
        assertArrayEquals(new float[] {-1, -1}, Arrays.copyOf(this.samples, 2), DELTA);
    }

    @Test
    void changesBeyondTheCapacityAreDropped() {
        this.speaker.render(0, 10, this.samples);
        for (var cycle = 0; cycle < Speaker.CAPACITY; cycle++) {
            this.speaker.set(cycle, cycle % 2 != 0);
        }
        // Dropped: the output stays high
        this.speaker.set(Speaker.CAPACITY, false);
        this.speaker.skip(Speaker.CAPACITY + 10);
        assertEquals(1, this.speaker.render(Speaker.CAPACITY + 20, 10, this.samples));
        assertEquals(1, this.samples[0], DELTA);
        // There is room again
        this.speaker.set(Speaker.CAPACITY + 20, false);
        assertEquals(1, this.speaker.render(Speaker.CAPACITY + 30, 10, this.samples));
        assertEquals(-1, this.samples[0], DELTA);
    }

    @Test
    void theMonitorsTapeRoutineTogglesTheOutput() {
        final var computer = new Z1013(RamSize.SIXTEEN_KB);
        computer.run(2_000_000);
        // S 0000 0100 without a tape file runs the original routine, which writes the tape signal
        computer.keyboard().type("S 0000 0100\r");
        while (computer.keyboard().typing()) {
            computer.run(100_000);
        }
        computer.speaker().skip(computer.cpu().cycles());
        computer.run(2_000_000);
        final var many = new float[44_100];
        final var count = computer.speaker().render(computer.cpu().cycles(), 2_000_000 / 44_100.0, many);
        var changes = 0;
        for (var index = 1; index < count; index++) {
            if (many[index] != many[index - 1]) {
                changes++;
            }
        }
        assertTrue(changes > 100, "changes " + changes);
    }
}
