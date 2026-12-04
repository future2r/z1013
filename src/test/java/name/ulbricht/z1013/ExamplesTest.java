package name.ulbricht.z1013;

import static name.ulbricht.z1013.Computers.ONE_SECOND;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/// The example programs in `examples/`, used the way the README describes it.
final class ExamplesTest {

    private static final Path EXAMPLES = Path.of("examples");
    // The key K: second row, fourth column
    private static final int K = 11;

    private final Z1013 computer = new Z1013(RamSize.SIXTEEN_KB);

    @Test
    void basicIsAMachineCodeProgramAt0100() throws IOException {
        final var basic = Program.read(Files.readAllBytes(EXAMPLES.resolve("machine-code/Basic 3K.z80")));
        assertTrue(basic.machineCode());
        assertEquals(0x0100, basic.start());
        assertEquals(0x0100, basic.run());
    }

    @Test
    void squaresRunsInBasic() throws IOException {
        this.computer.run(ONE_SECOND);
        // Load program: 3K BASIC, started with J 100
        Program.read(Files.readAllBytes(EXAMPLES.resolve("machine-code/Basic 3K.z80"))).load(this.computer);
        type("J 100\r");
        // Tape for L: Squares, loaded by the BASIC command CLOAD, then run
        this.computer.tape().setInput(Files.readAllBytes(EXAMPLES.resolve("basic-3k/Squares.z80")));
        type("CLOAD\r");
        type("RUN\r");
        final var screen = screenText();
        // The last squares: 19 * 19 and 20 * 20
        assertTrue(screen.contains("361") && screen.contains("400"), screen);
    }

    @Test
    void basicInputTakesTypedDigits() throws IOException {
        this.computer.run(ONE_SECOND);
        Program.read(Files.readAllBytes(EXAMPLES.resolve("machine-code/Basic 3K.z80"))).load(this.computer);
        type("J 100\r");
        type("10 INPUT A\r20 PRINT A*2\rRUN\r");
        // INPUT swaps the monitor's key table: digits without a shift key, letters H-W with S1
        type("21\r");
        assertTrue(screenText().contains(" 42"), screenText());
    }

    @Test
    void mazogsDrawsAMazeAndStarts() throws IOException {
        this.computer.run(ONE_SECOND);
        // Load program: Mazogs, started with J 400
        final var mazogs = Program.read(Files.readAllBytes(EXAMPLES.resolve("machine-code/Mazogs.z80")));
        assertTrue(mazogs.machineCode());
        assertEquals(0x0400, mazogs.run());
        mazogs.load(this.computer);
        type("J 400\r");
        assertTrue(screenText().contains("PRESS A KEY TO START"), screenText());
        type(" ");
        final var menu = screenText();
        assertTrue(menu.contains("WHICH GAME ?") && menu.contains("4. MANIAC MOBILE MAZOGS"), menu);
        // Game 1; drawing the maze takes a few seconds
        type("1");
        this.computer.run(ONE_SECOND * 30);
        assertTrue(screenText().contains("MAZE READY - PRESS A KEY"), screenText());
        type(" ");
        // The game asks which way the player sets out
        assertTrue(screenText().contains("WHICH WAY ? PRESS L OR R"), screenText());
        // L sets out; the game checks the distance and shows the situation report, a key goes
        // back to the game
        type("L");
        this.computer.run(ONE_SECOND * 2);
        assertTrue(screenText().contains("PRESS ANY KEY FOR THE GAME"), screenText());
        type(" ");
        this.computer.run(ONE_SECOND * 2);
        // In the game it looks at the keyboard only every 256 ms; a key struck once stays down
        // until it has, so every single stroke of Y brings the report, at whatever moment
        for (var stroke = 0; stroke < 4; stroke++) {
            this.computer.run(ONE_SECOND / 1000 * 37);
            assertFalse(screenText().contains("SITUATION REPORT"), "before stroke " + stroke + "\n" + screenText());
            type("Y");
            this.computer.run(ONE_SECOND * 2);
            assertTrue(screenText().contains("PRESS ANY KEY FOR THE GAME"), "stroke " + stroke + "\n" + screenText());
            type(" ");
            this.computer.run(ONE_SECOND * 2);
        }
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            23 Streichhölzer.z80  | 23STREICHHOELZER | HIER SIND 23 STREICHHOELZER!
            Adressen und Telefon.z80 | ADRESSEN/TELEFON | DATEI NEU ? (J/ENT):
            Balkendiagramm.z80    | BALKENDIAGRAMM   | UEBERSCHRIFT:
            Begriffe raten.z80    | BEGRIFFE RATEN   | DATEI NEU ?(J/ENT):
            Mastermind.z80        | MASTERMIND       | KANN ICH BEGINNEN ? (ENT):
            Mathe Übung.z80       | MATHE-UEBUNG     | SCHWIERIGKEITSGRAD?(1,2,3,4):
            Turm von Hanoi.z80    | TURM VON HANOI   | Transport von Platz:
            Zahlen raten.z80      | ZAHLEN RATEN     | GROESSTE ZAHL:
            """)
    void handbookProgramsRunInBasic(final String file, final String name, final String question) throws IOException {
        this.computer.run(ONE_SECOND);
        Program.read(Files.readAllBytes(EXAMPLES.resolve("machine-code/Basic 3K.z80"))).load(this.computer);
        type("J 100\r");
        this.computer.tape().setInput(Files.readAllBytes(EXAMPLES.resolve("basic-3k").resolve(file)));
        // CLOAD shows the name saved with the program
        type("CLOAD\r");
        assertTrue(screenText().contains(name), screenText());
        type("RUN\r");
        this.computer.run(ONE_SECOND * 5);
        assertTrue(screenText().contains(question), screenText());
    }

    @Test
    void kcBasicRunsAProgram() throws IOException {
        this.computer.run(ONE_SECOND);
        // Load program: KC-BASIC, started with J 300; Enter answers MEMORY SIZE?
        final var basic = Program.read(Files.readAllBytes(EXAMPLES.resolve("machine-code/KC Basic 10K.z80")));
        assertEquals(0x0300, basic.run());
        basic.load(this.computer);
        type("J 300\r");
        assertTrue(screenText().contains("MEMORY SIZE?"), screenText());
        type("\r");
        assertTrue(screenText().contains("BYTES FREE"), screenText());
        type("10 PRINT \"HALLO\",6*7\r");
        type("RUN\r");
        final var screen = screenText();
        assertTrue(screen.contains(">10 PRINT \"HALLO\",6*7") && screen.contains("HALLO         42"), screen);
    }

    @Test
    void kcBasicTakesKeysTypedAtNormalSpeed() throws IOException {
        this.computer.run(ONE_SECOND);
        Program.read(Files.readAllBytes(EXAMPLES.resolve("machine-code/KC Basic 10K.z80"))).load(this.computer);
        type("J 300\r");
        type("\r");
        // It waits about 160 ms after a key before it looks again; the next key waits for that
        type("10 PRINT \"HALLO\"\r");
        assertTrue(screenText().contains(">10 PRINT \"HALLO\""), screenText());
    }

    @Test
    void mondlandungLoadsFromTapeIntoKcBasicAndRuns() throws IOException {
        loadIntoKcBasic("MOND", "Mondlandung.wav");
        type("RUN\r");
        final var title = screenText();
        assertTrue(title.contains("MONDLANDUNG") && title.contains("ROBOTRON"), title);
        type("\r");
        assertTrue(screenText().contains("Wuenschen Sie Instruktionen?"), screenText());
    }

    @Test
    void squaresLoadsFromTapeIntoKcBasicAndRuns() throws IOException {
        loadIntoKcBasic("SQUARES", "Squares.wav");
        type("RUN\r");
        final var screen = screenText();
        // The last squares: 19 * 19 and 20 * 20
        assertTrue(screen.contains(" 19           361") && screen.contains(" 20           400"), screen);
    }

    // Starts KC-BASIC and loads a recording from basic-kc with CLOAD "name", as the README describes
    private void loadIntoKcBasic(final String name, final String file) throws IOException {
        this.computer.run(ONE_SECOND);
        Program.read(Files.readAllBytes(EXAMPLES.resolve("machine-code/KC Basic 10K.z80"))).load(this.computer);
        type("J 300\r");
        type("\r");
        // KC-BASIC loads with routines of its own, so the tape is a recording; Enter at the tone
        type("CLOAD \"" + name + "\"\r");
        type("\r");
        final var cassette = this.computer.cassette();
        cassette.play(Wave.read(Files.readAllBytes(EXAMPLES.resolve("basic-kc").resolve(file))),
                this.computer.cpu().cycles());
        var seconds = 0;
        while (cassette.progress(this.computer.cpu().cycles()) < 1 && seconds++ < 120) {
            this.computer.run(ONE_SECOND);
        }
        this.computer.run(ONE_SECOND);
        assertTrue(screenText().contains("FILE FOUND"), screenText());
    }

    @Test
    void musikmodulPlaysAMelodyAndEnds() throws IOException {
        final var melody = start("Musikmodul", 0x0100);
        // J 100 is for 1 MHz, J 103 for 2 MHz
        type("J 103\r");
        final var cassette = this.computer.cassette();
        cassette.record(this.computer.cpu().cycles());
        var seconds = 0;
        while (prompts() < 2 && seconds++ < 120) {
            this.computer.run(ONE_SECOND);
        }
        assertEquals(2, prompts(), screenText());
        assertTrue(changes(cassette) > 1000, melody.name());
    }

    @Test
    void orgelSoundsWhileAKeyOfTheBottomRowIsDown() throws IOException {
        start("Orgel", 0x0300);
        type("J 300\r");
        final var cassette = this.computer.cassette();
        cassette.record(this.computer.cpu().cycles());
        this.computer.run(ONE_SECOND / 2);
        assertEquals(0, changes(cassette));
        hold(Keyboard.ENTER);
        assertTrue(changes(cassette) > 100);
        // S4 and K end it
        hold(Keyboard.S4, K);
        assertEquals(2, prompts(), screenText());
    }

    @Test
    void sireneSoundsUntilStopped() throws IOException {
        start("Sirene", 0x0380);
        type("J 380\r");
        final var cassette = this.computer.cassette();
        cassette.record(this.computer.cpu().cycles());
        this.computer.run(ONE_SECOND);
        assertTrue(changes(cassette) > 100);
        hold(Keyboard.S4, K);
        assertEquals(2, prompts(), screenText());
    }

    @Test
    void ohneFleissShowsTheTilesAndMovesOne() throws IOException {
        start("Ohne Fleiß kein Preis", 0x0100);
        type("J 100\r");
        final var board = screenText();
        assertTrue(board.contains("OHNE FLEISS-KEIN PREIS") && board.contains("15 14 13"), board);
        assertTrue(board.contains("ZUG-NR: 0000"), board);
        // The left arrow moves the tile right of the free field into it
        type("\b");
        final var moved = screenText();
        assertTrue(moved.contains(". 15    14 13 .") && moved.contains("ZUG-NR: 0001"), moved);
    }

    @Test
    void reassemblerListsTheMonitor() throws IOException {
        start("Reassembler", 0x3600);
        type("J 3600\r");
        assertTrue(screenText().contains("AB   BIS  ORG-ADRESSE:"), screenText());
        // From F000 to F00F, without another origin
        type("F000 F00F 0\r");
        final var listing = screenText();
        // One instruction each time Enter is pressed
        assertTrue(listing.contains("F000 18 0D       JR   F00F"), listing);
    }

    @Test
    void edasAssemblesAndRunsAProgram() throws IOException {
        start("EDAS", 0x2800);
        type("J 2800\r");
        assertTrue(screenText().contains("NEUSTART (J):"), screenText());
        // J clears the text buffer
        type("J");
        // The program of the manual: lines with numbers go into the text buffer
        type("""
                10 START: RST 20H\r20 DB 2\r30 DB 'HALLO'\r40 DB 8DH\r50 LD A,41H\r60 LOOP: RST 20H\r70 DB 0\r\
                80 INC A\r90 CMP 5BH\r100 JRNZ LOOP-#\r110 JMP 2800H\r""");
        type("LIST\r");
        assertTrue(screenText().contains("00060 LOOP:  RST  20H"), screenText());
        // RUN translates it to 0200 and starts it; it ends in EDAS, N keeps the text
        type("RUN\r");
        final var output = screenText();
        assertTrue(output.contains("HALLO") && output.contains("ABCDEFGHIJKLMNOPQRSTUVWXYZ"), output);
        type("N");
        type("ADDR LOOP\r");
        assertTrue(screenText().contains("020AH"), screenText());
        // SAVE writes the name and then the text to tape, LOAD reads both back into an empty buffer
        final var saved = new ByteArrayOutputStream();
        this.computer.tape().setOutput(saved::writeBytes);
        type("SAVE\rHALLO\r");
        type("KILL\r");
        this.computer.tape().setInput(saved.toByteArray());
        type("LOAD\rHALLO\r");
        type("LIST 100\r");
        assertTrue(screenText().contains("00100        JRNZ LOOP-#"), screenText());
    }

    @Test
    void zaehlermodulMeasuresTheTapeInput() throws IOException {
        start("Zählermodul", 0x3C00);
        type("J 3C00\r");
        assertTrue(screenText().contains("Bedienungsanleitung ?"), screenText());
        // A key other than Enter skips the instructions
        type(" ");
        // 1000 Hz: 10 samples high, 10 low at 20,000 samples a second
        final var samples = new byte[20_000 * 5];
        for (var index = 0; index < samples.length; index++) {
            samples[index] = (byte) (index / 10 % 2 == 0 ? 0xC0 : 0x40);
        }
        this.computer.cassette().play(Wave.read(Wave.write(samples, 20_000)), this.computer.cpu().cycles());
        this.computer.run(ONE_SECOND * 4);
        final var matcher = Pattern.compile("FREQUENZ: +(\\d+) Hz").matcher(screenText());
        assertTrue(matcher.find(), screenText());
        // It counts for a second, timed by a loop
        assertEquals(1000, Integer.parseInt(matcher.group(1)), 2);
    }

    @Test
    void theFolderIsFoundNextToTheExecutableOnWindows(@TempDir final Path app) throws IOException {
        final var folder = Files.createDirectories(app.resolve(Examples.FOLDER));
        assertEquals(Optional.of(folder), Examples.directory(app.resolve("Z1013.exe"), app.resolve("elsewhere")));
    }

    @Test
    void theFolderIsFoundInLibOnLinux(@TempDir final Path app) throws IOException {
        final var folder = Files.createDirectories(app.resolve("lib").resolve(Examples.FOLDER));
        assertEquals(Optional.of(folder), Examples.directory(app.resolve("bin").resolve("Z1013"), app));
    }

    @Test
    void theFolderIsFoundInContentsOnMacos(@TempDir final Path app) throws IOException {
        final var contents = app.resolve("Contents");
        final var folder = Files.createDirectories(contents.resolve(Examples.FOLDER));
        assertEquals(Optional.of(folder), Examples.directory(contents.resolve("MacOS").resolve("Z1013"), app));
    }

    @Test
    void fromTheProjectItIsTheProjectsFolder() {
        final var project = Path.of("").toAbsolutePath();
        assertEquals(Optional.of(project.resolve(Examples.FOLDER)), Examples.directory(null, project));
    }

    @Test
    void withoutTheFolderThereIsNone(@TempDir final Path app) {
        assertFalse(Examples.directory(app.resolve("Z1013.exe"), app).isPresent());
    }

    private Program start(final String name, final int run) throws IOException {
        this.computer.run(ONE_SECOND);
        final var program = Program.read(Files.readAllBytes(EXAMPLES.resolve("machine-code/" + name + ".z80")));
        assertTrue(program.machineCode());
        assertEquals(run, program.run());
        program.load(this.computer);
        return program;
    }

    // The monitor's prompts on the screen: one after the reset, one after each command
    private long prompts() {
        return screenText().lines().filter(line -> line.contains(" # ")).count();
    }

    // Holds keys down for a few seconds, for programs that look at the keyboard only now and then
    private void hold(final int... keys) {
        for (final var key : keys) {
            this.computer.keyboard().set(key, true);
        }
        this.computer.run(ONE_SECOND * 5);
        this.computer.keyboard().release();
        this.computer.run(ONE_SECOND);
    }

    // Level changes at the tape output since the recording started
    private int changes(final Cassette cassette) {
        final var wave = Wave.read(cassette.wav(this.computer.cpu().cycles()));
        var changes = 0;
        for (var index = 1; index < wave.length(); index++) {
            if (wave.level(index) != wave.level(index - 1)) {
                changes++;
            }
        }
        return changes;
    }

    private void type(final String text) {
        Computers.type(this.computer, text);
        this.computer.run(ONE_SECOND);
    }

    private String screenText() {
        return Computers.screenText(this.computer);
    }
}
