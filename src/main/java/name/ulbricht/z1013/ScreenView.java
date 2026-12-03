package name.ulbricht.z1013;

import java.util.Arrays;

import javafx.scene.image.ImageView;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.Region;

/// Shows the 256 × 256 pixels of the Z1013 screen at any size.
///
/// The picture is first enlarged pixel by pixel to the next whole multiple of 256 that is at
/// least as large as the view, then scaled down smoothly. Every Z1013 pixel thus keeps the same
/// size and sharp edges, also at sizes between the whole multiples.
final class ScreenView extends Region {

    private static final int SIZE = Display.SIZE;
    private static final int MAX_FACTOR = 8;

    private final ImageView view = new ImageView();
    private final int[] pixels = new int[SIZE * SIZE];
    private int[] enlarged = new int[0];
    private WritableImage image;
    private int factor;

    /// Creates an empty, black screen.
    ScreenView() {
        Arrays.fill(this.pixels, Display.BLACK);
        getChildren().add(this.view);
    }

    /// Shows a new picture.
    ///
    /// @param picture 256 × 256 ARGB pixels, row by row
    void show(final int[] picture) {
        System.arraycopy(picture, 0, this.pixels, 0, this.pixels.length);
        paint();
    }

    /// Returns how much the picture is enlarged.
    ///
    /// @return the size shown divided by 256
    double scale() {
        return this.view.getFitWidth() / SIZE;
    }

    @Override
    protected void layoutChildren() {
        final var size = Math.max(1, Math.floor(Math.min(getWidth(), getHeight())));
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
        this.view.relocate(snapPositionX((getWidth() - size) / 2), snapPositionY((getHeight() - size) / 2));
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
