# Z1013

![The emulator after the monitor command D F000 F07F](docs/screenshot.png)

Emulator of the Robotron Z1013, the East German single-board home computer from VEB Robotron-Elektronik
Riesa (1985), with Java 27 and JavaFX 27.

The emulator reproduces the standard configuration: U880 CPU (Z80 compatible) at 2 MHz, 16 KB RAM,
monitor 2.02, 32 × 32 character screen and the original 8 × 4 foil keyboard.

## User interface

Details: [docs/design.md](docs/design.md). The emulator is one window, the "workbench":

- The work surface shows the circuit board, dimmed. The screen and the keyboard lie on it, and the red reset key
  sits where it is on the real board.
- A collapsible sidebar on the right has three tabs: **State** (registers, flags, disassembly, memory map, PIO),
  **Commands** (help for the monitor commands; clicking a command types it) and **Memory** (hex view, 8 bytes per
  row; click a byte and type two hex digits to change it, also while the Z1013 runs; the ROM is read only).
- The toolbar shows symbols in groups, their names in the tooltips: pause (F5) and single step (F10); load and save
  programs and a screenshot of the Z1013 screen as PNG (F12); the tape files; the clock rate (1, 2 or 4 MHz or
  unlimited); the keyboard and the sidebar on and off, and the settings.
- Settings: memory size (1, 16 or 64 KB, effective after a reset), clock rate, keyboard mapping (translate characters
  or keep key positions, where F1 to F4 are S1 to S4; translated characters follow the monitor's key table, so digits
  also work where a program changes it, as the 3K BASIC does for `INPUT`), the on-screen keyboard, screen colour
  (white, green, amber), scaling (whole multiples or any size), glow, and sound on or off with its volume. They are
  kept for the next start.
- Sound: port B bit 7 of the PIO, the tape output, drives a speaker, as on a Z1013 with an amplifier at the tape
  socket. Programs make tones with it, and saving without a tape file sounds like the tape signal.
- The user interface is in English and German and uses a light or dark theme, both following the system. The Z1013 screen
  always stays black.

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
work surface, the toolbar, the status bar, the settings dialog and the tabs of the sidebar in the light and the dark theme.

## Programs and tape

- **Load program …** reads a `.z80` file in the Headersave format, the usual format of Z1013
  software archives (32-byte header with start, end and run address, type and name), or a plain
  memory image after asking for its address. The bytes go straight into memory; for machine code (type `C`)
  **Start** runs it with the monitor command `J`.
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
  to rest, rests longer than two seconds are shortened. The monitor's own routines and programs with
  tape routines of their own work with it, and recordings of real Z1013 tapes can be loaded
  (PCM, 8 or 16 bits, any sample rate).

BASIC programs from the archive (type `b`) are memory images of the 3K BASIC's work area. Load
the interpreter (`Z1013 BASIC 3K`, start `J 100` once to initialise it), go back to the
monitor with reset, load the BASIC program, then restart the interpreter with `J 103`, which
keeps the program.

## ROMs

`src/main/resources/name/ulbricht/z1013` contains the two ROMs of the original:

| File | Contents | CRC32 |
|---|---|---|
| `monitor-2.02.bin` | Monitor 2.02, 2 KB at F000–F7FF | `5884edab` |
| `charset.bin` | Character set, 256 characters of 8 × 8 pixels | `7023088f` |

## Icons

The application icon (a corner of the board with chips and the red reset key) is drawn by
`tools/IconGenerator.java`. Regenerate it from the project root with `java tools/IconGenerator.java`
(JDK 27). It overwrites the window icons `src/main/resources/name/ulbricht/z1013/icons/app-<size>.png`
(16 to 256 pixels) and the jpackage icons `src/packaging/windows/z1013.ico`,
`src/packaging/linux/z1013.png` and `src/packaging/macos/z1013.icns`.

## License

[MIT License](LICENSE)
