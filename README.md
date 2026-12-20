# Z1013

![The emulator after the monitor command D F000 F07F](docs/screenshot.png)

Emulator of the Robotron Z1013, the East German single-board home computer from VEB Robotron-Elektronik
Riesa (1985), with Java 27 and JavaFX 27.

The emulator reproduces the standard configuration: U880 CPU (Z80 compatible) at 2 MHz, 16 KB RAM,
monitor 2.02, 32 × 32 character screen and the original 8 × 4 foil keyboard.

## User interface

Details: [docs/design.md](docs/design.md). The emulator is one window, the "workbench":

- The work surface shows the circuit board, dimmed and in 2.5D. On it stand a television set with the screen and the
  keyboard, and the red reset key sits where it is on the real board.
- A collapsible sidebar on the right has three tabs: **State** (registers, flags, disassembly with the names of monitor
  calls, routines and system cells, memory map, PIO),
  **Commands** (help for the monitor commands; clicking a command types it) and **Memory** (hex view, 8 bytes per
  row; click a byte and type two hex digits to change it, also while the Z1013 runs; the ROM is read only).
- The toolbar shows symbols in groups, their names in the tooltips: pause (F5) and single step (F10); load and save
  programs and a screenshot of the Z1013 screen as PNG (F12); the tape files; the clock rate (1, 2 or 4 MHz or
  unlimited); only the picture without board, television and keyboard (F9) and full screen (F11, which also leaves
  it); the keyboard and the sidebar on and off, and the settings; at the far right **About Z1013** (version, short
  description, and the versions of Java, JavaFX and the operating system).
- Settings: memory size (1, 16 or 64 KB, effective after a reset), clock rate, keyboard mapping (translate characters
  or keep key positions, where F1 to F4 are S1 to S4; translated characters follow the monitor's key table, so digits
  also work where a program changes it, as the 3K BASIC does for `INPUT`), the on-screen keyboard, screen colour
  (white as on a black-and-white television, green, amber), scaling (whole multiples or any size), glow, scan lines,
  and sound on or off with its volume. They are
  kept for the next start.
- Ctrl+R presses the reset key. While characters are translated, Ctrl and a letter type the control code of that
  letter: Ctrl+L (the key S4 with T) clears the screen, and Ctrl+C is S4 with K, which ends several of the examples.
- A key struck on the on-screen keyboard or typed as a translated character stays down until the program
  has read it (at most a second at 2 MHz), and so does a PC key released in positional mode. Games such as Mazogs look
  at the keyboard only every quarter of a second and would otherwise miss a short press.
- Sound: port B bit 7 of the PIO, the tape output, drives a speaker, as on a Z1013 with an amplifier at the tape
  socket. Programs make tones with it, and saving without a tape file sounds like the tape signal.
- The user interface is in English and German and uses a light or dark theme, both following the system. The Z1013 screen
  always stays black, a dark glass through which the board shows faintly.

## Requirements

- JDK 27, with `JAVA_HOME` pointing to it: Maven runs on it.
- An entry for this JDK in `~/.m2/toolchains.xml`: compiling, testing, running and packaging use it.

  ```xml
  <toolchains>
      <toolchain>
          <type>jdk</type>
          <provides>
              <version>27</version>
          </provides>
          <configuration>
              <jdkHome>/path/to/jdk-27</jdkHome>
          </configuration>
      </toolchain>
  </toolchains>
  ```

Maven itself is provided by the Maven Wrapper.

## Build and run

| Command | Result |
|---|---|
| `./mvnw verify` | Compiles (warnings are errors), checks the code style with Checkstyle, runs the tests, checks the Javadoc for completeness |
| `./mvnw -Pzex verify` | The same, plus the CPU exercisers ZEXDOC and ZEXALL (about a minute more) |
| `./mvnw compile exec:exec` | Starts the emulator |
| `./mvnw -Ppackage package` | Runtime image (`target/image`), application folder (`target/dist/Z1013`) and its ZIP |

On Windows use `mvnw.cmd` instead of `./mvnw`.

The picture above comes from `./mvnw test -Dtest=ScreenshotTest -Dscreenshot=docs/screenshot.png`: the whole window,
rendered without opening it, after the monitor command `D F000 F07F`. With `-Dshots=<directory>` instead, it renders the
work surface, the toolbar, the status bar, the settings and the About dialog and the tabs of the sidebar in the light and
the dark theme.

## Programs and tape

- **Load program …** reads a `.z80` file in the Headersave format, the usual format of Z1013
  software archives (32-byte header with start, end and run address, type and name), or a plain
  memory image after asking for its address. The bytes go straight into memory; for machine code (type `C`)
  **Start** runs it with the monitor command `J`. A message says when part of it lies outside the RAM.
- **Save program …** writes a memory area as a `.z80` file.
- **Tape** chooses files for the monitor commands `L` and `S`. With a file chosen, the emulator
  copies the bytes at once instead of running the cassette routines: `L` reads the file from its
  beginning (skipping a Headersave header) and each further `L` continues where the last one
  stopped; `S` writes into a new or emptied file and each further `S` appends to it, in blocks
  of 32 bytes as on tape. Programs that save and load through the monitor, such as the 3K BASIC
  with `CSAVE` and `CLOAD`, use these files too.
- A **WAV file** is the real tape signal instead. Chosen for `L`, it plays into the tape input from
  its beginning, at its own speed: type the `L` command first, then choose the file (or rewind it),
  as one would press play on a recorder. The menu shows how far it has played. Chosen for `S`, the
  tape output is recorded (8 bits, 22,050 Hz); the file is written a second after the output comes
  to rest, rests longer than two seconds are shortened. If it cannot be written, the recording is kept until you
  discard it. The monitor's own routines and programs with
  tape routines of their own work with it, and recordings of real Z1013 tapes can be loaded
  (PCM, 8 or 16 bits, any sample rate).

BASIC programs from the archive (type `b`) are memory images of the 3K BASIC's work area. Load
the interpreter (`Z1013 BASIC 3K`, start `J 100` once to initialise it), go back to the
monitor with reset, load the BASIC program, then restart the interpreter with `J 103`, which
keeps the program.

## A first program

"Hello, World!" typed in machine code with the monitor. `M 100` shows each address with its byte
and takes new bytes separated by spaces, Enter goes on at the next free address and `;` ends it.
`J 100` runs the program:

```
M 100
E7 02 48 65 6C 6C 6F 2C 20 57 6F 72
6C 64 21 8D C3 5F F0;
J 100
```

| Address | Bytes | Meaning |
|---|---|---|
| 0100 | `E7 02` | `RST 20H` with `DB 2`: the monitor's PRST7 prints the text that follows |
| 0102 | `48 65 … 21` | `Hello, World!` in ASCII |
| 010F | `8D` | carriage return with bit 7 set, which ends the text |
| 0110 | `C3 5F F0` | `JP F05F`: back to the monitor's command input |

The screen shows `Hello, World!` and the prompt `#` again. `D 100 112` shows the bytes. A plain
`RET` at the end would not do: `J` jumps to the program rather than calling it, and the monitor
would show its error mark `?`. With the editor and assembler EDAS (see below) the same program
is written as `RST 20H`, `DB 2`, `DB 'Hello, World!'`, `DB 8DH`.

## Examples

The folder `examples` comes with the application; the file dialogs open there at first, later in the
folder of the file last loaded or saved, also after a restart. In the package it lies next to
`Z1013.exe` on Windows, in `lib` on Linux and in `Contents` on macOS.

| File | Contents |
|---|---|
| `machine-code/Basic 3K.z80` | 3K BASIC interpreter, 0100–0BFF, start `J 100`, restart keeping the program `J 103`, type `C` (manual part II B, program cassette M 0111); manual: `Basic 3K.md` |
| `machine-code/EDAS.z80` | EDAS 01.01, the Robotron editor and assembler, 2800–3CDF, start `J 2800` and `J` at `NEUSTART (J):`; source lines with line numbers, `RUN` translates them to 0200 and starts them, type `C` (from a Z1013 software archive); manual with an example: `EDAS.md` |
| `machine-code/KC Basic 10K.z80` | KC-BASIC, the 10K BASIC of the KC 85/1 adapted to the Z1013, 0100–2AFF, start `J 300` and Enter at `MEMORY SIZE?`, restart keeping the program `J 302`, type `C` (program cassette M 0111); see below |
| `machine-code/Reassembler.z80` | Reassembler 1.02, 3600–3FEF, start `J 3600`; type the first and last address and an origin (`0` for none), such as `F000 F0FF 0`; each Enter shows the next instruction, S4 and K end it (manual part II B) |
| `machine-code/Musikmodul.z80` | Plays the folk song "Kein schöner Land", 0100–025F, start `J 103` at 2 MHz, `J 100` at 1 MHz (manual part II B) |
| `machine-code/Orgel.z80` | Organ: the eight keys of the bottom row, S1 to Ent, play eight notes while held; S4 and K together end it; 0300–0350, start `J 300` (manual part II B) |
| `machine-code/Sirene.z80` | Siren, 0380–03CF, start `J 380`; hold S4 and K together to end it (manual part II B) |
| `machine-code/Zählermodul.z80` | Frequency counter for the tape input, up to 12 kHz, 3C00–3E90, start `J 3C00`; Enter shows the instructions, another key the frequency (manual part II B) |
| `machine-code/Ohne Fleiß kein Preis.z80` | "Ohne Fleiß kein Preis", the sliding puzzle with 15 tiles, 0100–0360, start `J 100`; `U`, ←, → and space move a tile into the free field (up, left, right, down), `S` starts again, `N` sets the move counter to 0, S4 and K end it (manual part II B) |
| `machine-code/Mazogs.z80` | Mazogs, a maze adventure with monsters, 0400–1FFF, start `J 400`, type `C` (from a Z1013 software archive); keys ←, →, `U` and space or `W`, `S`, `H` and `J`, `V` view, `Y` situation report |
| `basic-3k/Adressen und Telefon.z80` | Address and telephone list for up to 80 entries, saved on tape; `J` at the start begins a new list, Enter keeps the one in memory |
| `basic-3k/Begriffe raten.z80` | Guessing words: a game master types words or sayings, the players guess them letter by letter |
| `basic-3k/Zahlen raten.z80` | Guessing a random number up to a limit of at most 32767 |
| `basic-3k/Mathe Übung.z80` | Sums in the four basic operations at four levels; ends after 25 mistakes |
| `basic-3k/Balkendiagramm.z80` | Bar chart of five values with a title, names and a unit |
| `basic-3k/Turm von Hanoi.z80` | Tower of Hanoi: move the tower from place 1 to place 3 |
| `basic-3k/Mastermind.z80` | Mastermind with a four-digit number |
| `basic-3k/23 Streichhölzer.z80` | 23 matches: each takes 1, 2 or 3, whoever takes the last one loses |
| `basic-3k/Squares.z80` | Squares 0 to 20, saved with `CSAVE` from the 3K BASIC |
| `basic-kc/Mondlandung.wav` | Moon landing for KC-BASIC, the tape signal for 2 MHz, saved as `MOND` (program cassette M 0111); `RUN`, then Enter, `J` explains the game |
| `basic-kc/Squares.wav` | Squares 0 to 20 for KC-BASIC, the tape signal for 2 MHz, saved as `SQUARES` with `CSAVE` from KC-BASIC; `RUN` |

The programs marked "manual part II B" are printed in part II B of the Robotron manual for the
Z1013; the BASIC programs in `basic-3k`, apart from Squares, are on the Robotron program cassette
M 0111 as well. Their texts are in German.

`machine-code` holds machine code programs in the Headersave format: open them with **Load
program …** and run them with **Start**. `basic-3k` holds programs for the 3K BASIC as `CSAVE`
writes them: load and start the 3K BASIC first, choose the program under **Tape** for `L`, then
type `CLOAD` and `RUN`.

KC-BASIC reads the keyboard itself and waits about 160 ms after each key; the next key stays down
until it looks again, so no typed key is lost. It saves and
loads with tape routines of its own in the format of the KC 85/1, not through the monitor, so `CSAVE` and `CLOAD` work only with WAV files, recorded at the clock rate they are
played at; a Headersave or other tape file chosen for `S` stays empty. It cannot load programs of
the 3K BASIC: they are saved in the monitor's format, and the two BASICs store programs
differently. `basic-kc` holds such recordings: start KC-BASIC, type `CLOAD` with the name from
the table, such as `CLOAD "MOND"`, and Enter, press Enter again (on the original, when the tone
sounds), then choose the WAV file under **Tape** for `L`; it plays until `OK` (Mondlandung for
about 45 seconds, Squares for about 10). `CLOAD` appends to the program in memory, so type `NEW`
before loading another one.

Mondlandung was restored from a damaged copy whose last block was missing: the last line
(`GOTO 1280`, numbered 1520 here) comes from another copy of the program, the end mark from what
KC-BASIC writes itself.

## ROMs

`src/main/resources/name/ulbricht/z1013` contains the two ROMs of the original:

| File | Contents | CRC32 |
|---|---|---|
| `monitor-2.02.bin` | Monitor 2.02, 2 KB at F000–F7FF | `5884edab` |
| `charset.bin` | Character set, 256 characters of 8 × 8 pixels | `7023088f` |

## Releases

A release is a commit whose POM carries the version without `-SNAPSHOT`, with a tag `vX.Y.Z` on it (numbers only, as
jpackage requires). The next commit moves on to the next `-SNAPSHOT` version. The example releases `1.0.0` from an
up-to-date `main` without local changes; the quotes are needed in PowerShell.

1. Set the release version. The property `app.version` in `pom.xml` never has the suffix `-SNAPSHOT` and must already
   be the same version; if not, set it as in step 4.

   ```
   ./mvnw versions:set "-DnewVersion=1.0.0" "-DgenerateBackupPoms=false"
   ```

2. Check the build.

   ```
   ./mvnw verify
   ```

3. Commit and tag.

   ```
   git commit -am "Release 1.0.0"
   git tag v1.0.0
   ```

4. Set the next development version and commit it.

   ```
   ./mvnw versions:set "-DnewVersion=1.0.1-SNAPSHOT" "-DgenerateBackupPoms=false"
   ./mvnw versions:set-property "-Dproperty=app.version" "-DnewVersion=1.0.1" "-DgenerateBackupPoms=false"
   git commit -am "Start development of 1.0.1"
   ```

5. Push the branch and the tag.

   ```
   git push origin main v1.0.0
   ```

The tag starts the workflow `.github/workflows/release.yml`. It stops if the tag, the version of the project and
`app.version` differ. Otherwise it builds and tests the application with `-Ppackage` on Windows (x64) and Linux (x64),
and publishes a GitHub release with the two ZIPs `z1013-X.Y.Z-win.zip` and `z1013-X.Y.Z-linux.zip`. The ZIPs
contain the application folder with its own Java runtime; nothing needs to be installed. They are not signed.

Afterwards, complete the release notes on GitHub: the generated ones list only pull requests. If the workflow fails
because of the code or the configuration, fix it and release the next version instead of moving the tag.

## Icons

The application icon (a corner of the board with chips and the red reset key) is drawn by
`tools/IconGenerator.java`. Regenerate it from the project root with `java tools/IconGenerator.java`
(JDK 27). It overwrites the window icons `src/main/resources/name/ulbricht/z1013/icons/app-<size>.png`
(16 to 256 pixels) and the jpackage icons `src/packaging/windows/z1013.ico`,
`src/packaging/linux/z1013.png` and `src/packaging/macos/z1013.icns`.

## License

[MIT License](LICENSE)
