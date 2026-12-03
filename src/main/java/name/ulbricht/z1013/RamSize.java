package name.ulbricht.z1013;

/// The amount of RAM the Z1013 was fitted with; it starts at address 0000.
enum RamSize {

    /// 1 KB of static RAM, 0000–03FF, as on the first boards.
    ONE_KB(0x0400),

    /// 16 KB, 0000–3FFF: the standard configuration.
    SIXTEEN_KB(0x4000),

    /// 64 KB chips; usable up to the video RAM, 0000–EBFF.
    SIXTY_FOUR_KB(Z1013.VIDEO_RAM);

    private final int bytes;

    RamSize(final int bytes) {
        this.bytes = bytes;
    }

    /// Returns the size of the usable RAM.
    ///
    /// @return the number of bytes from 0000 on
    int bytes() {
        return this.bytes;
    }
}
