package name.ulbricht.z1013.machine;

/// Memory and I/O ports as the CPU sees them.
///
/// Addresses, ports and values passed to the bus are already reduced to 16 and 8 bits; the
/// bus returns values from 0 to FF.
interface Bus {

    /// Reads a byte from memory.
    ///
    /// @param address the address, 0000–FFFF
    /// @return the byte, 00–FF
    int read(int address);

    /// Writes a byte to memory.
    ///
    /// @param address the address, 0000–FFFF
    /// @param value the byte, 00–FF
    void write(int address, int value);

    /// Reads from an I/O port.
    ///
    /// @param port the whole address bus: the port number in the low byte, A (for `IN A,(n)`) or B
    ///     (for the other input instructions) in the high byte
    /// @return the byte, 00–FF
    int in(int port);

    /// Writes to an I/O port.
    ///
    /// @param port the whole address bus, as for [#in(int)]
    /// @param value the byte, 00–FF
    void out(int port, int value);
}
