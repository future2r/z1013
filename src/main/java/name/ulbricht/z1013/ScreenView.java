package name.ulbricht.z1013;

import java.util.Arrays;

import javafx.scene.canvas.Canvas;
import javafx.scene.effect.Blend;
import javafx.scene.effect.BlendMode;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;

/// Shows the 256 × 256 pixels of the Z1013 screen at any size.
///
/// The picture is first enlarged pixel by pixel to the next whole multiple of 256 that is at
/// least as large as the view, then scaled down smoothly. Every Z1013 pixel thus keeps the same
/// size and sharp edges, also at sizes between the whole multiples. With [Scaling#INTEGER] the
/// picture only takes whole multiples and the rest stays black.
///
/// Black pixels are left transparent: behind them lies the dark, slightly translucent glass of the
/// tube (`Television`, style class `tv-glass`), through which the board shows. The characters are opaque.
///
/// Scan lines darken the lower part of each of the 256 lines, as the gaps between the lines of a tube.
final class ScreenView extends Region {

    // A black pixel as it is shown
    private static final int TRANSPARENT = 0;

    private static final int SIZE = Display.SIZE;
    private static final int MAX_FACTOR = 8;
    // Radius of the glow in Z1013 pixels, and the largest radius a blur takes
    private static final double GLOW_RADIUS = 3;
    private static final double MAX_BLUR = 63;
    // The dark part of each line and how dark it is
    private static final double GAP = 0.4;
    private static final Color GAP_COLOR = Color.rgb(0, 0, 0, 0.45);

    private final ImageView view = new ImageView();
    private final int[] pixels = new int[SIZE * SIZE];
    private int[] enlarged = new int[0];
    private WritableImage image;
    private int factor;
    private Scaling scaling = Scaling.SMOOTH;
    // The glow: a blurred copy of the picture lightens its surroundings
    private final GaussianBlur blur = new GaussianBlur();
    private final Blend glow = new Blend(BlendMode.SCREEN, null, this.blur);
    private final Canvas scanLines = new Canvas();

    /// Creates an empty, black screen.
    ScreenView() {
        Arrays.fill(this.pixels, TRANSPARENT);
        this.scanLines.setMouseTransparent(true);
        this.scanLines.setVisible(false);
        getChildren().addAll(this.view, this.scanLines);
    }

    /// Shows a new picture; its black pixels become transparent.
    ///
    /// @param picture 256 × 256 opaque ARGB pixels, row by row
    void show(final int[] picture) {
        for (var index = 0; index < this.pixels.length; index++) {
            final var pixel = picture[index];
            this.pixels[index] = pixel == Display.BLACK ? TRANSPARENT : pixel;
        }
        paint();
    }

    /// Chooses how the picture fills the view.
    ///
    /// @param newScaling whole multiples only, or any size
    void setScaling(final Scaling newScaling) {
        this.scaling = newScaling;
        requestLayout();
    }

    /// Lets the lit pixels glow into their surroundings, like the phosphor of a tube.
    ///
    /// @param on `true` for the glow
    void setGlow(final boolean on) {
        this.view.setEffect(on ? this.glow : null);
    }

    /// Shows the lines of the picture, as on a tube.
    ///
    /// @param on `true` for scan lines
    void setScanLines(final boolean on) {
        this.scanLines.setVisible(on);
        requestLayout();
    }

    /// Returns the size of the picture for the space available.
    ///
    /// @param scaling whole multiples only, or any size
    /// @param available the width and height available
    /// @return the width and height of the picture; whole multiples are smaller than the space
    ///     unless it is smaller than one multiple
    static double size(final Scaling scaling, final double available) {
        return scaling == Scaling.INTEGER && available >= SIZE ? Math.floor(available / SIZE) * SIZE : available;
    }

    /// Returns how much the picture is enlarged.
    ///
    /// @return the size shown divided by 256
    double scale() {
        return this.view.getFitWidth() / SIZE;
    }

    @Override
    protected void layoutChildren() {
        final var size = size(this.scaling, Math.max(1, Math.floor(Math.min(getWidth(), getHeight()))));
        final var wanted = (int) Math.max(1, Math.min(MAX_FACTOR, Math.ceil(size / SIZE)));
        if (wanted != this.factor) {
            this.factor = wanted;
            this.image = new WritableImage(SIZE * wanted, SIZE * wanted);
            this.enlarged = new int[SIZE * wanted * SIZE * wanted];
            this.view.setImage(this.image);
            paint();
        }
        // Exact multiples need no smoothing
        this.view.setSmooth(size != SIZE * this.factor);
        this.view.setFitWidth(size);
        this.view.setFitHeight(size);
        this.blur.setRadius(Math.min(MAX_BLUR, GLOW_RADIUS * size / SIZE));
        final var x = snapPositionX((getWidth() - size) / 2);
        final var y = snapPositionY((getHeight() - size) / 2);
        this.view.relocate(x, y);
        this.scanLines.relocate(x, y);
        if (this.scanLines.isVisible() && this.scanLines.getWidth() != size) {
            this.scanLines.setWidth(size);
            this.scanLines.setHeight(size);
            final var graphics = this.scanLines.getGraphicsContext2D();
            graphics.clearRect(0, 0, size, size);
            graphics.setFill(GAP_COLOR);
            final var line = size / SIZE;
            for (var row = 0; row < SIZE; row++) {
                graphics.fillRect(0, (row + 1 - GAP) * line, size, GAP * line);
            }
        }
    }

    @Override
    protected double computePrefWidth(final double height) {
        return SIZE;
    }

    @Override
    protected double computePrefHeight(final double width) {
        return SIZE;
    }

    private void paint() {
        if (this.image == null) {
            return;
        }
        final var width = SIZE * this.factor;
        for (var y = 0; y < SIZE; y++) {
            final var row = y * this.factor * width;
            for (var x = 0; x < SIZE; x++) {
                final var from = row + x * this.factor;
                Arrays.fill(this.enlarged, from, from + this.factor, this.pixels[y * SIZE + x]);
            }
            for (var copy = 1; copy < this.factor; copy++) {
                System.arraycopy(this.enlarged, row, this.enlarged, row + copy * width, width);
            }
        }
        this.image.getPixelWriter().setPixels(0, 0, width, width, PixelFormat.getIntArgbPreInstance(), this.enlarged, 0,
                width);
    }
}
