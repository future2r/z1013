package name.ulbricht.z1013;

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

/// The main board of the Z1013, drawn after its assembly plan. The parts are decoration: they
/// show no activity, and the tracks are bundles, not the real routing.
///
/// Coordinates are pixels of the assembly plan, where the board reaches from (570, 10) to
/// (1545, 915); sizes such as pin pitches are in hundredths of the board width.
final class Board {

    /// Width of the board in the units of the assembly plan.
    static final double PLAN_WIDTH = 975;

    /// Height of the board in the units of the assembly plan.
    static final double PLAN_HEIGHT = 905;

    /// The reset key in the units of the assembly plan: left, top, right, bottom. The work surface
    /// puts the real key there; the drawing leaves it out.
    static final double[] RESET = {614 - 570, 780 - 10, 712 - 570, 876 - 10};

    private static final double LEFT = 570;
    private static final double TOP = 10;
    private static final double PERCENT = 100;

    private enum Kind {
        DIP, DIP_VERTICAL, CERAMIC, CAN, BLACK, DIN, CONNECTOR_LEFT, CONNECTOR_RIGHT, HEAT_SINK, ELECTROLYTIC,
        AXIAL, AXIAL_VERTICAL, BIG, DISC, RESISTOR, RESISTOR_VERTICAL, QUARTZ, TAPE, TRACES_VERTICAL,
        TRACES_HORIZONTAL
    }

    private record Part(Kind kind, double left, double top, double right, double bottom, String label) {
    }

    private static final Part[] PARTS = {
        // tracks first, so that the parts lie on top of them
        part(Kind.TRACES_VERTICAL, 795, 130, 835, 900), part(Kind.TRACES_VERTICAL, 925, 410, 960, 900),
        part(Kind.TRACES_VERTICAL, 1045, 140, 1090, 560), part(Kind.TRACES_VERTICAL, 1180, 40, 1222, 420),
        part(Kind.TRACES_VERTICAL, 1310, 40, 1350, 420), part(Kind.TRACES_VERTICAL, 625, 380, 695, 900),
        part(Kind.TRACES_VERTICAL, 1100, 560, 1130, 900), part(Kind.TRACES_VERTICAL, 1440, 560, 1490, 900),
        part(Kind.TRACES_HORIZONTAL, 640, 405, 1290, 425), part(Kind.TRACES_HORIZONTAL, 960, 870, 1300, 900),
        part(Kind.TRACES_HORIZONTAL, 830, 515, 1000, 560),
        // video and timing
        part(Kind.CAN, 590, 30, 805, 225), part(Kind.BLACK, 570, 82, 596, 140),
        dip(818, 80, 952, 128, "U2616 D45"), dip(975, 108, 1050, 148, "К555ЛА9"),
        dip(975, 172, 1050, 210, "U214D30"), dip(955, 237, 1035, 275, "U214D30"), dip(818, 237, 940, 275, "КР580ВА86"),
        dip(838, 302, 918, 340, "SN74LS257AN"), dip(838, 362, 918, 400, "SN74LS257AN"),
        dip(960, 300, 1040, 340, "SN74LS257AN"), dip(960, 360, 1040, 400, "SN74LS257AN"),
        dip(1100, 45, 1180, 85, "К155ИР1"), dip(1100, 108, 1180, 148, "К155ИР1"), dip(1100, 172, 1180, 212, "74LS74A"),
        dip(1100, 237, 1180, 277, "К555ЛА3"), dip(1088, 300, 1168, 340, "SN74LS257AN"),
        dip(1088, 360, 1168, 400, "74LS74A"),
        dip(1228, 45, 1308, 85, "74LS 04"), dip(1228, 108, 1308, 148, "74LS 93"), dip(1228, 172, 1308, 212, "DL020D"),
        dip(1228, 237, 1308, 277, "DL010D"), dip(1228, 300, 1308, 340, "К555ЛА3"),
        dip(1228, 360, 1308, 400, "DL010D"),
        dip(1355, 45, 1435, 85, "74LS 04"), dip(1355, 108, 1435, 148, "74LS 93"), dip(1355, 172, 1435, 212, "74LS 93"),
        dip(1355, 237, 1435, 277, "74LS 93"),
        part(Kind.QUARTZ, 1455, 40, 1500, 95), part(Kind.TAPE, 1500, 10, 1540, 240),
        // tape and keyboard side
        part(Kind.DIN, 570, 262, 632, 350), part(Kind.RESISTOR_VERTICAL, 612, 265, 620, 330),
        part(Kind.RESISTOR_VERTICAL, 630, 270, 638, 335), part(Kind.BLACK, 660, 268, 690, 290),
        part(Kind.RESISTOR_VERTICAL, 700, 270, 706, 310), part(Kind.RESISTOR_VERTICAL, 712, 270, 718, 310),
        part(Kind.RESISTOR_VERTICAL, 724, 270, 730, 310), part(Kind.RESISTOR_VERTICAL, 736, 270, 742, 310),
        dip(703, 360, 785, 400, "D175D"), dip(703, 420, 785, 460, "SN7442AN"),
        part(Kind.RESISTOR, 712, 472, 752, 479), part(Kind.RESISTOR, 712, 484, 752, 491),
        part(Kind.RESISTOR, 712, 496, 752, 503), part(Kind.RESISTOR, 712, 508, 752, 515),
        new Part(Kind.DIP_VERTICAL, 700, 540, 775, 742, "UB855D"),
        part(Kind.CONNECTOR_LEFT, 570, 520, 610, 690), part(Kind.CONNECTOR_LEFT, 570, 725, 610, 860),
        part(Kind.RESISTOR_VERTICAL, 735, 785, 741, 825), part(Kind.RESISTOR_VERTICAL, 748, 790, 754, 830),
        part(Kind.DISC, 680, 760, 712, 782),
        // memory
        ceramic(838, 425, 918, 463), ceramic(838, 478, 918, 516), ceramic(838, 567, 918, 605),
        ceramic(838, 620, 918, 658), ceramic(838, 673, 918, 711), ceramic(838, 722, 918, 760),
        ceramic(838, 775, 918, 813), ceramic(838, 830, 918, 868),
        part(Kind.DISC, 912, 410, 942, 428), part(Kind.DISC, 912, 462, 942, 480), part(Kind.DISC, 912, 550, 942, 568),
        part(Kind.DISC, 912, 606, 942, 624), part(Kind.DISC, 912, 658, 942, 676), part(Kind.DISC, 912, 708, 942, 726),
        part(Kind.DISC, 912, 760, 942, 778), part(Kind.DISC, 912, 815, 942, 833),
        part(Kind.ELECTROLYTIC, 842, 522, 882, 560), part(Kind.ELECTROLYTIC, 882, 522, 922, 560),
        part(Kind.AXIAL_VERTICAL, 948, 585, 962, 640),
        // logic, ROM and CPU
        dip(1005, 570, 1092, 610, "SN7442AN"), dip(1015, 635, 1092, 670, "К555ЛА3"),
        dip(1015, 695, 1092, 735, "DL020D"), dip(1015, 760, 1092, 800, "74LS 04"),
        dip(1005, 820, 1092, 860, "SN7442AN"),
        new Part(Kind.DIP_VERTICAL, 1130, 722, 1195, 862, "U2632 DC45"),
        new Part(Kind.DIP_VERTICAL, 1222, 700, 1298, 872, "UB880D"),
        part(Kind.AXIAL, 945, 862, 1010, 880),
        part(Kind.BLACK, 1080, 470, 1100, 490), part(Kind.BLACK, 1080, 500, 1100, 520),
        part(Kind.BLACK, 1095, 535, 1125, 548),
        // power supply and bus; the pins of the bus connector lie under the heat sink, so it comes first
        part(Kind.CONNECTOR_RIGHT, 1495, 520, 1545, 905),
        part(Kind.ELECTROLYTIC, 1168, 420, 1205, 460), part(Kind.ELECTROLYTIC, 1168, 475, 1205, 515),
        part(Kind.ELECTROLYTIC, 1385, 280, 1420, 318),
        part(Kind.RESISTOR_VERTICAL, 1330, 325, 1338, 365), part(Kind.RESISTOR_VERTICAL, 1350, 325, 1358, 365),
        part(Kind.RESISTOR_VERTICAL, 1370, 325, 1378, 365), part(Kind.AXIAL, 1395, 345, 1440, 360),
        part(Kind.HEAT_SINK, 1290, 400, 1485, 560), part(Kind.DISC, 1360, 380, 1395, 400),
        part(Kind.AXIAL, 1190, 572, 1335, 615), part(Kind.BIG, 1385, 568, 1445, 738),
        part(Kind.RESISTOR_VERTICAL, 1310, 670, 1318, 715), part(Kind.RESISTOR_VERTICAL, 1325, 670, 1333, 715),
        part(Kind.RESISTOR_VERTICAL, 1340, 670, 1348, 715), part(Kind.RESISTOR_VERTICAL, 1355, 670, 1363, 715),
        dip(1310, 778, 1440, 814, "КР580ВА86"),
        part(Kind.RESISTOR_VERTICAL, 1315, 828, 1322, 878), part(Kind.RESISTOR_VERTICAL, 1330, 828, 1337, 878),
        part(Kind.RESISTOR_VERTICAL, 1345, 828, 1352, 878), part(Kind.RESISTOR_VERTICAL, 1360, 828, 1367, 878),
        part(Kind.RESISTOR_VERTICAL, 1375, 828, 1382, 878), part(Kind.RESISTOR_VERTICAL, 1390, 828, 1397, 878),
        part(Kind.RESISTOR_VERTICAL, 1405, 828, 1412, 878), part(Kind.RESISTOR_VERTICAL, 1420, 828, 1427, 878),
    };

    private static final Color BASE = Color.web("#d6cd9e");
    private static final Color EDGE = Color.web("#a99f6c");
    private static final Color PIN = Color.web("#c9cdd1");
    private static final Color TRACE = Color.web("#c4c2b0");
    private static final Color LABEL = Color.web("#cfcfcf");

    private final GraphicsContext graphics;
    // One hundredth of the board width in pixels, and the scale from plan units to pixels
    private final double unit;
    private final double scale;

    private Board(final GraphicsContext graphics, final double width) {
        this.graphics = graphics;
        this.unit = width / PERCENT;
        this.scale = width / PLAN_WIDTH;
    }

    /// Draws the board with its top left corner at (0, 0).
    ///
    /// @param graphics where to draw
    /// @param width the width in pixels; the height follows from the proportions 975 : 905
    static void draw(final GraphicsContext graphics, final double width) {
        new Board(graphics, width).draw();
    }

    private static Part part(final Kind kind, final double left, final double top, final double right,
            final double bottom) {
        return new Part(kind, left, top, right, bottom, "");
    }

    private static Part dip(final double left, final double top, final double right, final double bottom,
            final String label) {
        return new Part(Kind.DIP, left, top, right, bottom, label);
    }

    private static Part ceramic(final double left, final double top, final double right, final double bottom) {
        return new Part(Kind.CERAMIC, left, top, right, bottom, "К565РУ3");
    }

    private void draw() {
        final var g = this.graphics;
        final var width = PLAN_WIDTH * this.scale;
        final var height = PLAN_HEIGHT * this.scale;
        final var radius = 1.2 * this.unit;
        g.setFill(BASE);
        g.fillRoundRect(0, 0, width, height, radius, radius);
        g.setFill(new RadialGradient(0, 0, 0.3, 0.2, 0.6, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(255, 255, 235, 0.35)), new Stop(1, Color.TRANSPARENT)));
        g.fillRoundRect(0, 0, width, height, radius, radius);
        g.setFill(new RadialGradient(0, 0, 0.7, 0.6, 0.45, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(120, 140, 110, 0.18)), new Stop(1, Color.TRANSPARENT)));
        g.fillRoundRect(0, 0, width, height, radius, radius);
        g.setStroke(EDGE);
        g.setLineWidth(1);
        g.strokeRoundRect(0.5, 0.5, width - 1, height - 1, radius, radius);
        for (final var part : PARTS) {
            final var x = (part.left() - LEFT) * this.scale;
            final var y = (part.top() - TOP) * this.scale;
            final var w = (part.right() - part.left()) * this.scale;
            final var h = (part.bottom() - part.top()) * this.scale;
            final var lift = lift(part.kind()) * this.unit;
            final var body = body(part.kind(), x, y, w, h);
            final var round = part.kind() == Kind.ELECTROLYTIC || part.kind() == Kind.DISC;
            // The heat sink is built of layers and shades them itself; it only throws the soft shadow
            final var layered = part.kind() == Kind.HEAT_SINK;
            if (lift > 0) {
                g.save();
                shadow(body, lift, round, !layered);
                g.restore();
            }
            g.save();
            drawPart(part, x, y, w, h);
            g.restore();
            if (lift > 0 && !layered) {
                g.save();
                light(body, round);
                g.restore();
            }
        }
    }

    // How high a part stands above the board, in hundredths of the board width; flat parts give 0
    private static double lift(final Kind kind) {
        return switch (kind) {
            case DIP, DIP_VERTICAL, CERAMIC -> 0.5;
            case CAN, DIN -> 1.0;
            case BLACK, DISC -> 0.4;
            case CONNECTOR_LEFT, CONNECTOR_RIGHT, QUARTZ -> 0.8;
            case HEAT_SINK -> 1.8;
            case ELECTROLYTIC, BIG -> 1.4;
            case AXIAL, AXIAL_VERTICAL -> 0.6;
            case RESISTOR, RESISTOR_VERTICAL -> 0.3;
            default -> 0;
        };
    }

    // The raised body of a part, without its pins: left, top, width, height
    private static double[] body(final Kind kind, final double x, final double y, final double w, final double h) {
        return switch (kind) {
            case DIP, CERAMIC -> new double[] {x, y + 0.2 * h, w, 0.6 * h};
            case DIP_VERTICAL -> new double[] {x + 0.18 * w, y, 0.64 * w, h};
            default -> new double[] {x, y, w, h};
        };
    }

    // The light falls from the top left: a soft shadow to the bottom right and, with side, a dark side face below
    private void shadow(final double[] body, final double lift, final boolean round, final boolean side) {
        final var g = this.graphics;
        g.setEffect(new GaussianBlur(2 * lift));
        g.setFill(Color.rgb(40, 30, 10, 0.45));
        fill(body, 0.7 * lift, 1.1 * lift, 0.3 * lift, round);
        g.setEffect(null);
        if (side) {
            g.setFill(Color.rgb(0, 0, 0, 0.55));
            fill(body, 0.15 * lift, 0.45 * lift, 0, round);
        }
    }

    // A highlight on the lit top left and a darker bottom right across the top face
    private void light(final double[] body, final boolean round) {
        final var g = this.graphics;
        g.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(255, 255, 255, 0.22)),
                new Stop(0.45, Color.TRANSPARENT), new Stop(1, Color.rgb(0, 0, 0, 0.22))));
        fill(body, 0, 0, 0, round);
        g.setStroke(Color.rgb(255, 255, 255, 0.18));
        g.setLineWidth(1);
        if (round) {
            g.strokeArc(body[0] + 0.5, body[1] + 0.5, body[2] - 1, body[3] - 1, 45, 180, ArcType.OPEN);
        } else {
            g.strokeLine(body[0] + 1, body[1] + 0.5, body[0] + body[2] - 1, body[1] + 0.5);
            g.strokeLine(body[0] + 0.5, body[1] + 1, body[0] + 0.5, body[1] + body[3] - 1);
        }
    }

    private void fill(final double[] body, final double dx, final double dy, final double grow, final boolean round) {
        final var g = this.graphics;
        final var x = body[0] + dx - grow;
        final var y = body[1] + dy - grow;
        final var w = body[2] + 2 * grow;
        final var h = body[3] + 2 * grow;
        if (round) {
            g.fillOval(x, y, w, h);
        } else {
            g.fillRoundRect(x, y, w, h, 0.8 * this.unit, 0.8 * this.unit);
        }
    }

    private void drawPart(final Part part, final double x, final double y, final double w, final double h) {
        final var g = this.graphics;
        final var u = this.unit;
        switch (part.kind()) {
            case DIP -> {
                stripes(x, y, w, h, 0.45 * u, 1.18 * u, 0.36 * u, true, PIN);
                chip(x, y + 0.2 * h, w, 0.6 * h, part.label(), 1.05 * u, false);
            }
            case DIP_VERTICAL -> {
                stripes(x, y, w, h, 0.45 * u, 1.18 * u, 0.36 * u, false, PIN);
                chip(x + 0.18 * w, y, 0.64 * w, h, part.label(), 1.3 * u, true);
            }
            case CERAMIC -> {
                stripes(x, y, w, h, 0.45 * u, 1.18 * u, 0.36 * u, true, PIN);
                final var top = y + 0.2 * h;
                final var height = 0.6 * h;
                g.setFill(Color.web("#d6a59b"));
                g.fillRoundRect(x, top, w, height, 0.5 * u, 0.5 * u);
                g.setFill(vertical(Color.web("#d9b25f"), Color.web("#b98f3e")));
                g.fillRect(x + 0.24 * w, top + 0.19 * height, 0.52 * w, 0.62 * height);
                label(part.label(), x + w / 2, top + height / 2, 0.8 * u, Color.web("#3b2a1a"), false);
            }
            case CAN -> {
                final var r = 0.8 * u;
                g.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE, new Stop(0, Color.web("#e4e6e8")),
                        new Stop(0.55, Color.web("#a5aaaf")), new Stop(1, Color.web("#c9ccd0"))));
                g.fillRoundRect(x, y, w, h, r, r);
                g.setFill(Color.web("#34373a"));
                g.fillOval(x + 0.22 * w - 1.6 * u, y + 0.66 * h - 1.6 * u, 3.2 * u, 3.2 * u);
                g.fillOval(x + 0.78 * w - 1.3 * u, y + 0.26 * h - 1.3 * u, 2.6 * u, 2.6 * u);
                g.setStroke(Color.rgb(255, 255, 255, 0.25));
                g.setLineWidth(0.5 * u);
                g.strokeRoundRect(x + 0.25 * u, y + 0.25 * u, w - 0.5 * u, h - 0.5 * u, r, r);
                g.setStroke(Color.web("#7e8388"));
                g.setLineWidth(1);
                g.strokeRoundRect(x, y, w, h, r, r);
            }
            case BLACK -> {
                g.setFill(Color.web("#151515"));
                g.fillRoundRect(x, y, w, h, 1.2 * u, 1.2 * u);
            }
            case DIN -> {
                g.setFill(Color.web("#121212"));
                g.fillRoundRect(x, y, w, h, 2 * u, 2 * u);
                g.fillOval(x + 0.3 * w, y, 0.7 * w, h);
                g.setFill(Color.web("#3a3a3a"));
                final var r = 0.3 * Math.min(w, h);
                g.fillOval(x + 0.62 * w - r, y + 0.5 * h - r, 2 * r, 2 * r);
            }
            case CONNECTOR_LEFT -> {
                stripes(x + w, y + 0.12 * h, 2.2 * u, 0.76 * h, 0.4 * u, 0.95 * u, 0, false, Color.web("#b7bbbf"));
                connector(x, y, w, h);
            }
            case CONNECTOR_RIGHT -> {
                stripes(x - 2.6 * u, y + 0.03 * h, 2.6 * u, 0.94 * h, 0.35 * u, 0.7 * u, 0, false,
                        Color.web("#b7bbbf"));
                connector(x, y, w, h);
            }
            case HEAT_SINK -> heatSink(x, y, w, h);
            case ELECTROLYTIC -> {
                g.setFill(Color.web("#1c1c1c"));
                g.fillOval(x, y, w, h);
                g.setFill(Color.web("#9a9ca0"));
                g.fillOval(x + 0.13 * w, y + 0.13 * h, 0.74 * w, 0.74 * h);
                g.setFill(Color.web("#dcdde0"));
                g.fillOval(x + 0.17 * w, y + 0.17 * h, 0.66 * w, 0.66 * h);
            }
            case AXIAL, AXIAL_VERTICAL -> {
                final var colors = new Stop[] {new Stop(0, Color.web("#7ccbe6")), new Stop(0.6, Color.web("#2a7ea6")),
                    new Stop(1, Color.web("#1d5f80"))};
                g.setFill(part.kind() == Kind.AXIAL ? new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE, colors)
                        : new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE, colors));
                g.fillRoundRect(x, y, w, h, 2.4 * u, 2.4 * u);
            }
            case BIG -> {
                g.setFill(new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE, new Stop(0, Color.web("#1d6878")),
                        new Stop(0.4, Color.web("#52b4c4")), new Stop(1, Color.web("#1d6878"))));
                g.fillRoundRect(x, y, w, h, 2.8 * u, 2.8 * u);
            }
            case DISC -> {
                g.setFill(new RadialGradient(0, 0, 0.4, 0.35, 0.72, true, CycleMethod.NO_CYCLE,
                        new Stop(0, Color.web("#f3b468")), new Stop(1, Color.web("#d6882c"))));
                g.fillOval(x, y, w, h);
            }
            case RESISTOR, RESISTOR_VERTICAL -> resistor(x, y, w, h, part.kind() == Kind.RESISTOR);
            case QUARTZ -> {
                g.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE, new Stop(0, Color.web("#eceef0")),
                        new Stop(1, Color.web("#a9aeb3"))));
                g.fillRoundRect(x, y, w, h, u, u);
                g.setStroke(Color.web("#8a8f94"));
                g.strokeRoundRect(x, y, w, h, u, u);
            }
            case TAPE -> {
                g.setFill(Color.web("#efe7c6", 0.85));
                g.fillRect(x, y, w, h);
            }
            case TRACES_VERTICAL -> {
                g.setGlobalAlpha(0.85);
                stripes(x, y, w, h, 0.2 * u, 0.95 * u, 0, true, TRACE);
            }
            default -> {
                g.setGlobalAlpha(0.7);
                stripes(x, y, w, h, 0.2 * u, 0.95 * u, 0, false, TRACE);
            }
        }
    }

    // From the bottom up: the base plate, the fins standing on it, each with its side face in the
    // shade, and the regulator lying on the plate, which throws its own shadow onto the fins
    private void heatSink(final double x, final double y, final double w, final double h) {
        final var g = this.graphics;
        final var u = this.unit;
        final var plateTop = y + 0.3 * h;
        final var plateHeight = 0.4 * h;
        g.setFill(Color.rgb(0, 0, 0, 0.5));
        g.fillRect(x + 0.2 * u, plateTop + 0.5 * u, w, plateHeight);
        g.setFill(vertical(Color.web("#6a4c3c"), Color.web("#4a3428")));
        g.fillRect(x, plateTop, w, plateHeight);
        final var pitch = 2.3 * u;
        final var thickness = 1.3 * u;
        for (var position = 0.0; position < w; position += pitch) {
            final var fin = Math.min(thickness, w - position);
            g.setFill(Color.rgb(0, 0, 0, 0.55));
            g.fillRect(x + position + 0.3 * u, y + 0.7 * u, fin, h - 0.2 * u);
            g.setFill(new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE, new Stop(0, Color.web("#7a5a48")),
                    new Stop(0.35, Color.web("#4e3729")), new Stop(1, Color.web("#35251c"))));
            g.fillRect(x + position, y, fin, h);
        }
        final var left = x + 0.1 * w;
        final var top = y + 0.18 * h;
        final var width = 0.8 * w;
        final var height = 0.64 * h;
        final var arc = 0.9 * height;
        g.save();
        g.setEffect(new GaussianBlur(1.6 * u));
        g.setFill(Color.rgb(0, 0, 0, 0.6));
        g.fillRoundRect(left + 0.6 * u, top + 1.0 * u, width, height, arc, arc);
        g.restore();
        g.setFill(Color.rgb(0, 0, 0, 0.5));
        g.fillRoundRect(left + 0.15 * u, top + 0.4 * u, width, height, arc, arc);
        g.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE, new Stop(0, Color.web("#d2c9b0")),
                new Stop(1, Color.web("#8a826d"))));
        g.fillRoundRect(left, top, width, height, arc, arc);
        g.setFill(Color.web("#8f8a78"));
        final var ring = 0.36 * height;
        g.fillOval(left + width / 2 - ring, top + height / 2 - ring, 2 * ring, 2 * ring);
        g.setFill(Color.web("#ddd6c0"));
        final var disc = 0.32 * height;
        g.fillOval(left + width / 2 - disc, top + height / 2 - disc, 2 * disc, 2 * disc);
        g.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE, new Stop(0, Color.rgb(255, 255, 255, 0.2)),
                new Stop(0.45, Color.TRANSPARENT), new Stop(1, Color.rgb(0, 0, 0, 0.2))));
        g.fillRoundRect(left, top, width, height, arc, arc);
    }

    // Parallel bars: across the width (columns) or down the height (rows), clipped to the area
    private void stripes(final double x, final double y, final double w, final double h, final double thickness,
            final double pitch, final double offset, final boolean columns, final Paint paint) {
        final var g = this.graphics;
        g.setFill(paint);
        final var length = columns ? w : h;
        for (var position = offset; position < length; position += pitch) {
            final var size = Math.min(thickness, length - position);
            if (columns) {
                g.fillRect(x + position, y, size, h);
            } else {
                g.fillRect(x, y + position, w, size);
            }
        }
    }

    private void chip(final double x, final double y, final double w, final double h, final String text,
            final double size, final boolean vertical) {
        final var g = this.graphics;
        g.setFill(vertical(Color.web("#2b2b2b"), Color.web("#151515")));
        g.fillRoundRect(x, y, w, h, 0.5 * this.unit, 0.5 * this.unit);
        label(text, x + w / 2, y + h / 2, size, LABEL, vertical);
    }

    private void connector(final double x, final double y, final double w, final double h) {
        final var g = this.graphics;
        g.setFill(Color.web("#cacac5"));
        g.fillRoundRect(x, y, w, h, 0.6 * this.unit, 0.6 * this.unit);
        g.setStroke(Color.web("#9b9b96"));
        g.setLineWidth(1);
        g.strokeRoundRect(x, y, w, h, 0.6 * this.unit, 0.6 * this.unit);
    }

    // Light blue body with brown, black and red bands
    private void resistor(final double x, final double y, final double w, final double h, final boolean horizontal) {
        final var g = this.graphics;
        g.setFill(Color.web("#9cc4dc"));
        g.fillRoundRect(x, y, w, h, this.unit, this.unit);
        final double[] bands = {0.18, 0.38, 0.58};
        final Color[] colors = {Color.web("#6b3f26"), Color.web("#222222"), Color.web("#c43a2f")};
        for (var index = 0; index < bands.length; index++) {
            g.setFill(colors[index]);
            if (horizontal) {
                g.fillRect(x + bands[index] * w, y, 0.08 * w, h);
            } else {
                g.fillRect(x, y + bands[index] * h, w, 0.08 * h);
            }
        }
    }

    // Vertical text reads from bottom to top, as printed on the upright packages
    private void label(final String text, final double centerX, final double centerY, final double size,
            final Color color, final boolean vertical) {
        if (text.isEmpty()) {
            return;
        }
        final var g = this.graphics;
        g.save();
        g.translate(centerX, centerY);
        if (vertical) {
            g.rotate(-90);
        }
        g.setFill(color);
        g.setFont(Font.font("System", FontWeight.BOLD, size));
        g.setTextAlign(TextAlignment.CENTER);
        g.setTextBaseline(VPos.CENTER);
        g.fillText(text, 0, 0);
        g.restore();
    }

    private static LinearGradient vertical(final Color top, final Color bottom) {
        return new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE, new Stop(0, top), new Stop(1, bottom));
    }
}
