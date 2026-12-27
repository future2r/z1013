package name.ulbricht.z1013.surface;

import java.util.List;

import name.ulbricht.z1013.surface.BoardPart.Kind;

/// Where the parts of the main board are, after its assembly plan.
///
/// Coordinates are pixels of the assembly plan, where the board reaches from (570, 10) to (1545, 915).
/// Each part gives its left, top, right and bottom edge there; its area counts from the corner of the board.
final class BoardPlan {

    /// Width of the board.
    static final double WIDTH = 975;

    /// Height of the board.
    static final double HEIGHT = 905;

    private static final double LEFT = 570;
    private static final double TOP = 10;

    /// The reset key. The work surface puts the real key there; the drawing leaves it out.
    static final Area RESET = area(614, 780, 712, 876);

    /// The parts, from the lowest to the topmost.
    static final List<BoardPart> PARTS = List.of(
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
            dip(975, 172, 1050, 210, "U214D30"), dip(955, 237, 1035, 275, "U214D30"),
            dip(818, 237, 940, 275, "КР580ВА86"),
            dip(838, 302, 918, 340, "SN74LS257AN"), dip(838, 362, 918, 400, "SN74LS257AN"),
            dip(960, 300, 1040, 340, "SN74LS257AN"), dip(960, 360, 1040, 400, "SN74LS257AN"),
            dip(1100, 45, 1180, 85, "К155ИР1"), dip(1100, 108, 1180, 148, "К155ИР1"),
            dip(1100, 172, 1180, 212, "74LS74A"),
            dip(1100, 237, 1180, 277, "К555ЛА3"), dip(1088, 300, 1168, 340, "SN74LS257AN"),
            dip(1088, 360, 1168, 400, "74LS74A"),
            dip(1228, 45, 1308, 85, "74LS 04"), dip(1228, 108, 1308, 148, "74LS 93"),
            dip(1228, 172, 1308, 212, "DL020D"),
            dip(1228, 237, 1308, 277, "DL010D"), dip(1228, 300, 1308, 340, "К555ЛА3"),
            dip(1228, 360, 1308, 400, "DL010D"),
            dip(1355, 45, 1435, 85, "74LS 04"), dip(1355, 108, 1435, 148, "74LS 93"),
            dip(1355, 172, 1435, 212, "74LS 93"),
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
            dipVertical(700, 540, 775, 742, "UB855D"),
            part(Kind.CONNECTOR_LEFT, 570, 520, 610, 690), part(Kind.CONNECTOR_LEFT, 570, 725, 610, 860),
            part(Kind.RESISTOR_VERTICAL, 735, 785, 741, 825), part(Kind.RESISTOR_VERTICAL, 748, 790, 754, 830),
            part(Kind.DISC, 680, 760, 712, 782),
            // memory
            ceramic(838, 425, 918, 463), ceramic(838, 478, 918, 516), ceramic(838, 567, 918, 605),
            ceramic(838, 620, 918, 658), ceramic(838, 673, 918, 711), ceramic(838, 722, 918, 760),
            ceramic(838, 775, 918, 813), ceramic(838, 830, 918, 868),
            part(Kind.DISC, 912, 410, 942, 428), part(Kind.DISC, 912, 462, 942, 480),
            part(Kind.DISC, 912, 550, 942, 568),
            part(Kind.DISC, 912, 606, 942, 624), part(Kind.DISC, 912, 658, 942, 676),
            part(Kind.DISC, 912, 708, 942, 726),
            part(Kind.DISC, 912, 760, 942, 778), part(Kind.DISC, 912, 815, 942, 833),
            part(Kind.ELECTROLYTIC, 842, 522, 882, 560), part(Kind.ELECTROLYTIC, 882, 522, 922, 560),
            part(Kind.AXIAL_VERTICAL, 948, 585, 962, 640),
            // logic, ROM and CPU
            dip(1005, 570, 1092, 610, "SN7442AN"), dip(1015, 635, 1092, 670, "К555ЛА3"),
            dip(1015, 695, 1092, 735, "DL020D"), dip(1015, 760, 1092, 800, "74LS 04"),
            dip(1005, 820, 1092, 860, "SN7442AN"),
            dipVertical(1130, 722, 1195, 862, "U2632 DC45"),
            dipVertical(1222, 700, 1298, 872, "UB880D"),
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
            part(Kind.RESISTOR_VERTICAL, 1405, 828, 1412, 878), part(Kind.RESISTOR_VERTICAL, 1420, 828, 1427, 878));

    private BoardPlan() {
    }

    private static Area area(final double left, final double top, final double right, final double bottom) {
        return new Area(left - LEFT, top - TOP, right - left, bottom - top);
    }

    private static BoardPart part(final Kind kind, final double left, final double top, final double right,
            final double bottom) {
        return new BoardPart(kind, area(left, top, right, bottom), "");
    }

    private static BoardPart dip(final double left, final double top, final double right, final double bottom,
            final String label) {
        return new BoardPart(Kind.DIP, area(left, top, right, bottom), label);
    }

    private static BoardPart dipVertical(final double left, final double top, final double right, final double bottom,
            final String label) {
        return new BoardPart(Kind.DIP_VERTICAL, area(left, top, right, bottom), label);
    }

    private static BoardPart ceramic(final double left, final double top, final double right, final double bottom) {
        return new BoardPart(Kind.CERAMIC, area(left, top, right, bottom), "К565РУ3");
    }
}
