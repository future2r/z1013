package name.ulbricht.z1013.surface;

import java.util.Arrays;

import javafx.beans.value.ObservableValue;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.effect.Blend;
import javafx.scene.effect.BlendMode;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.stage.Window;

import name.ulbricht.z1013.machine.Display;
import name.ulbricht.z1013.settings.Scaling;

/// Shows the 256 × 256 pixels of the Z1013 screen at any size.
///
/// The picture is first enlarged pixel by pixel to the next whole multiple of 256 that is at
/// least as large as the view (up to 2048 pixels), then scaled down smoothly. Every Z1013 pixel thus keeps the same
/// size and sharp edges, also at sizes between the whole multiples. With [Scaling#INTEGER] the
/// picture only takes whole multiples, without this limit, and the rest stays black. All this counts in pixels of
/// the display, also when the display scaling of the system enlarges the window.
///
/// Black pixels are left transparent: behind them lies the dark, slightly translucent glass of the
/// tube (`Television`, style class `tv-glass`), through which the board shows. The characters are opaque.
///
/// Scan lines darken the lower part of each of the 256 lines, as the gaps between the lines of a tube.
public final class ScreenView extends Region {

    // A black pixel as it is shown
    private static final int TRANSPARENT = 0;

    private static final int SIZE = Display.SIZE;
    // Limits the work for each picture at any size; whole multiples are always exact
    private static final int MAX_FACTOR = 8;
    // Forgives rounding when a size snapped to pixels of the display is multiplied back
    private static final double ROUNDING = 1e-3;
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
    private int size;
    private Scaling scaling = Scaling.SMOOTH;
    // Pixels of the display per unit of the layout: the display scaling, e.g. 1.5 for 150 %
    private final ObservableValue<Number> density = sceneProperty().flatMap(Scene::windowProperty)
            .flatMap(Window::outputScaleXProperty).orElse(1.0);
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
        this.density.addListener((_, _, _) -> requestLayout());
    }

    /// Shows a new picture; its black pixels become transparent.
    ///
    /// @param picture 256 × 256 opaque ARGB pixels, row by row
    public void show(final int[] picture) {
        for (var index = 0; index < this.pixels.length; index++) {
            final var pixel = picture[index];
            this.pixels[index] = pixel == Display.BLACK ? TRANSPARENT : pixel;
        }
        paint();
    }

    /// Chooses how the picture fills the view.
    ///
    /// @param newScaling whole multiples only, or any size
    public void setScaling(final Scaling newScaling) {
        this.scaling = newScaling;
        requestLayout();
    }

    /// Lets the lit pixels glow into their surroundings, like the phosphor of a tube.
    ///
    /// @param on `true` for the glow
    public void setGlow(final boolean on) {
        this.view.setEffect(on ? this.glow : null);
    }

    /// Shows the lines of the picture, as on a tube.
    ///
    /// @param on `true` for scan lines
    public void setScanLines(final boolean on) {
        this.scanLines.setVisible(on);
        requestLayout();
    }

    /// Returns the size of the picture for the space available.
    ///
    /// @param scaling whole multiples only, or any size
    /// @param available the width and height available, in units of the layout
    /// @param density the pixels of the display per unit of the layout
    /// @return the width and height of the picture in pixels of the display; whole multiples are smaller than
    ///     the space unless it is smaller than one multiple
    static int size(final Scaling scaling, final double available, final double density) {
        final var pixels = (int) Math.max(1, available * density + ROUNDING);
        return scaling == Scaling.INTEGER && pixels >= SIZE ? pixels / SIZE * SIZE : pixels;
    }

    /// Returns how often each pixel is repeated before the picture is scaled to its size.
    ///
    /// @param scaling whole multiples only, or any size
    /// @param size the size of the picture in pixels of the display
    /// @return the factor, limited unless only whole multiples are taken
    static int factor(final Scaling scaling, final int size) {
        final var factor = Math.ceilDiv(size, SIZE);
        return scaling == Scaling.INTEGER ? factor : Math.min(MAX_FACTOR, factor);
    }

    /// Returns how much the picture is enlarged.
    ///
    /// @return the pixels of the display per Z1013 pixel
    public double scale() {
        return (double) this.size / SIZE;
    }

    @Override
    protected void layoutChildren() {
        final var pixelsPerUnit = this.density.getValue().doubleValue();
        this.size = size(this.scaling, Math.min(getWidth(), getHeight()), pixelsPerUnit);
        enlargeBy(factor(this.scaling, this.size));
        // Exact multiples need no smoothing
        this.view.setSmooth(this.size != SIZE * this.factor);
        final var length = this.size / pixelsPerUnit;
        this.view.setFitWidth(length);
        this.view.setFitHeight(length);
        this.blur.setRadius(Math.min(MAX_BLUR, GLOW_RADIUS * length / SIZE));
        final var x = snapPositionX((getWidth() - length) / 2);
        final var y = snapPositionY((getHeight() - length) / 2);
        this.view.relocate(x, y);
        this.scanLines.relocate(x, y);
        if (this.scanLines.isVisible() && this.scanLines.getWidth() != length) {
            drawScanLines(length);
        }
    }

    private void enlargeBy(final int wanted) {
        if (wanted == this.factor) {
            return;
        }
        this.factor = wanted;
        this.image = new WritableImage(SIZE * wanted, SIZE * wanted);
        this.enlarged = new int[SIZE * wanted * SIZE * wanted];
        this.view.setImage(this.image);
        paint();
    }

    private void drawScanLines(final double length) {
        this.scanLines.setWidth(length);
        this.scanLines.setHeight(length);
        final var graphics = this.scanLines.getGraphicsContext2D();
        graphics.clearRect(0, 0, length, length);
        graphics.setFill(GAP_COLOR);
        final var line = length / SIZE;
        for (var row = 0; row < SIZE; row++) {
            graphics.fillRect(0, (row + 1 - GAP) * line, length, GAP * line);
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
