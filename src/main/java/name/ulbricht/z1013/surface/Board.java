package name.ulbricht.z1013.surface;

import javafx.geometry.VPos;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Paint;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.ArcType;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

import name.ulbricht.z1013.surface.BoardPart.Kind;

/// The main board of the Z1013, drawn after its assembly plan ([BoardPlan]). The parts are decoration: they
/// show no activity, and the tracks are bundles, not the real routing.
///
/// Sizes such as pin pitches and corner radii are in units of a hundredth of the board width.
final class Board {

    private static final double UNITS = 100;

    // The board itself, with a warm light at the top left and a cool shade at the bottom right
    private static final Color BASE = Color.web("#d6cd9e");
    private static final Paint BASE_LIGHT = glow(0.3, 0.2, 0.6, Color.rgb(255, 255, 235, 0.35));
    private static final Paint BASE_SHADE = glow(0.7, 0.6, 0.45, Color.rgb(120, 140, 110, 0.18));
    private static final Color EDGE = Color.web("#a99f6c");
    private static final Color SHADOW = Color.rgb(40, 30, 10, 0.45);
    private static final Paint TOP_FACE = diagonal(new Stop(0, white(0.22)), new Stop(0.45, Color.TRANSPARENT),
            new Stop(1, black(0.22)));

    private static final Color PIN = Color.web("#c9cdd1");
    private static final Color CONTACT = Color.web("#b7bbbf");
    private static final Color TRACE = Color.web("#c4c2b0");
    private static final Color CHIP_LABEL = Color.web("#cfcfcf");
    private static final Paint CHIP = vertical(stop(0, "#2b2b2b"), stop(1, "#151515"));
    private static final Color CERAMIC = Color.web("#d6a59b");
    private static final Paint CERAMIC_LID = vertical(stop(0, "#d9b25f"), stop(1, "#b98f3e"));
    private static final Color CERAMIC_LABEL = Color.web("#3b2a1a");
    private static final Paint CAN = diagonal(stop(0, "#e4e6e8"), stop(0.55, "#a5aaaf"), stop(1, "#c9ccd0"));
    private static final Color CAN_HOLE = Color.web("#34373a");
    private static final Color CAN_EDGE = Color.web("#7e8388");
    private static final Color BLACK_CASE = Color.web("#151515");
    private static final Color DIN = Color.web("#121212");
    private static final Color DIN_PLUG = Color.web("#3a3a3a");
    private static final Color CONNECTOR = Color.web("#cacac5");
    private static final Color CONNECTOR_EDGE = Color.web("#9b9b96");
    private static final Color ELECTROLYTIC_SLEEVE = Color.web("#1c1c1c");
    private static final Color ELECTROLYTIC_RIM = Color.web("#9a9ca0");
    private static final Color ELECTROLYTIC_TOP = Color.web("#dcdde0");
    private static final Stop[] AXIAL = {stop(0, "#7ccbe6"), stop(0.6, "#2a7ea6"), stop(1, "#1d5f80")};
    private static final Paint BIG = horizontal(stop(0, "#1d6878"), stop(0.4, "#52b4c4"), stop(1, "#1d6878"));
    private static final Paint DISC = new RadialGradient(0, 0, 0.4, 0.35, 0.72, true, CycleMethod.NO_CYCLE,
            stop(0, "#f3b468"), stop(1, "#d6882c"));
    private static final Color RESISTOR = Color.web("#9cc4dc");
    private static final Color[] RESISTOR_BANDS = {Color.web("#6b3f26"), Color.web("#222222"), Color.web("#c43a2f")};
    private static final Paint QUARTZ = diagonal(stop(0, "#eceef0"), stop(1, "#a9aeb3"));
    private static final Color QUARTZ_EDGE = Color.web("#8a8f94");
    private static final Color TAPE = Color.web("#efe7c6", 0.85);

    private static final Paint PLATE = vertical(stop(0, "#6a4c3c"), stop(1, "#4a3428"));
    private static final Paint FIN = horizontal(stop(0, "#7a5a48"), stop(0.35, "#4e3729"), stop(1, "#35251c"));
    private static final Paint REGULATOR = diagonal(stop(0, "#d2c9b0"), stop(1, "#8a826d"));
    private static final Color REGULATOR_RING = Color.web("#8f8a78");
    private static final Color REGULATOR_TOP = Color.web("#ddd6c0");
    private static final Paint REGULATOR_LIGHT = diagonal(new Stop(0, white(0.2)), new Stop(0.45, Color.TRANSPARENT),
            new Stop(1, black(0.2)));

    /// Parallel bars, in units.
    private record Stripes(double thickness, double pitch, double offset) {
    }

    private static final Stripes PINS = new Stripes(0.45, 1.18, 0.36);
    private static final Stripes LEFT_CONTACTS = new Stripes(0.4, 0.95, 0);
    private static final Stripes RIGHT_CONTACTS = new Stripes(0.35, 0.7, 0);
    private static final Stripes TRACES = new Stripes(0.2, 0.95, 0);

    private static final double LYING = 0;
    // Text on upright chips reads from bottom to top, as printed
    private static final double UPRIGHT = -90;

    private final GraphicsContext graphics;
    // One hundredth of the board width in pixels, and the scale from the assembly plan to pixels
    private final double unit;
    private final double scale;

    private Board(final GraphicsContext graphics, final double width) {
        this.graphics = graphics;
        this.unit = width / UNITS;
        this.scale = width / BoardPlan.WIDTH;
    }

    /// Draws the board with its top left corner at (0, 0).
    ///
    /// @param graphics where to draw
    /// @param width the width in pixels; the height follows from the proportions of the plan
    static void draw(final GraphicsContext graphics, final double width) {
        final var board = new Board(graphics, width);
        board.drawBase();
        BoardPlan.PARTS.forEach(board::draw);
    }

    private void drawBase() {
        final var base = new Area(0, 0, BoardPlan.WIDTH, BoardPlan.HEIGHT).scaled(this.scale);
        fillRounded(base, 1.2, BASE);
        fillRounded(base, 1.2, BASE_LIGHT);
        fillRounded(base, 1.2, BASE_SHADE);
        this.graphics.setLineWidth(1);
        strokeRounded(base.grown(-0.5), 1.2, EDGE);
    }

    // From the bottom up: the shadow, the part and the light on it
    private void draw(final BoardPart part) {
        final var g = this.graphics;
        final var kind = part.kind();
        final var area = part.area().scaled(this.scale);
        final var body = body(kind, area);
        final var raised = kind.lift() > 0;
        // The heat sink is built of layers and shades them itself; it only throws the soft shadow
        final var layered = kind == Kind.HEAT_SINK;
        if (raised) {
            g.save();
            softShadow(body, kind);
            if (!layered) {
                sideFace(body, kind);
            }
            g.restore();
        }
        g.save();
        drawPart(part, area, body);
        g.restore();
        if (raised && !layered) {
            g.save();
            light(body, kind.round());
            g.restore();
        }
    }

    // The raised body of a part, without its pins
    private static Area body(final Kind kind, final Area area) {
        return switch (kind) {
            case DIP, CERAMIC -> area.part(0, 0.2, 1, 0.6);
            case DIP_VERTICAL -> area.part(0.18, 0, 0.64, 1);
            default -> area;
        };
    }

    // The light falls from the top left, so the shadow lies at the bottom right
    private void softShadow(final Area body, final Kind kind) {
        final var lift = kind.lift() * this.unit;
        this.graphics.setEffect(new GaussianBlur(2 * lift));
        fillFace(body.moved(0.7 * lift, 1.1 * lift).grown(0.3 * lift), kind.round(), SHADOW);
        this.graphics.setEffect(null);
    }

    private void sideFace(final Area body, final Kind kind) {
        final var lift = kind.lift() * this.unit;
        fillFace(body.moved(0.15 * lift, 0.45 * lift), kind.round(), black(0.55));
    }

    // A highlight on the lit top left and a darker bottom right across the top face
    private void light(final Area body, final boolean round) {
        final var g = this.graphics;
        fillFace(body, round, TOP_FACE);
        g.setStroke(white(0.18));
        g.setLineWidth(1);
        final var left = body.x() + 0.5;
        final var top = body.y() + 0.5;
        if (round) {
            g.strokeArc(left, top, body.width() - 1, body.height() - 1, 45, 180, ArcType.OPEN);
        } else {
            g.strokeLine(body.x() + 1, top, body.x() + body.width() - 1, top);
            g.strokeLine(left, body.y() + 1, left, body.y() + body.height() - 1);
        }
    }

    private void fillFace(final Area face, final boolean round, final Paint paint) {
        if (round) {
            fillOval(face, paint);
        } else {
            fillRounded(face, 0.8, paint);
        }
    }

    private void drawPart(final BoardPart part, final Area area, final Area body) {
        switch (part.kind()) {
            case DIP -> {
                columns(area, PINS, PIN);
                chip(body, part.label(), 1.05, LYING);
            }
            case DIP_VERTICAL -> {
                rows(area, PINS, PIN);
                chip(body, part.label(), 1.3, UPRIGHT);
            }
            case CERAMIC -> {
                columns(area, PINS, PIN);
                ceramic(body, part.label());
            }
            case CAN -> can(area);
            case BLACK -> fillRounded(area, 1.2, BLACK_CASE);
            case DIN -> dinSocket(area);
            case CONNECTOR_LEFT -> leftConnector(area);
            case CONNECTOR_RIGHT -> rightConnector(area);
            case HEAT_SINK -> heatSink(area);
            case ELECTROLYTIC -> electrolytic(area);
            case AXIAL -> fillRounded(area, 2.4, vertical(AXIAL));
            case AXIAL_VERTICAL -> fillRounded(area, 2.4, horizontal(AXIAL));
            case BIG -> fillRounded(area, 2.8, BIG);
            case DISC -> fillOval(area, DISC);
            case RESISTOR, RESISTOR_VERTICAL -> resistor(area, part.kind());
            case QUARTZ -> {
                fillRounded(area, 1, QUARTZ);
                strokeRounded(area, 1, QUARTZ_EDGE);
            }
            case TAPE -> fillRect(area, TAPE);
            case TRACES_VERTICAL -> {
                this.graphics.setGlobalAlpha(0.85);
                columns(area, TRACES, TRACE);
            }
            default -> {
                this.graphics.setGlobalAlpha(0.7);
                rows(area, TRACES, TRACE);
            }
        }
    }

    private void chip(final Area body, final String text, final double size, final double angle) {
        fillRounded(body, 0.5, CHIP);
        label(text, body, size, CHIP_LABEL, angle);
    }

    private void ceramic(final Area body, final String text) {
        fillRounded(body, 0.5, CERAMIC);
        fillRect(body.part(0.24, 0.19, 0.52, 0.62), CERAMIC_LID);
        label(text, body, 0.8, CERAMIC_LABEL, LYING);
    }

    private void can(final Area area) {
        final var g = this.graphics;
        final var u = this.unit;
        fillRounded(area, 0.8, CAN);
        fillCircle(area.x() + 0.22 * area.width(), area.y() + 0.66 * area.height(), 1.6 * u, CAN_HOLE);
        fillCircle(area.x() + 0.78 * area.width(), area.y() + 0.26 * area.height(), 1.3 * u, CAN_HOLE);
        g.setLineWidth(0.5 * u);
        strokeRounded(area.grown(-0.25 * u), 0.8, white(0.25));
        g.setLineWidth(1);
        strokeRounded(area, 0.8, CAN_EDGE);
    }

    private void dinSocket(final Area area) {
        fillRounded(area, 2, DIN);
        fillOval(area.part(0.3, 0, 0.7, 1), DIN);
        fillCircle(area.x() + 0.62 * area.width(), area.y() + 0.5 * area.height(),
                0.3 * Math.min(area.width(), area.height()), DIN_PLUG);
    }

    private void leftConnector(final Area area) {
        rows(new Area(area.x() + area.width(), area.y() + 0.12 * area.height(), 2.2 * this.unit,
                0.76 * area.height()), LEFT_CONTACTS, CONTACT);
        connector(area);
    }

    private void rightConnector(final Area area) {
        final var length = 2.6 * this.unit;
        rows(new Area(area.x() - length, area.y() + 0.03 * area.height(), length, 0.94 * area.height()),
                RIGHT_CONTACTS, CONTACT);
        connector(area);
    }

    private void connector(final Area area) {
        fillRounded(area, 0.6, CONNECTOR);
        this.graphics.setLineWidth(1);
        strokeRounded(area, 0.6, CONNECTOR_EDGE);
    }

    private void electrolytic(final Area area) {
        fillOval(area, ELECTROLYTIC_SLEEVE);
        fillOval(area.part(0.13, 0.13, 0.74, 0.74), ELECTROLYTIC_RIM);
        fillOval(area.part(0.17, 0.17, 0.66, 0.66), ELECTROLYTIC_TOP);
    }

    private void resistor(final Area area, final Kind kind) {
        fillRounded(area, 1, RESISTOR);
        for (var index = 0; index < RESISTOR_BANDS.length; index++) {
            final var position = 0.18 + 0.2 * index;
            final var band = kind == Kind.RESISTOR ? area.part(position, 0, 0.08, 1) : area.part(0, position, 1, 0.08);
            fillRect(band, RESISTOR_BANDS[index]);
        }
    }

    // From the bottom up: the base plate, the fins standing on it and the regulator lying on the plate
    private void heatSink(final Area area) {
        final var u = this.unit;
        final var plate = area.part(0, 0.3, 1, 0.4);
        fillRect(plate.moved(0.2 * u, 0.5 * u), black(0.5));
        fillRect(plate, PLATE);
        fins(area);
        regulator(area.part(0.1, 0.18, 0.8, 0.64));
    }

    // Each fin with its side face in the shade
    private void fins(final Area area) {
        final var u = this.unit;
        final var pitch = 2.3 * u;
        final var thickness = 1.3 * u;
        for (var position = 0.0; position < area.width(); position += pitch) {
            final var width = Math.min(thickness, area.width() - position);
            final var left = area.x() + position;
            fillRect(new Area(left + 0.3 * u, area.y() + 0.7 * u, width, area.height() - 0.2 * u), black(0.55));
            fillRect(new Area(left, area.y(), width, area.height()), FIN);
        }
    }

    // It throws its own shadow onto the fins
    private void regulator(final Area area) {
        final var g = this.graphics;
        final var u = this.unit;
        final var corner = 0.9 * area.height() / u;
        g.save();
        g.setEffect(new GaussianBlur(1.6 * u));
        fillRounded(area.moved(0.6 * u, 1.0 * u), corner, black(0.6));
        g.restore();
        fillRounded(area.moved(0.15 * u, 0.4 * u), corner, black(0.5));
        fillRounded(area, corner, REGULATOR);
        fillCircle(area.centerX(), area.centerY(), 0.36 * area.height(), REGULATOR_RING);
        fillCircle(area.centerX(), area.centerY(), 0.32 * area.height(), REGULATOR_TOP);
        fillRounded(area, corner, REGULATOR_LIGHT);
    }

    // Bars side by side, each as high as the area
    private void columns(final Area area, final Stripes stripes, final Paint paint) {
        for (var position = stripes.offset() * this.unit; position < area.width();
                position += stripes.pitch() * this.unit) {
            final var width = Math.min(stripes.thickness() * this.unit, area.width() - position);
            fillRect(new Area(area.x() + position, area.y(), width, area.height()), paint);
        }
    }

    // Bars one below the other, each as wide as the area
    private void rows(final Area area, final Stripes stripes, final Paint paint) {
        for (var position = stripes.offset() * this.unit; position < area.height();
                position += stripes.pitch() * this.unit) {
            final var height = Math.min(stripes.thickness() * this.unit, area.height() - position);
            fillRect(new Area(area.x(), area.y() + position, area.width(), height), paint);
        }
    }

    private void label(final String text, final Area area, final double size, final Color color, final double angle) {
        if (text.isEmpty()) {
            return;
        }
        final var g = this.graphics;
        g.save();
        g.translate(area.centerX(), area.centerY());
        g.rotate(angle);
        g.setFill(color);
        g.setFont(Font.font("System", FontWeight.BOLD, size * this.unit));
        g.setTextAlign(TextAlignment.CENTER);
        g.setTextBaseline(VPos.CENTER);
        g.fillText(text, 0, 0);
        g.restore();
    }

    private void fillRect(final Area area, final Paint paint) {
        this.graphics.setFill(paint);
        this.graphics.fillRect(area.x(), area.y(), area.width(), area.height());
    }

    // The corner is the diameter of its rounding in units
    private void fillRounded(final Area area, final double corner, final Paint paint) {
        final var arc = corner * this.unit;
        this.graphics.setFill(paint);
        this.graphics.fillRoundRect(area.x(), area.y(), area.width(), area.height(), arc, arc);
    }

    private void strokeRounded(final Area area, final double corner, final Paint paint) {
        final var arc = corner * this.unit;
        this.graphics.setStroke(paint);
        this.graphics.strokeRoundRect(area.x(), area.y(), area.width(), area.height(), arc, arc);
    }

    private void fillOval(final Area area, final Paint paint) {
        this.graphics.setFill(paint);
        this.graphics.fillOval(area.x(), area.y(), area.width(), area.height());
    }

    private void fillCircle(final double centerX, final double centerY, final double radius, final Paint paint) {
        fillOval(new Area(centerX - radius, centerY - radius, 2 * radius, 2 * radius), paint);
    }

    private static Color black(final double opacity) {
        return Color.rgb(0, 0, 0, opacity);
    }

    private static Color white(final double opacity) {
        return Color.rgb(255, 255, 255, opacity);
    }

    private static Stop stop(final double offset, final String color) {
        return new Stop(offset, Color.web(color));
    }

    private static Paint vertical(final Stop... stops) {
        return new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE, stops);
    }

    private static Paint horizontal(final Stop... stops) {
        return new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE, stops);
    }

    private static Paint diagonal(final Stop... stops) {
        return new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE, stops);
    }

    // A spot that fades out towards its edge; the centre and the radius are fractions of the area
    private static Paint glow(final double centerX, final double centerY, final double radius, final Color color) {
        return new RadialGradient(0, 0, centerX, centerY, radius, true, CycleMethod.NO_CYCLE, new Stop(0, color),
                new Stop(1, Color.TRANSPARENT));
    }
}
