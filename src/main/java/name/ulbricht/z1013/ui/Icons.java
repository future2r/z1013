package name.ulbricht.z1013.ui;

import javafx.scene.Node;
import javafx.scene.shape.FillRule;
import javafx.scene.shape.SVGPath;

/// The symbols of the toolbar, drawn on a grid of 16 × 16. Inner shapes cut holes (even-odd
/// rule); their colour comes from the style class `icon`, so they follow the theme.
public enum Icons {

    /// Pause: two bars.
    PAUSE("M3 2h3.5v12H3z M9.5 2H13v12H9.5z"),

    /// Continue: a triangle.
    PLAY("M4 2l10 6-10 6z"),

    /// Single step: a triangle against a bar.
    STEP("M2 2l8 6-8 6z M11 2h3v12h-3z"),

    /// Load: an open folder.
    LOAD("M1 3h5l1.5 1.5H14V7H4.5L1 13z M5 8h11l-3 6H1.5z"),

    /// Save: a floppy disk.
    SAVE("M1 1h11l3 3v11H1z M4 2.5v3.5h7V2.5z M3.5 9h9v4.5h-9z"),

    /// Screenshot: a camera.
    SCREENSHOT("M1 4h3.5L6 2h4l1.5 2H15v10H1z M5 8.5a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z"),

    /// Tape: a cassette.
    TAPE("M1 3h14v10H1z M3.5 6.5a1.5 1.5 0 1 0 3 0a1.5 1.5 0 1 0 -3 0z M9.5 6.5a1.5 1.5 0 1 0 3 0"
            + "a1.5 1.5 0 1 0 -3 0z M4 13l1-2.5h6l1 2.5z"),

    /// On-screen keyboard.
    KEYBOARD("M0 3.5h16v9H0z M1.5 5h2v2h-2z M4.5 5h2v2h-2z M7.5 5h2v2h-2z M10.5 5h2v2h-2z M13.5 5h1v2h-1z"
            + " M1.5 8h2v2h-2z M4.5 8h7v2h-7z M12.5 8h2v2h-2z"),

    /// Only the picture: a screen with a frame on its foot.
    PICTURE("M1 1.5h14v10H1z M3 3.5v6h10v-6z M6 12.5h4v2H6z M4 14h8v1H4z"),

    /// Full screen: four corners pointing outwards.
    FULL_SCREEN("M1 1h5v1.5H2.5V6H1z M10 1h5v5h-1.5V2.5H10z M1 10h1.5v3.5H6V15H1z M13.5 10H15v5h-5v-1.5h3.5z",
            FillRule.NON_ZERO),

    /// Sidebar: a window with a panel on the right.
    SIDEBAR("M1 2h14v12H1z M2.5 3.5v9h7v-9z"),

    /// Settings: three sliders.
    SETTINGS("M1 3h14v1.5H1z M1 7.25h14v1.5H1z M1 11.5h14v1.5H1z M3.5 1.5h2.5v4.5H3.5z M9.5 5.75H12v4.5H9.5z"
            + " M5.5 10h2.5v4.5H5.5z", FillRule.NON_ZERO),

    /// About: an "i" cut out of a circle.
    ABOUT("M8 1a7 7 0 1 0 0 14a7 7 0 1 0 0 -14z M7 3.5h2v2H7z M7 7h2v5.5H7z");

    private final String path;
    private final FillRule rule;

    Icons(final String path) {
        this(path, FillRule.EVEN_ODD);
    }

    Icons(final String path, final FillRule rule) {
        this.path = path;
        this.rule = rule;
    }

    /// Creates a node with the symbol.
    ///
    /// @return the symbol, 16 × 16
    public Node create() {
        final var shape = new SVGPath();
        shape.setContent(this.path);
        shape.setFillRule(this.rule);
        shape.getStyleClass().add("icon");
        return shape;
    }
}
