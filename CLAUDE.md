# Z1013

Emulator of the Robotron Z1013 home computer with Java 27 and JavaFX 27. User interface, build,
examples and ROMs: `README.md`.

## Build

- Maven Wrapper (Maven 3.10.3). Maven runs on JDK 27 (`JAVA_HOME`); compiling, tests, `exec:exec`,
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
- Doc comments are Markdown only (`///`, JEP 467); never write `/** */`.
- Local variables use `var` wherever the type stays exactly the same (not with `null`, lambdas,
  array initializers, numeric widening or boxing).
- `final` wherever possible: local variables, parameters and catch parameters that are not reassigned. Every instance field is accessed with `this.` (Checkstyle enforces both).
- Entry point: `Main` in the root package only launches the application; the JavaFX application class is `<Name>App`.
- Settings are stored with `java.util.prefs` under the node `name/ulbricht/<artifactId>`; tests use the in-memory preferences factory.
- Text files follow `.editorconfig`.

## Project specifics

- Module `name.ulbricht.z1013`: javac warns about the digits at the end of the name, so
  `module-info.java` suppresses the `module` lint.
- User interface texts live in `messages.properties` (English) and `messages_de.properties`;
  both have the same keys (`MessagesTest`). Light and dark theme follow the system; the Z1013
  screen is always black, a slightly translucent glass (`.tv-glass` in `z1013.css`) through which
  the board shows; `ScreenView` leaves black pixels transparent.
- Only the original monitor 2.02 from Riesa and the original 8 × 4 keyboard; no monitor switching.
  Defaults: 2 MHz, 16 KB RAM.
- `Z1013` is the computer (CPU, memory, ports) and the CPU's `Bus`; `Display` renders the video
  RAM with the character ROM into 256 × 256 ARGB pixels; `Z1013App` runs the computer in an
  `AnimationTimer` at the chosen clock rate and shows the picture in `ScreenView`. `Pio` is the U855
  (modes, bit-mode interrupts); `Keyboard` is the 8 × 4 matrix and types text as timed key
  strokes (shift key first, timing in clock cycles). `KeyInput` translates the PC
  keyboard: characters with the case swapped (Z1013 letters are upper case without shift), Enter,
  ←/Backspace, → and Ctrl+letter (control codes); AltGr (Ctrl+Alt on Windows) types characters.
  Ctrl+R (reset) and the function keys are handled in `Z1013App`.
- `Program` reads and writes the Headersave format (`.z80`: 32-byte header with the mark
  `D3 D3 D3` at offset 13, data padded to blocks of 32). `Tape` holds the files for the monitor
  commands `L` and `S`: while one is chosen, `Z1013` intercepts `CLOAD` (F3F8) and `CSAVE`
  (F369) before they run, copies the blocks with the original's address rules and returns like
  their `RET`. Without such files the original routines run on the cassette signal: `Cassette`
  plays a `Wave` into port B bit 6 and records bit 7, timed in clock cycles at the chosen clock
  rate (2 MHz when unlimited). `CassetteTest` saves with the monitor's `S` onto a recording and
  loads it with `L` into another Z1013. The 3K BASIC calls them through the monitor's jump table, so its
  `CSAVE`/`CLOAD` work with the files.
- The keyboard layers follow the table in the monitor (normal, S1–S4); `docs/design.md` lists
  them. Check keyboard changes with a test that types a monitor command (`Z1013Test`).
- `UserInterfaceTest` builds the window and the dialogs on the headless platform of JavaFX
  (`JavaFx.startHeadless`), so it also runs in the normal build and without a display.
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
  `Examples` finds the folder (next to the executable, `lib`, `Contents`, or the working directory);
  the file dialogs open there until `Folders` has a last folder (preferences node
  `name/ulbricht/z1013/files`, key `last`, kept only while it exists; `FoldersTest`). `ExamplesTest`
  starts every example the way the README describes and checks its screen or its sound (level
  changes at the tape output); a new example gets such a test and a row in the README. A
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
- Work surface: `WorkSurface` scales a design of 1060 × 976 to the space available; `Board` draws
  the assembly plan (plan coordinates, 975 × 905) on a canvas, in 2.5D (each part kind has a height,
  `Board.lift`, for its shadow, side face and highlight), dimmed with a `ColorAdjust`; the
  screen sits in a `Television` over the HF modulator (a canvas for the cabinet with the opening of
  the tube cut out of its clip, the glass and a glare over it), the reset key at its plan position, the
  `KeyboardView` at the bottom right with a ribbon cable to X2. The keyboard sets its font size to
  1 % of its width and its CSS uses `em` throughout, so it scales as one piece. A click on S1–S4
  selects a layer (until clicked again); other clicks go to `Keyboard.strike`, so they queue
  after typed text and use the same timing. A typed or struck key, and a key released in positional
  mode, stays down until the CPU has read its column (`Keyboard.markRead`), then `AFTER_READ` longer for
  the monitor's double read, at most `MAX_WAIT`; Mazogs polls only every 256 ms (`ExamplesTest`).
  `ScreenView` enlarges the 256 × 256 pixels pixel by pixel to the next whole multiple of 256 and
  then scales down smoothly, so every Z1013 pixel keeps the same size; it counts in pixels of
  the display (`outputScaleX` of the window), not in units of the layout.
- Sidebar: `StatePanel` (registers, flags, `Disassembler` around PC, memory map, PIO and
  keyboard, performance; refreshed ten times a second while visible), `CommandsPanel` (monitor
  commands from the messages `command.<letter>`, clicking types the letter) and `MemoryPanel` (hex
  view of `HexEditor`: shown rows, selection, typed digit; writes through `Z1013.write` only where
  `Z1013.writable`; `HexEditorTest`). While a text field or the hex bytes have the focus, the keys
  belong to them, not to the Z1013. A reset clears the marks of written bytes.
- `Symbols` holds the names of monitor 2.02 from its commented listing: the calls `RST 20h` with
  the number in the next byte (00h–13h), the routines they jump to and the cells of the work area
  0000–00FF. `Disassembler` reads `E7 nn` as one instruction (`RST 20h ; OUTCH`) and adds the name of
  the first address operand as a comment; `MemoryPanel` shows the name of the selected byte.
  `SymbolsTest` checks the call names against the jump table in the ROM (F108).
- `StatusBar` (run state, measured clock and speed in percent of 2 MHz, frames per second, RAM and
  monitor, keyboard input, screen scale) is refreshed ten times a second, always.
- Only the picture (F9, `WorkSurface.setPictureOnly`) keeps just the `Television`, whose glass then
  fills the surface on black; full screen (F11) is `Stage.setFullScreen` with Esc left to the sidebar.
- Pause (F5) stops running the computer in `frame()`; Step (F10, only while paused) is
  `Z1013.run(1)`, one instruction plus an interrupt it accepts, and shows screen and state at once.
  The time paused is not caught up.
- Toolbar: symbols from `Icons` (SVG paths, 16 × 16, even-odd holes), grouped with
  `Z1013App.group` (style classes `tool-group`, `tool-first` … `tool-last`); the text of each button
  is its tooltip and accessible text. Screenshot (F12): `Png.encode`, the current picture with each
  pixel doubled. About (the last button): `AboutDialog` loads its layout and texts from `about.fxml`
  (module `javafx.fxml`; the package is opened to it for the `@FXML` fields) and sets only the icon and
  the values of `About` (module version or "Development version", Java, JavaFX, operating system; `AboutTest`).
- Sound: `Z1013` reports the level of port B bit 7 (`Pio.Port.pins`) with the CPU's clock cycle to
  `Speaker`, which averages the levels per sample; `SoundOutput` (javax.sound, 44.1 kHz) plays them
  each frame without blocking, drops what does not fit and removes the constant level with a
  high-pass. Silent while paused and with the unlimited clock.
- `Settings` is a record (RAM size, `ClockRate`, `KeyboardMode`, keyboard and sidebar shown,
  picture only, `Phosphor` (white by default), `Scaling`, glow, scan lines, sound and volume) stored in the preferences node `name/ulbricht/z1013/settings`;
  unknown values fall back to the defaults. `SettingsDialog` edits it, the toolbar changes the
  clock rate and the switches; every change is applied (`Z1013App.apply`) and saved at once.
  Tests use `InMemoryPreferencesFactory` (src/test), set via `test.jvm.options`. With key
  positions kept, `KeyboardView.keyAt` maps PC keys to Z1013 keys, held while the PC key is down.
  The unlimited clock runs the computer in slices for 12 ms per frame.
- Styling is in `z1013.css`: Modena with the colours of `docs/design.md`; the style class `dark`
  on the root (and on dialog panes) switches to the dark theme, following
  `Platform.getPreferences().getColorScheme()`. Own colours are looked-up colours `-z-…`.
  JavaFX CSS takes a single font family, so monospaced text uses `Monospaced`.
- `messages*.properties` are checked by Checkstyle too: wrap lines over 120 characters with `\`.
- Memory map: RAM from 0000, video RAM EC00–EFFF (32 × 32 characters), monitor ROM F000–F7FF.
  The PIO U855 is on ports 00–03 (port B: keyboard rows and tape), the keyboard column latch on
  port 08. Reset starts the monitor at F000.
- The CPU must pass zexdoc and zexall (`src/test/resources/name/ulbricht/z1013/zex`, GPL v2,
  with their sources and license); `ZexTest` runs both as CP/M programs and takes about a
  minute, so it carries the JUnit tag `zex` and runs only with `mvnw -Pzex verify` (and in the
  GitHub workflow). After changes to `Cpu`, run `mvnw -Pzex verify` before committing. `CpuTest` covers what they do not test: clock cycles, interrupts, HALT, R and I/O.
  Keep the interpreter free of allocations in the hot path.
- The user interface follows `docs/design.md` (decisions, layout, keyboard, help texts, board
  drawing, colours); update it when a decision changes.
- `documentation/` (not committed, may be missing) holds collected reference material: ROM
  listings, the original manual, Z80 and PIO data sheets, circuit diagrams, board photos and
  the software archive. Never mention it in `README.md`.
