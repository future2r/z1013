package name.ulbricht.z1013.machine;

import java.io.ByteArrayOutputStream;

/// The cassette recorder at the tape socket: it plays a recording into port B bit 6 of the PIO
/// and records port B bit 7, as the monitor's own tape routines and programs with tape routines
/// of their own use them.
///
/// Time runs in clock cycles of the CPU at the clock rate set with [#setClock], so a recording plays
/// at its own speed whatever the emulation does. Recording makes 8-bit samples at
/// [#RECORD_RATE]; a stretch without change longer than two seconds is shortened to two seconds.
public final class Cassette {

    /// The sample rate of recordings.
    public static final int RECORD_RATE = 22_050;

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
    // Changes not in a file yet, and changes since the last attempt to write them
    private boolean unsaved;
    private boolean due;
    // The samples written since the last change
    private int rest;

    /// Creates a recorder without a cassette.
    Cassette() {
    }

    /// Sets the clock rate the CPU runs at, which turns clock cycles into time. The cycles so far count
    /// at the old rate.
    ///
    /// @param hertz the clock cycles per second
    /// @param cycle the clock cycle of the change
    public void setClock(final long hertz, final long cycle) {
        if (hertz == this.clockHz) {
            return;
        }
        level(cycle);
        if (this.recorded != null) {
            fill(cycle);
        }
        this.clockHz = hertz;
    }

    /// Starts playing a recording from its beginning.
    ///
    /// @param wave the recording
    /// @param cycle the clock cycle it starts at
    public void play(final Wave wave, final long cycle) {
        this.input = wave;
        this.position = 0;
        this.inputCycle = cycle;
    }

    /// Takes the recording out.
    public void stopPlaying() {
        this.input = null;
    }

    /// Returns how far the recording has played.
    ///
    /// @param cycle the clock cycle now
    /// @return 0 to 1, or -1 when nothing plays
    public double progress(final long cycle) {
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
    public void record(final long cycle) {
        this.recorded = new ByteArrayOutputStream();
        this.recordCycle = cycle;
        this.lastOutput = cycle;
        this.pending = 0;
        this.rest = 0;
        this.due = false;
        this.unsaved = false;
    }

    /// Stops recording.
    public void stopRecording() {
        this.recorded = null;
        this.unsaved = false;
        this.due = false;
    }

    /// Takes a change of the tape output.
    ///
    /// @param cycle the clock cycle of the change
    /// @param high the new level
    public void output(final long cycle, final boolean high) {
        if (this.recorded != null && high != this.recordLevel) {
            fill(cycle);
            this.lastOutput = cycle;
            this.rest = 0;
            this.unsaved = true;
            this.due = true;
        }
        this.recordLevel = high;
    }

    /// Returns whether the recording has changes since the last call of [#wav] and the output has rested for a
    /// second since.
    ///
    /// @param cycle the clock cycle now
    /// @return `true` if it is time to save
    public boolean restingUnsaved(final long cycle) {
        return this.due && cycle - this.lastOutput >= this.clockHz;
    }

    /// Returns whether the recording has changes not yet saved.
    ///
    /// @return `true` if changes are waiting
    public boolean unsaved() {
        return this.unsaved;
    }

    /// Returns the recording so far as a WAV file. It stays unsaved until [#saved] tells that the file is
    /// written.
    ///
    /// @param cycle the clock cycle now; the rest since the last change is included
    /// @return the contents of the file, or `null` when nothing is recorded
    public byte[] wav(final long cycle) {
        if (this.recorded == null) {
            return null;
        }
        fill(cycle);
        this.due = false;
        return Wave.write(this.recorded.toByteArray(), RECORD_RATE);
    }

    /// Takes note that the last WAV file was written.
    public void saved() {
        this.unsaved = false;
    }

    // Writes the current level up to a clock cycle, at most MAX_GAP samples since the last change
    private void fill(final long cycle) {
        this.pending += (double) (cycle - this.recordCycle) * RECORD_RATE / this.clockHz;
        this.recordCycle = cycle;
        final var count = (int) Math.min(this.pending, Integer.MAX_VALUE);
        this.pending -= count;
        final var level = this.recordLevel ? HIGH : LOW;
        final var samples = Math.min(count, MAX_GAP - this.rest);
        for (var index = 0; index < samples; index++) {
            this.recorded.write(level);
        }
        this.rest += samples;
    }
}
