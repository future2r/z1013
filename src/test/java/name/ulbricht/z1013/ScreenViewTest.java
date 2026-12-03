package name.ulbricht.z1013;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class ScreenViewTest {

    @Test
    void smoothScalingFillsTheSpace() {
        assertEquals(700, ScreenView.size(Scaling.SMOOTH, 700));
        assertEquals(200, ScreenView.size(Scaling.SMOOTH, 200));
    }

    @Test
    void integerScalingTakesTheLargestWholeMultiple() {
        assertEquals(512, ScreenView.size(Scaling.INTEGER, 700));
        assertEquals(768, ScreenView.size(Scaling.INTEGER, 768));
        // Smaller than one multiple: the picture still fits
        assertEquals(200, ScreenView.size(Scaling.INTEGER, 200));
    }
}
