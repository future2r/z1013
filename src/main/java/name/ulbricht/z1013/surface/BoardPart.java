package name.ulbricht.z1013.surface;

/// A part on the main board.
///
/// @param kind what it is
/// @param area its place in the units of the assembly plan
/// @param label the text printed on it, empty for none
record BoardPart(Kind kind, Area area, String label) {

    /// The kinds of parts.
    enum Kind {

        /// A chip with its pins at the long sides, lying.
        DIP(0.5),
        /// A chip standing upright.
        DIP_VERTICAL(0.5),
        /// A memory chip in a ceramic case.
        CERAMIC(0.5),
        /// The metal can of the HF modulator.
        CAN(1.0),
        /// A small black part.
        BLACK(0.4),
        /// A DIN socket.
        DIN(1.0),
        /// A connector at the left edge, its contacts to the right.
        CONNECTOR_LEFT(0.8),
        /// The connector at the right edge, its contacts to the left.
        CONNECTOR_RIGHT(0.8),
        /// The heat sink with the voltage regulator.
        HEAT_SINK(1.8),
        /// An electrolytic capacitor, seen from above.
        ELECTROLYTIC(1.4),
        /// A lying capacitor.
        AXIAL(0.6),
        /// A capacitor lying upright.
        AXIAL_VERTICAL(0.6),
        /// The large capacitor of the power supply.
        BIG(1.4),
        /// A ceramic disc capacitor.
        DISC(0.4),
        /// A resistor.
        RESISTOR(0.3),
        /// An upright resistor.
        RESISTOR_VERTICAL(0.3),
        /// The quartz crystal.
        QUARTZ(0.8),
        /// A strip of adhesive tape.
        TAPE(0),
        /// A bundle of tracks running down.
        TRACES_VERTICAL(0),
        /// A bundle of tracks running across.
        TRACES_HORIZONTAL(0);

        private final double lift;

        Kind(final double lift) {
            this.lift = lift;
        }

        /// Returns how high the part stands above the board.
        ///
        /// @return the height in hundredths of the board width, 0 for flat parts
        double lift() {
            return this.lift;
        }

        /// Returns whether the part is round from above.
        ///
        /// @return `true` for a circle, `false` for a rectangle
        boolean round() {
            return this == ELECTROLYTIC || this == DISC;
        }
    }
}
