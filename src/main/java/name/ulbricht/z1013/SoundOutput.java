package name.ulbricht.z1013;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;

import name.ulbricht.z1013.machine.Speaker;

/// Plays the samples of the [Speaker] on the sound card: 44.1 kHz, 16 bits, mono.
///
/// Each frame adds what the emulation produced since the last one, without waiting for the sound
/// card: what does not fit into the line's buffer is dropped, so the sound never holds up the
/// emulation. A high-pass filter takes away the constant level, so a resting output is silent.
final class SoundOutput implements AutoCloseable {

    private static final float SAMPLE_RATE = 44_100;
    // About 90 ms in the line, of which at most 60 ms are kept queued
    private static final int BUFFER_FRAMES = 4096;
    private static final int MAX_QUEUED_FRAMES = 2646;
    private static final double AMPLITUDE = 12_000;
    private static final double HIGH_PASS = 0.995;

    private final SourceDataLine line;
    private final float[] samples = new float[BUFFER_FRAMES];
    private final byte[] bytes = new byte[BUFFER_FRAMES * 2];
    private double lastInput;
    private double lastOutput;

    private SoundOutput(final SourceDataLine line) {
        this.line = line;
    }

    /// Opens the sound card.
    ///
    /// @return the output, silent if there is no sound card or it is busy
    static SoundOutput open() {
        final var format = new AudioFormat(SAMPLE_RATE, Short.SIZE, 1, true, false);
        try {
            final var line = AudioSystem.getSourceDataLine(format);
            line.open(format, BUFFER_FRAMES * 2);
            line.start();
            return new SoundOutput(line);
        } catch (final LineUnavailableException | IllegalArgumentException | SecurityException e) {
            System.err.println("No sound: " + e);
            return new SoundOutput(null);
        }
    }

    /// Plays the level changes up to a clock cycle.
    ///
    /// @param speaker the speaker with the level changes
    /// @param until the clock cycle the emulation has reached
    /// @param clockHz the clock rate the emulation runs at
    /// @param volume the volume, 0 to 1
    void play(final Speaker speaker, final long until, final double clockHz, final double volume) {
        if (this.line == null) {
            speaker.skip(until);
            return;
        }
        final var cyclesPerSample = clockHz / SAMPLE_RATE;
        int count;
        do {
            count = speaker.render(until, cyclesPerSample, this.samples);
            final var queued = (this.line.getBufferSize() - this.line.available()) / 2;
            final var frames = Math.max(0, Math.min(count, MAX_QUEUED_FRAMES - queued));
            fillBytes(frames, volume);
            this.line.write(this.bytes, 0, frames * 2);
        } while (count == this.samples.length);
    }

    // Turns samples into 16-bit values, without their constant level
    private void fillBytes(final int frames, final double volume) {
        for (var index = 0; index < frames; index++) {
            final var input = this.samples[index] * volume;
            this.lastOutput = input - this.lastInput + HIGH_PASS * this.lastOutput;
            this.lastInput = input;
            final var value = (int) Math.round(this.lastOutput * AMPLITUDE);
            this.bytes[2 * index] = (byte) value;
            this.bytes[2 * index + 1] = (byte) (value >> Byte.SIZE);
        }
    }

    @Override
    public void close() {
        if (this.line != null) {
            this.line.close();
        }
    }
}
