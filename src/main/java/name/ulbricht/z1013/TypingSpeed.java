package name.ulbricht.z1013;

/// How fast typed text strikes the keys of the Z1013: the clock cycles a shift key goes down
/// alone, a stroke is held, and the keyboard rests before the next stroke. Counted in clock cycles,
/// the times follow the clock rate, as the programs' own polling loops do; the comments give them
/// at 2 MHz.
enum TypingSpeed {

    /// 12.5 characters a second (40 ms held, 40 ms released): fast enough for the monitor and
    /// the 3K BASIC.
    NORMAL(40_000, 80_000, 80_000),

    /// 5 characters a second (80 ms held, 120 ms released), for programs that poll the keyboard
    /// themselves and wait after a key, such as KC-BASIC, which misses a key struck within about
    /// 160 ms of the one before.
    SLOW(40_000, 160_000, 240_000);

    private final int shiftCycles;
    private final int holdCycles;
    private final int releaseCycles;

    TypingSpeed(final int shiftCycles, final int holdCycles, final int releaseCycles) {
        this.shiftCycles = shiftCycles;
        this.holdCycles = holdCycles;
        this.releaseCycles = releaseCycles;
    }

    /// Returns how long a shift key goes down before the key it shifts.
    ///
    /// @return clock cycles
    int shiftCycles() {
        return this.shiftCycles;
    }

    /// Returns how long the keys of a stroke are held down.
    ///
    /// @return clock cycles
    int holdCycles() {
        return this.holdCycles;
    }

    /// Returns how long all keys are up after a stroke.
    ///
    /// @return clock cycles
    int releaseCycles() {
        return this.releaseCycles;
    }
}
