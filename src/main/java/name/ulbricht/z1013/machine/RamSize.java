package name.ulbricht.z1013.machine;

/// The amount of RAM the Z1013 was fitted with; it starts at address 0000.
public enum RamSize {

    /// 1 KB of static RAM, 0000–03FF, as on the first boards.
    ONE_KB(1, 0x0400),

    /// 16 KB, 0000–3FFF: the standard configuration.
    SIXTEEN_KB(16, 0x4000),

    /// 64 KB chips; usable up to the video RAM, 0000–EBFF.
    SIXTY_FOUR_KB(64, Z1013.VIDEO_RAM);

    private final int kilobytes;
    private final int bytes;

    RamSize(final int kilobytes, final int bytes) {
        this.kilobytes = kilobytes;
        this.bytes = bytes;
    }

    /// Returns the size of the chips fitted, as the configuration is called.
    ///
    /// @return 1, 16 or 64
    public int kilobytes() {
        return this.kilobytes;
    }

    /// Returns the size of the usable RAM.
    ///
    /// @return the number of bytes from 0000 on
    public int bytes() {
        return this.bytes;
    }
}
