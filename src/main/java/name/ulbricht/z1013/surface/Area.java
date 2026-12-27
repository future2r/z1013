package name.ulbricht.z1013.surface;

/// A rectangle.
///
/// @param x the left edge
/// @param y the top edge
/// @param width the width
/// @param height the height
record Area(double x, double y, double width, double height) {

    /// Returns a rectangle inside this one, given in fractions of its size.
    ///
    /// @param left the left edge, 0 to 1
    /// @param top the top edge, 0 to 1
    /// @param across the width, 1 for the whole width
    /// @param down the height, 1 for the whole height
    /// @return the inner rectangle
    Area part(final double left, final double top, final double across, final double down) {
        return new Area(this.x + left * this.width, this.y + top * this.height, across * this.width,
                down * this.height);
    }

    /// Returns this rectangle in other units.
    ///
    /// @param scale the factor for all coordinates
    /// @return the scaled rectangle
    Area scaled(final double scale) {
        return new Area(this.x * scale, this.y * scale, this.width * scale, this.height * scale);
    }

    /// Returns this rectangle at another place.
    ///
    /// @param right how far to move it to the right
    /// @param down how far to move it down
    /// @return the moved rectangle
    Area moved(final double right, final double down) {
        return new Area(this.x + right, this.y + down, this.width, this.height);
    }

    /// Returns this rectangle enlarged on all four sides.
    ///
    /// @param margin how far each side moves outwards
    /// @return the larger rectangle
    Area grown(final double margin) {
        return new Area(this.x - margin, this.y - margin, this.width + 2 * margin, this.height + 2 * margin);
    }

    /// Returns the horizontal centre.
    ///
    /// @return the x coordinate
    double centerX() {
        return this.x + this.width / 2;
    }

    /// Returns the vertical centre.
    ///
    /// @return the y coordinate
    double centerY() {
        return this.y + this.height / 2;
    }
}
