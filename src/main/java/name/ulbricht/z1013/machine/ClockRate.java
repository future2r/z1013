package name.ulbricht.z1013.machine;

/// The clock rate the emulation runs at.
public enum ClockRate {

    /// 1 MHz, half the speed of the original.
    ONE_MHZ(1_000_000),

    /// 2 MHz, the clock of the original.
    TWO_MHZ(2_000_000),

    /// 4 MHz, as with the common speed-up modification.
    FOUR_MHZ(4_000_000),

    /// As fast as the PC can.
    UNLIMITED(0);

    /// The clock rate of the original Z1013.
    public static final long ORIGINAL_HZ = 2_000_000;

    private final long hertz;

    ClockRate(final long hertz) {
        this.hertz = hertz;
    }

    /// Returns the clock rate.
    ///
    /// @return the cycles per second, 0 for [#UNLIMITED]
    public long hertz() {
        return this.hertz;
    }
}
