# Z1013

Emulator of the Robotron Z1013 home computer with Java 27 and JavaFX 27. Origin of the
examples and ROMs: `README.md`; user interface: `docs/design.md`.

## Build

- Maven Wrapper. Maven runs on JDK 27 (`JAVA_HOME`); compiling, tests, `exec:exec`,
  jlink and jpackage use the JDK 27 toolchain from `~/.m2/toolchains.xml`.
- `mvnw verify`: compiles with `-Xlint:all -Werror`, runs Checkstyle (`config/checkstyle/checkstyle.xml`,
  also on test code), all tests, and javadoc with doclint on the main code (every public and
  protected element needs a complete doc comment; warnings fail the build).
- `mvnw compile exec:exec`: starts the application.
- `mvnw -Ppackage package`: runtime image `target/image` (jlink), application folder `target/dist`
  (jpackage) and a ZIP of it.
- Project-specific values go into the POM's "Project" properties and the dependencies. All plugin
  and library versions are pinned as properties ("Libraries", "Plugins"); check for updates with `mvnw versions:display-plugin-updates versions:display-property-updates`.

## Rules

- Never start the application without asking first: it opens a window on the user's PC.
- Run `mvnw verify` before every commit and commit only if it passes. Then review the diff for
  leftovers (debug output, commented-out code, missing tests).
- Code, identifiers, Javadoc and all documentation are in English.
- Documentation describes the current state briefly: no history, no user manual, nothing the code already says.
- Doc comments are Markdown only (`///`, JEP 467); never write `/** */`.
- Local variables use `var` wherever the type stays exactly the same (not with `null`, lambdas,
  array initializers, numeric widening or boxing).
- `final` wherever possible: local and pattern variables, parameters and catch parameters that are not reassigned. Every instance field is accessed with `this.` (Checkstyle enforces both).
- Entry point: `Main` in the root package only launches the application; the JavaFX application class is `<Name>App`.
- Settings are stored with `java.util.prefs` under the node `name/ulbricht/<artifactId>`; tests use the in-memory preferences factory.
- Text files follow `.editorconfig`.

## Project specifics

- Module `name.ulbricht.z1013`: javac warns about the digits at the end of the name, so
  `module-info.java` suppresses the `module` lint.
- Packages: the root package holds the window (`Z1013App`) with toolbar, status bar, keys, sound and frame clock
  (`Pacemaker`); `machine` the emulated computer, without JavaFX; `disassembler`; `settings`; `surface` the work
  surface; `sidebar`; `dialog`; `files` the programs, tapes and pictures of the user; `ui` theme, icons and helpers.
  Resources lie next to the classes that load them, the messages in the root package. `dialog` is open to
  `javafx.fxml` for `about.fxml`.
- User interface texts live in `messages.properties` (English) and `messages_de.properties`;
  both have the same keys (`MessagesTest`). Light and dark theme follow the system; the Z1013
  screen is always black, a slightly translucent glass (`.tv-glass` in `z1013.css`) through which
  the board shows; `ScreenView` leaves black pixels transparent.
- Only the original monitor 2.02 from Riesa and the original 8 × 4 keyboard; no monitor switching.
  Defaults: 2 MHz, 16 KB RAM.
- A struck, typed or released key stays down until the CPU has read its column (`Keyboard.markRead`), then `AFTER_READ`
  longer for the monitor's double read, at most `MAX_WAIT`; Mazogs polls only every 256 ms (`ExamplesTest`). Clicks on
  the on-screen keyboard go through `Keyboard.strike`, so they queue after typed text and use the same timing.
- `Program` reads and writes the Headersave format (`.z80`: 32-byte header with the mark
  `D3 D3 D3` at offset 13, data padded to blocks of 32). `Tape` holds the files for the monitor
  commands `L` and `S`: while one is chosen, `Z1013` intercepts `CLOAD` (F3F8) and `CSAVE`
  (F369) before they run, copies the blocks with the original's address rules and returns like
  their `RET`. Without such files the original routines run on the cassette signal: `Cassette`
  plays a `Wave` into port B bit 6 and records bit 7, timed in clock cycles at the chosen clock
  rate (2 MHz when unlimited). The 3K BASIC calls them through the monitor's jump table, so its
  `CSAVE`/`CLOAD` work with the files.
- The keyboard layers follow the table in the monitor (normal, S1–S4), see `KeyboardLayout`. Check keyboard changes
  with a test that types a monitor command (`Z1013Test`).
- The tests of the user interface run on the headless platform of JavaFX
  (`JavaFx.startHeadless`), so they also run in the normal build and without a display.
- Look at the user interface without opening a window: `mvnw test -Dtest=ScreenshotTest
  -Dscreenshot=<file>` writes the whole window in English after the monitor command `D F000 F07F`;
  `-Dshots=<directory>` writes the work surface (`surface-light.png`, `surface-dark.png`,
  `surface-small.png` at 60 %, `surface-layer.png` with S1 selected and Enter down,
  `surface-amber.png` with amber, whole multiples, glow and scan lines, `surface-picture.png` with only the
  picture), the toolbar (`toolbar-…`), the status
  bar (`status-…`, dark: paused), the settings dialog (`settings-…`), the About dialog (`about-light.png`,
  `about-dark.png`) and the sidebar tabs (`state-…`, `commands-…`, `memory-…` with
  two bytes written and one half typed). Check visible
  changes with it.
- `examples/` is delivered with the application (jpackage `--app-content`, property `app.content.args`):
  `machine-code/` holds Headersave programs, `basic-3k/` programs for the 3K BASIC as `CSAVE` writes them.
  `ExamplesTest` starts every example and checks its screen or its sound (level changes at the
  tape output); a new example gets such a test and its origin in the README. A
  Markdown manual in English lies next to the 3K BASIC and EDAS (`Basic 3K.md`, `EDAS.md`), written
  in our own words and tried in the emulator; the EDAS example in it is the one `ExamplesTest` types.
  A `basic-3k` file is what `CSAVE` writes: a 32-byte block (start, end, name at 16) and the work
  area from 1000. Headersave files of type `b` become one by clearing bytes 4–15 (run address, type,
  mark); otherwise `Tape` skips the header and `CLOAD` misses its first block.
  KC-BASIC (`J 300`) polls the keyboard itself and waits ~0.16 s after a key; it gets every typed
  key only because a key stays down until it is read (`kcBasicTakesKeysTypedAtNormalSpeed`).
  Its tape routines (0100–02FF) are its own, so `basic-kc` holds WAV recordings: each block is a leader of 1-bit waves (6000 for the first block, 160 for
  the others), a separator wave, then the block number, 128 bytes and their sum, each byte as 8
  bits from bit 0 followed by a separator. A wave is high for 16·E+47 cycles and low ~93 longer,
  E = 18h for 0, 36h for 1, 7Bh for the separator (at 2 MHz). The data ends with the byte 03.
- `docs/screenshot.png` (top of `README.md`) is generated by
  `mvnw test -Dtest=ScreenshotTest -Dscreenshot=docs/screenshot.png`; never edit it by hand; after
  visible changes to the window, regenerate it and commit it.
- Icons are generated by `tools/IconGenerator.java` (a corner of the board with the red reset key);
  never edit the PNG/ICO/ICNS files by hand; after changing the motif, run the generator and commit
  its output. `AppIcons` sets them on the window, the platform profiles pass them to jpackage.
- `WorkSurface` scales a design of 1060 × 976 to the space available; `BoardPlan` lists the parts in plan
  coordinates (975 × 905), `Board` draws them. The keyboard sets its font size to 1 % of its width and its CSS uses `em`
  throughout, so it scales as one piece.
- `ScreenView` enlarges the picture pixel by pixel to the next whole multiple of 256 and then scales down smoothly, so
  every Z1013 pixel keeps the same size; it counts in pixels of the display (`outputScaleX` of the window), not in units
  of the layout.
- While a text field or the hex bytes have the focus, the keys belong to them, not to the Z1013.
- `Symbols` holds the names of monitor 2.02 from its commented listing; `SymbolsTest` checks the call names against the
  jump table in the ROM (F108). `Disassembler` reads `E7 nn` as one instruction (`RST 20h ; OUTCH`).
- The time paused is not caught up. The unlimited clock runs the computer in slices for 12 ms per frame.
- `SoundOutput` plays each frame without blocking, drops what does not fit and removes the constant level with a
  high-pass.
- Every change of the settings is applied and saved at once; unknown stored values fall back to the defaults.
- Own colours are looked-up colours `-z-…` in `z1013.css`; the style class `dark` on the root and on dialog panes
  switches to the dark theme (`Theme`). JavaFX CSS takes a single font family, so monospaced text uses `Monospaced`.
- `messages*.properties` are checked by Checkstyle too: wrap lines over 120 characters with `\`.
- Memory map: RAM from 0000, video RAM EC00–EFFF (32 × 32 characters), monitor ROM F000–F7FF.
  The PIO U855 is on ports 00–03 (port B: keyboard rows and tape), the keyboard column latch on
  port 08. Reset starts the monitor at F000.
- The CPU must pass zexdoc and zexall (`src/test/resources/name/ulbricht/z1013/machine/zex`, GPL v2,
  with their sources and license); `ZexTest` runs both as CP/M programs and takes about a
  minute, so it carries the JUnit tag `zex` and runs only with `mvnw -Pzex verify` (and in the
  GitHub workflow). After changes to `Cpu`, run `mvnw -Pzex verify` before committing. `CpuTest` covers what they do not test: clock cycles, interrupts, HALT, R and I/O.
  Keep the interpreter free of allocations in the hot path.
- The user interface follows `docs/design.md`; update it when a decision changes.
