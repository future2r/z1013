package name.ulbricht.z1013.surface;

import static name.ulbricht.z1013.ui.Nodes.restyle;

import java.util.Random;

import javafx.geometry.Insets;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;

/// The television set the Z1013 is connected to, seen from the front: a wooden cabinet with a grey
/// front, the picture tube in its glossy black surround and a control panel on the right with
/// indicator lamps, two knobs, program keys, the power key and a speaker grille. The cabinet is drawn
/// on a canvas that leaves the tube open; the glass of the tube (style class `tv-glass`) is slightly
/// translucent, so the board shows through it, and a glare (style class `tv-glare`) lies over the
/// picture. Everything keeps the proportions of the design and scales with the size of the set.
final class Television extends Region {

    /// Width of the design in pixels.
    static final double DESIGN_WIDTH = 716;

    /// Height of the design in pixels.
    static final double DESIGN_HEIGHT = 608;

    // At the size of the design the screen inside the glass is 512 pixels, twice the Z1013 picture
    private static final double SCREEN = 512;
    private static final double GLASS_PADDING = 10;
    private static final double GLASS_RADIUS = 34;
    private static final double SURROUND = 10;
    private static final double SURROUND_RADIUS = 42;
    private static final double WOOD = 12;
    private static final double FRONT = 16;
    private static final double TUBE_X = WOOD + FRONT;
    private static final double TUBE_SIZE = SCREEN + 2 * GLASS_PADDING + 2 * SURROUND;
    private static final double GLASS_X = TUBE_X + SURROUND;
    private static final double GLASS_SIZE = SCREEN + 2 * GLASS_PADDING;
    // The control panel: a narrow column of controls and the speaker grille
    private static final double PANEL_X = TUBE_X + TUBE_SIZE + 14;
    private static final double CONTROLS_WIDTH = 32;
    private static final double GRILLE_X = PANEL_X + CONTROLS_WIDTH + 6;
    private static final double GRILLE_RIGHT = DESIGN_WIDTH - WOOD - 10;
    private static final double SHADOW = 22;
    private static final double LAMP_RADIUS = 2.6;
    private static final Color RED_LAMP = Color.web("#ff4a3d");
    private static final Color GREEN_LAMP = Color.web("#3ccf6e");
    private static final Color BLUE_LAMP = Color.web("#4a8cff");
    // The wood grain is always the same
    private static final long GRAIN_SEED = 1013;

    private final Canvas cabinet = new Canvas();
    private final StackPane glass;
    private final Region glare = new Region();
    private final DropShadow shadow = new DropShadow();
    private boolean pictureOnly;

    /// Creates the television set.
    ///
    /// @param screen the view of the Z1013 picture, shown behind the glass
    Television(final ScreenView screen) {
        this.glass = new StackPane(screen);
        this.glass.getStyleClass().add("tv-glass");
        this.glare.getStyleClass().add("tv-glare");
        this.glare.setMouseTransparent(true);
        this.shadow.setColor(Color.rgb(0, 0, 0, 0.55));
        // Only the cabinet throws a shadow: behind the glass it would darken the board
        this.cabinet.setEffect(this.shadow);
        getChildren().addAll(this.cabinet, this.glass, this.glare);
    }

    /// Shows only the picture: without cabinet and glare, the glass fills the set.
    ///
    /// @param on `true` for the picture only
    void setPictureOnly(final boolean on) {
        this.pictureOnly = on;
        this.cabinet.setVisible(!on);
        this.glare.setVisible(!on);
        requestLayout();
    }

    @Override
    protected void layoutChildren() {
        if (this.pictureOnly) {
            restyle(this.glass, "-fx-background-radius: 0;");
            this.glass.setPadding(Insets.EMPTY);
            this.glass.resizeRelocate(0, 0, getWidth(), getHeight());
            return;
        }
        final var scale = Math.min(getWidth() / DESIGN_WIDTH, getHeight() / DESIGN_HEIGHT);
        drawCabinet(scale);
        this.shadow.setRadius(SHADOW * scale);
        this.shadow.setOffsetX(SHADOW * scale / 3);
        this.shadow.setOffsetY(SHADOW * scale / 2);

        final var radius = "-fx-background-radius: " + GLASS_RADIUS * scale + "px;";
        restyle(this.glass, radius);
        restyle(this.glare, radius);
        this.glass.setPadding(new Insets(GLASS_PADDING * scale));
        final var x = snapPositionX(GLASS_X * scale);
        final var y = snapPositionY(GLASS_X * scale);
        final var width = snapSizeX(GLASS_SIZE * scale);
        final var height = snapSizeY(GLASS_SIZE * scale);
        this.glass.resizeRelocate(x, y, width, height);
        this.glare.resizeRelocate(x, y, width, height);
    }

    // Draws the cabinet again when its size has changed
    private void drawCabinet(final double scale) {
        final var width = DESIGN_WIDTH * scale;
        final var height = DESIGN_HEIGHT * scale;
        if (this.cabinet.getWidth() == width && this.cabinet.getHeight() == height) {
            return;
        }
        this.cabinet.setWidth(width);
        this.cabinet.setHeight(height);
        final var graphics = this.cabinet.getGraphicsContext2D();
        graphics.clearRect(0, 0, width, height);
        graphics.save();
        graphics.scale(scale, scale);
        draw(graphics);
        graphics.restore();
    }

    private static void draw(final GraphicsContext g) {
        // Everything but the opening of the tube, where the glass lies: the opening runs the other way
        // round, so it is a hole in the clip
        g.beginPath();
        g.rect(0, 0, DESIGN_WIDTH, DESIGN_HEIGHT);
        opening(g);
        g.clip();
        wood(g);
        front(g);
        tube(g);
        controls(g);
        grille(g);
    }

    // The opening of the tube as a path, counterclockwise
    private static void opening(final GraphicsContext g) {
        final var x = GLASS_X;
        final var size = GLASS_SIZE;
        final var radius = GLASS_RADIUS;
        g.moveTo(x + radius, x);
        g.arcTo(x, x, x, x + radius, radius);
        g.lineTo(x, x + size - radius);
        g.arcTo(x, x + size, x + radius, x + size, radius);
        g.lineTo(x + size - radius, x + size);
        g.arcTo(x + size, x + size, x + size, x + size - radius, radius);
        g.lineTo(x + size, x + radius);
        g.arcTo(x + size, x, x + size - radius, x, radius);
        g.closePath();
    }

    private static void wood(final GraphicsContext g) {
        g.setFill(vertical(Color.web("#9c6b45"), Color.web("#6f4529")));
        fillRound(g, 0, 0, DESIGN_WIDTH, DESIGN_HEIGHT, 10);
        final var random = new Random(GRAIN_SEED);
        for (var y = 0.5; y < DESIGN_HEIGHT; y += 0.5 + random.nextDouble() * 1.5) {
            g.setStroke(Color.rgb(55, 28, 12, 0.08 + 0.22 * random.nextDouble()));
            g.setLineWidth(0.3 + 0.8 * random.nextDouble());
            final var wave = random.nextDouble() * 2 - 1;
            g.strokeLine(0, y, DESIGN_WIDTH, y + wave);
        }
        g.setStroke(Color.web("#4a2c18"));
        g.setLineWidth(1);
        g.strokeRoundRect(0.5, 0.5, DESIGN_WIDTH - 1, DESIGN_HEIGHT - 1, 20, 20);
    }

    private static void front(final GraphicsContext g) {
        final var width = DESIGN_WIDTH - 2 * WOOD;
        final var height = DESIGN_HEIGHT - 2 * WOOD;
        g.setFill(vertical(Color.web("#9a978f"), Color.web("#6c6964")));
        fillRound(g, WOOD, WOOD, width, height, 5);
        // A lit upper edge, a shaded lower edge
        g.setLineWidth(1.5);
        g.setStroke(Color.rgb(255, 255, 255, 0.35));
        g.strokeLine(WOOD + 4, WOOD + 1, WOOD + width - 4, WOOD + 1);
        g.setStroke(Color.rgb(0, 0, 0, 0.35));
        g.strokeLine(WOOD + 4, WOOD + height - 1, WOOD + width - 4, WOOD + height - 1);
        // The groove between tube and panel
        g.setLineWidth(1);
        g.setStroke(Color.rgb(0, 0, 0, 0.45));
        g.strokeLine(PANEL_X - 6, WOOD + 6, PANEL_X - 6, WOOD + height - 6);
        g.setStroke(Color.rgb(255, 255, 255, 0.3));
        g.strokeLine(PANEL_X - 5, WOOD + 6, PANEL_X - 5, WOOD + height - 6);
    }

    private static void tube(final GraphicsContext g) {
        // The front is pressed in around the tube: shaded at the top, lit at the bottom
        g.setFill(vertical(Color.web("#4d4b47"), Color.web("#b3b0a8")));
        fillRound(g, TUBE_X - 5, TUBE_X - 5, TUBE_SIZE + 10, TUBE_SIZE + 10, SURROUND_RADIUS + 5);
        g.setFill(new LinearGradient(0, 0, 0.3, 1, true, CycleMethod.NO_CYCLE, new Stop(0, Color.web("#3a3a3a")),
                new Stop(0.25, Color.web("#151515")), new Stop(1, Color.web("#050505"))));
        fillRound(g, TUBE_X, TUBE_X, TUBE_SIZE, TUBE_SIZE, SURROUND_RADIUS);
        g.setStroke(Color.rgb(255, 255, 255, 0.22));
        g.setLineWidth(1.5);
        g.strokeRoundRect(TUBE_X + 2, TUBE_X + 2, TUBE_SIZE - 4, TUBE_SIZE - 4, 2 * SURROUND_RADIUS - 4,
                2 * SURROUND_RADIUS - 4);
    }

    private static void controls(final GraphicsContext g) {
        final var x = PANEL_X;
        final var center = x + CONTROLS_WIDTH / 2;
        // A dark window with the indicator lamps: red for power on, green and blue off
        g.setFill(Color.web("#2a2a2a"));
        fillRound(g, x + 3, 42, CONTROLS_WIDTH - 6, 12, 2);
        litLamp(g, center - 8, 64, RED_LAMP);
        darkLamp(g, center, 64, GREEN_LAMP);
        darkLamp(g, center + 8, 64, BLUE_LAMP);
        // Ventilation slits
        g.setFill(Color.web("#2b2a28"));
        for (var index = 0; index < 14; index++) {
            fillRound(g, center - 6, 82 + index * 7, 12, 3, 1.5);
        }
        knob(g, center, 252);
        knob(g, center, 288);
        // Eight program keys, each with its lamp
        for (var index = 0; index < 8; index++) {
            final var y = 330 + index * 18;
            g.setFill(Color.web(index == 0 ? "#f0c24a" : "#3a3936"));
            g.fillOval(x + 3, y + 2.5, 4, 4);
            key(g, x + 10, y, CONTROLS_WIDTH - 14, 9);
        }
        // The power key with its green lamp
        litLamp(g, x + 5, DESIGN_HEIGHT - 50, GREEN_LAMP);
        key(g, x + 10, DESIGN_HEIGHT - 55, CONTROLS_WIDTH - 14, 10);
    }

    private static void grille(final GraphicsContext g) {
        final var width = GRILLE_RIGHT - GRILLE_X;
        final var top = WOOD + 14;
        final var bottom = DESIGN_HEIGHT - WOOD - 14;
        g.setFill(Color.web("#55534e"));
        fillRound(g, GRILLE_X, top, width, bottom - top, 3);
        // A blank plate at the top, then the slats of the speaker grille
        g.setFill(vertical(Color.web("#a8a59d"), Color.web("#85827b")));
        fillRound(g, GRILLE_X + 20, top + 10, width - 26, 12, 2);
        for (var y = top + 34; y < bottom - 6; y += 7) {
            g.setFill(vertical(Color.web("#8e8b84"), Color.web("#6d6a64")));
            g.fillRect(GRILLE_X + 4, y, width - 8, 4);
            g.setFill(Color.rgb(255, 255, 255, 0.18));
            g.fillRect(GRILLE_X + 4, y, width - 8, 0.8);
        }
    }

    // With the light it throws on the front
    private static void litLamp(final GraphicsContext g, final double x, final double y, final Color color) {
        final var reach = 3 * LAMP_RADIUS;
        g.setFill(new RadialGradient(0, 0, x, y, reach, false, CycleMethod.NO_CYCLE,
                new Stop(0, color.deriveColor(0, 1, 1, 0.5)), new Stop(1, Color.TRANSPARENT)));
        fillCircle(g, x, y, reach);
        g.setFill(color.brighter());
        fillCircle(g, x, y, LAMP_RADIUS);
    }

    private static void darkLamp(final GraphicsContext g, final double x, final double y, final Color color) {
        g.setFill(color.deriveColor(0, 0.6, 0.35, 1));
        fillCircle(g, x, y, LAMP_RADIUS);
    }

    private static void knob(final GraphicsContext g, final double x, final double y) {
        final var radius = 10;
        g.setFill(Color.rgb(0, 0, 0, 0.35));
        fillCircle(g, x + 1.5, y + 2.5, radius);
        g.setFill(Color.web("#2f2e2b"));
        fillCircle(g, x, y, radius);
        final var cap = radius - 2.5;
        g.setFill(new RadialGradient(0, 0, x - 2, y - 3, 1.6 * cap, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#e8e6e0")), new Stop(1, Color.web("#86837c"))));
        fillCircle(g, x, y, cap);
        g.setStroke(Color.web("#2f2e2b"));
        g.setLineWidth(1.5);
        g.strokeLine(x, y, x + 0.6 * cap, y - 0.6 * cap);
    }

    private static void key(final GraphicsContext g, final double x, final double y, final double w, final double h) {
        g.setFill(Color.rgb(0, 0, 0, 0.4));
        fillRound(g, x + 0.8, y + 1.2, w, h, 1.5);
        g.setFill(vertical(Color.web("#b5b2aa"), Color.web("#7d7a73")));
        fillRound(g, x, y, w, h, 1.5);
    }

    private static void fillCircle(final GraphicsContext g, final double x, final double y, final double radius) {
        g.fillOval(x - radius, y - radius, 2 * radius, 2 * radius);
    }

    private static void fillRound(final GraphicsContext g, final double x, final double y, final double w,
            final double h, final double radius) {
        g.fillRoundRect(x, y, w, h, 2 * radius, 2 * radius);
    }

    private static LinearGradient vertical(final Color top, final Color bottom) {
        return new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE, new Stop(0, top), new Stop(1, bottom));
    }

    @Override
    protected double computePrefWidth(final double height) {
        return DESIGN_WIDTH;
    }

    @Override
    protected double computePrefHeight(final double width) {
        return DESIGN_HEIGHT;
    }
}
