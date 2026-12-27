package name.ulbricht.z1013.machine;

/// The sound: port B bit 7 of the PIO drives the tape output, and an amplifier on it makes the
/// level changes audible, as programs use it for tones and the monitor's tape routine does.
///
/// The speaker records the level changes with the clock cycle they happen at and turns them into
/// samples later. Each sample is the average level over its time, which keeps tones above the
/// sample rate from folding back as noise. Up to [#CAPACITY] changes are kept between two calls
/// of [#render]; further ones are dropped.
public final class Speaker {

    /// Changes kept between two renderings: enough for a square wave of 500 kHz for 1/10 s.
    static final int CAPACITY = 100_000;

    private final long[] times = new long[CAPACITY];
    private final boolean[] levels = new boolean[CAPACITY];
    private int count;
    private int next;
    private boolean level = true;
    private double rendered = -1;

    /// Creates a speaker with the output high.
    Speaker() {
    }

    /// Sets the level of the output.
    ///
    /// @param cycle the clock cycle of the change
    /// @param high the new level
    void set(final long cycle, final boolean high) {
        if (high == (this.count > 0 ? this.levels[this.count - 1] : this.level) || this.count == CAPACITY) {
            return;
        }
        this.times[this.count] = cycle;
        this.levels[this.count] = high;
        this.count++;
    }

    /// Turns the level changes up to a clock cycle into samples, from where the last call ended.
    ///
    /// @param until the clock cycle to render to
    /// @param cyclesPerSample the clock cycles in one sample
    /// @param samples receives the samples, 1 for high, -1 for low
    /// @return the number of samples written; leftover time goes into the next call
    public int render(final long until, final double cyclesPerSample, final float[] samples) {
        if (this.rendered < 0) {
            this.rendered = until;
        }
        var written = 0;
        while (written < samples.length && this.rendered + cyclesPerSample <= until) {
            final var end = this.rendered + cyclesPerSample;
            samples[written++] = (float) (2 * highCycles(end) / cyclesPerSample - 1);
            this.rendered = end;
        }
        compact();
        return written;
    }

    // The clock cycles the level is high until the end of a sample; takes the changes before that end
    private double highCycles(final double end) {
        var high = 0.0;
        var from = this.rendered;
        while (this.next < this.count && this.times[this.next] < end) {
            final var at = Math.max(from, this.times[this.next]);
            if (this.level) {
                high += at - from;
            }
            from = at;
            this.level = this.levels[this.next++];
        }
        if (this.level) {
            high += end - from;
        }
        return high;
    }

    /// Forgets the changes up to a clock cycle without making samples, as while the sound is off.
    ///
    /// @param until the clock cycle to skip to
    public void skip(final long until) {
        while (this.next < this.count && this.times[this.next] <= until) {
            this.level = this.levels[this.next++];
        }
        this.rendered = until;
        compact();
    }

    // Moves the changes not yet rendered to the front
    private void compact() {
        final var left = this.count - this.next;
        System.arraycopy(this.times, this.next, this.times, 0, left);
        System.arraycopy(this.levels, this.next, this.levels, 0, left);
        this.count = left;
        this.next = 0;
    }
}
