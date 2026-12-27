package name.ulbricht.z1013.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import name.ulbricht.z1013.settings.Scaling;

final class ScreenViewTest {

    @Test
    void smoothScalingFillsTheSpace() {
        assertEquals(700, ScreenView.size(Scaling.SMOOTH, 700, 1));
        assertEquals(200, ScreenView.size(Scaling.SMOOTH, 200, 1));
    }

    @Test
    void integerScalingTakesTheLargestWholeMultiple() {
        assertEquals(512, ScreenView.size(Scaling.INTEGER, 700, 1));
        assertEquals(768, ScreenView.size(Scaling.INTEGER, 768, 1));
        // Smaller than one multiple: the picture still fits
        assertEquals(200, ScreenView.size(Scaling.INTEGER, 200, 1));
    }

    @Test
    void sizeCountsInPixelsOfTheDisplay() {
        assertEquals(1050, ScreenView.size(Scaling.SMOOTH, 700, 1.5));
        assertEquals(1024, ScreenView.size(Scaling.INTEGER, 700, 1.5));
        // A width of whole pixels of the display stays whole in spite of rounding
        for (final var density : new double[] {1.1, 1.25, 1.5, 1.75, 2.25}) {
            assertEquals(768, ScreenView.size(Scaling.INTEGER, 768 / density, density));
        }
    }

    @Test
    void wholeMultiplesAreExactAtEverySize() {
        assertEquals(11, ScreenView.factor(Scaling.INTEGER, 2816));
        assertEquals(8, ScreenView.factor(Scaling.SMOOTH, 2816));
        assertEquals(3, ScreenView.factor(Scaling.SMOOTH, 700));
    }
}
