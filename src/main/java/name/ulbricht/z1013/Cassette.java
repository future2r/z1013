package name.ulbricht.z1013;

import java.io.ByteArrayOutputStream;

/// The cassette recorder at the tape socket: it plays a recording into port B bit 6 of the PIO
/// and records port B bit 7, as the monitor's own tape routines and programs with tape routines
/// of their own use them.
///
/// Time runs in clock cycles of the CPU at the clock rate set with [#setClock], so a recording plays
/// at its own speed whatever the emulation does. Recording makes 8-bit samples at
/// [#RECORD_RATE]; a stretch without change longer than two seconds is shortened to two seconds.
final class Cassette {

    /// The sample rate of recordings.
    static final int RECORD_RATE = 22_050;

    private static final int MAX_GAP = 2 * RECORD_RATE;
    private static final byte HIGH = (byte) 0xC0;
    private static final byte LOW = 0x40;

    private long clockHz = ClockRate.ORIGINAL_HZ;
    private Wave input;
    private double position;
    private long inputCycle;
    private ByteArrayOutputStream recorded;
    private long recordCycle;
    private double pending;
    private boolean recordLevel = true;
    private long lastOutput;
    private boolean unsaved;

    /// Sets the clock rate the CPU runs at, which turns clock cycles into time.
    ///
    /// @param hertz the clock cycles per second
    void setClock(final long hertz) {
        this.clockHz = hertz;
    }

    /// Starts playing a recording from its beginning.
    ///
    /// @param wave the recording
    /// @param cycle the clock cycle it starts at
    void play(final Wave wave, final long cycle) {
        this.input = wave;
        this.position = 0;
        this.inputCycle = cycle;
    }

    /// Takes the recording out.
    void stopPlaying() {
        this.input = null;
    }

    /// Returns how far the recording has played.
    ///
    /// @param cycle the clock cycle now
    /// @return 0 to 1, or -1 when nothing plays
    double progress(final long cycle) {
        if (this.input == null) {
            return -1;
        }
        level(cycle);
        return Math.min(1, this.position / Math.max(1, this.input.length()));
    }

    /// Returns the level at the tape input.
    ///
    /// @param cycle the clock cycle now
    /// @return `true` for high; low without a recording and after its end
    boolean level(final long cycle) {
        if (this.input == null) {
            return false;
        }
        this.position += (double) (cycle - this.inputCycle) * this.input.rate() / this.clockHz;
        this.inputCycle = cycle;
        final var index = (long) this.position;
        return index < this.input.length() && this.input.level((int) index);
    }

    /// Starts a new recording.
    ///
    /// @param cycle the clock cycle it starts at
    void record(final long cycle) {
        this.recorded = new ByteArrayOutputStream();
        this.recordCycle = cycle;
        this.lastOutput = cycle;
        this.pending = 0;
        this.unsaved = false;
    }

    /// Stops recording.
    void stopRecording() {
        this.recorded = null;
        this.unsaved = false;
    }

    /// Returns whether a recording runs.
    ///
    /// @return `true` while recording
    boolean recording() {
        return this.recorded != null;
    }

    /// Takes a change of the tape output.
    ///
    /// @param cycle the clock cycle of the change
    /// @param high the new level
    void output(final long cycle, final boolean high) {
        if (this.recorded != null && high != this.recordLevel) {
            fill(cycle);
            this.lastOutput = cycle;
            this.unsaved = true;
        }
        this.recordLevel = high;
    }

    /// Returns whether the recording has changes not yet saved and the output has rested for a
    /// second since.
    ///
    /// @param cycle the clock cycle now
    /// @return `true` if it is time to save
    boolean restingUnsaved(final long cycle) {
        return this.unsaved && cycle - this.lastOutput >= this.clockHz;
    }

    /// Returns whether the recording has changes not yet saved.
    ///
    /// @return `true` if changes are waiting
    boolean unsaved() {
        return this.unsaved;
    }

    /// Returns the recording so far as a WAV file and marks it saved.
    ///
    /// @param cycle the clock cycle now; the rest since the last change is included
    /// @return the contents of the file, or `null` when nothing is recorded
    byte[] wav(final long cycle) {
        if (this.recorded == null) {
            return null;
        }
        fill(cycle);
        this.unsaved = false;
        return Wave.write(this.recorded.toByteArray(), RECORD_RATE);
    }

    // Writes the current level up to a clock cycle
    private void fill(final long cycle) {
        this.pending += (double) (cycle - this.recordCycle) * RECORD_RATE / this.clockHz;
        this.recordCycle = cycle;
        final var count = (int) Math.min(this.pending, Integer.MAX_VALUE);
        this.pending -= count;
        final var level = this.recordLevel ? HIGH : LOW;
        for (var index = Math.min(count, MAX_GAP); index > 0; index--) {
            this.recorded.write(level);
        }
    }
}
