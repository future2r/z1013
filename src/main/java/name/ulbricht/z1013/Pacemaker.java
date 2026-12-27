package name.ulbricht.z1013;

import name.ulbricht.z1013.machine.ClockRate;
import name.ulbricht.z1013.machine.Z1013;

/// Runs the computer frame by frame at the clock rate chosen and measures the speed it reaches.
final class Pacemaker {

    private static final double NANOS_PER_SECOND = 1e9;
    // Longest time caught up after a pause of the window (e.g. while it is dragged)
    private static final long MAX_CATCH_UP_NANOS = 100_000_000;
    // Unlimited clock: the computer runs in slices for this long per frame, leaving time to draw
    private static final long UNLIMITED_NANOS_PER_FRAME = 12_000_000;
    private static final int UNLIMITED_SLICE = 20_000;
    // No frame yet, or none to measure the time from
    private static final long NEVER = -1;

    private final Z1013 computer;
    private long lastFrame = NEVER;
    // Clock cycles due but not yet run
    private double cycleBudget;
    private long measureStart = NEVER;
    private long measuredCycles;
    private int measuredFrames;
    private double clockHz;
    private double framesPerSecond;

    /// Creates the pacemaker.
    ///
    /// @param computer the Z1013 to run
    Pacemaker(final Z1013 computer) {
        this.computer = computer;
    }

    /// Runs the computer for the time since the last frame.
    ///
    /// @param now the time of this frame in nanoseconds
    /// @param rate the clock rate
    void run(final long now, final ClockRate rate) {
        if (rate == ClockRate.UNLIMITED) {
            runUnlimited();
        } else if (this.lastFrame >= 0) {
            runFor(Math.min(now - this.lastFrame, MAX_CATCH_UP_NANOS), rate.hertz());
        }
        finishFrame(now);
    }

    /// Lets a frame pass without running the computer.
    ///
    /// @param now the time of this frame in nanoseconds
    void rest(final long now) {
        dropBudget();
        finishFrame(now);
    }

    /// Starts anew after a pause: the time paused is not caught up.
    void restart() {
        this.lastFrame = NEVER;
        dropBudget();
    }

    /// Forgets the clock cycles due, for example because the clock rate changes.
    void dropBudget() {
        this.cycleBudget = 0;
    }

    /// Returns the clock rate measured.
    ///
    /// @return the clock cycles per second over the last second
    double clockHz() {
        return this.clockHz;
    }

    /// Returns the frame rate measured.
    ///
    /// @return the frames per second over the last second
    double framesPerSecond() {
        return this.framesPerSecond;
    }

    private void runUnlimited() {
        final var start = System.nanoTime();
        do {
            this.measuredCycles += this.computer.run(UNLIMITED_SLICE);
        } while (System.nanoTime() - start < UNLIMITED_NANOS_PER_FRAME);
    }

    private void runFor(final long nanos, final long hertz) {
        this.cycleBudget += nanos * hertz / NANOS_PER_SECOND;
        final var executed = this.computer.run((long) this.cycleBudget);
        this.cycleBudget -= executed;
        this.measuredCycles += executed;
    }

    private void finishFrame(final long now) {
        this.lastFrame = now;
        this.measuredFrames++;
        if (this.measureStart < 0) {
            this.measureStart = now;
        } else if (now - this.measureStart >= NANOS_PER_SECOND) {
            final var seconds = (now - this.measureStart) / NANOS_PER_SECOND;
            this.clockHz = this.measuredCycles / seconds;
            this.framesPerSecond = this.measuredFrames / seconds;
            this.measureStart = now;
            this.measuredCycles = 0;
            this.measuredFrames = 0;
        }
    }
}
