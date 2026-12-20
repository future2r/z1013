# User interface design

Decisions taken for the user interface, December 2026. The sketches only showed the dark theme;
the light theme follows the same layout.

## Fixed decisions

| Topic | Decision |
|---|---|
| Layout | "Workbench": one window. The work surface is on the left and a collapsible sidebar is on the right, with the tabs State, Commands and Memory |
| Work surface | The circuit board, drawn after the assembly plan, lies dimmed in the background. It shows no activity: no LEDs and no access display. The screen and the keyboard lie on it, and a ribbon cable runs from the keyboard to connector X2 |
| Reset | A square red key in a grey housing, at its real position at the bottom left of the board. Shortcut Ctrl+R |
| Screen | 32 × 32 characters on a television set of the 1980s, seen from the front: wooden cabinet, grey front, the picture tube in a glossy black surround, on the right indicator lamps, two knobs, eight program keys, the power key and a speaker grille, all decoration and without a brand. The tube is always black, whatever the theme: a dark, slightly translucent glass (82 % opaque) through which the board shows, with a glare from the top left and darker, curved edges; the characters are opaque. Phosphor colour white (default: most Z1013 hung on a black-and-white television), green (as in the sketches) or amber. Integer or smooth scaling, counted in pixels of the display whatever its display scaling, optional glow and scan lines (the lower part of each of the 256 lines darker, as on a tube) |
| Keyboard | The original 8 × 4 foil keyboard with S1–S4. Visible at start, can be hidden; the state is saved. The PC keyboard either translates characters (default) or keeps key positions (F1–F4 = S1–S4) |
| Monitor | Only monitor 2.02 from Riesa; no switching between monitors |
| Help | The Commands tab lists the monitor commands with their syntax. Clicking a command types it into the Z1013 input line |
| Defaults | 2 MHz, 16 KB RAM. The clock can be 1, 2 or 4 MHz or unlimited; memory can be 1, 16 or 64 KB and takes effect after a reset |
| Window | Starts at a sensible size (1480 × 1100, at most 90 % of the screen). Board, screen and keyboard scale together with the window |
| Language, theme | English and German, light and dark, each following the system |

Rejected:
- a focus layout with an overlay for the state
- several windows
- the board as a sidebar tab or as a strip under the screen
- activity LEDs on the board
- monitor switching
- tracks traced from the real board (the tracks are decoration)

## Main window

From top to bottom:

1. **Toolbar:** symbols only, their names in the tooltips; buttons that belong together are joined into one bar with
   rounded ends (variant A of the proposals):
   - Pause (F5; shows continue while paused), Step (F10, one instruction while paused; the State tab and the screen
     follow at once)
   - Load program …, Save program …, Screenshot … (F12: the Z1013 screen as PNG, each pixel doubled)
   - Tape menu with a cassette symbol: file for `L`, file for `S`, rewind the file for `L`, remove both; its label
     names the chosen files ("cassette" when none is chosen and the monitor uses the real tape signal). A WAV file
     is the real tape signal: for `L` it plays from its beginning (the label shows how far), for `S` it records the
     tape output; when it cannot be saved before the tape is removed or the window closes, a dialog asks whether to
     keep or discard it
   - clock rate as a segmented control: 1 · 2 · 4 · Max, followed by "MHz"
   - on the right: only the picture (F9) and full screen (F11); keyboard on/off, sidebar on/off, Settings; About
     (an "i" in a circle, alone at the far right)
   - Only the picture hides board, television, keyboard and reset key: the picture fills the work surface on
     black, with the scaling chosen. Full screen keeps toolbar, sidebar and status bar; only F11 leaves it, as
     Esc belongs to the sidebar (search and hex bytes)
   - The symbols are drawn in `Icons` (16 × 16, no library) and take the text colour of the theme; a selected
     switch shows its symbol in the accent colour.
2. **Work area:** the board as the background, with these items on it:
   - the television set with the screen over the HF modulator, top left
   - the keyboard at the bottom right
   - the ribbon cable from X2 to the keyboard
   - the reset key with the label RESET
   - the sidebar, 420 px wide, on the right
3. **Status bar:** run state (running, paused, halted), effective clock rate and speed in percent of the original 2 MHz, frames per second, RAM
   size and monitor, keyboard input, scaling.

## Sidebar

**State:**
- CPU registers including the alternate set, IX, IY, SP, PC, I and R
- flags S Z H P/V N C as single letters
- disassembly around PC; a monitor call `RST 20h` takes the number in the byte after it and shows the name
  of the call (`RST 20h ; OUTCH`), and addresses of monitor routines and of the cells of its work area
  (0000–00FF) show their names from the monitor listing (`CALL F2F4h ; INHEX`, `LD (001Bh),HL ; ARG1`)
- memory map: RAM, free, video RAM EC00–EFFF, ROM F000–F7FF
- PIO ports A and B
- performance

**Memory:**
- an address field, jumps to 0100, the video RAM and the ROM, and "Follow PC", which keeps the PC in view
  (a jump, scrolling, selecting a byte or typing into it switches it off)
- 16 rows of 8 bytes with address and characters; the byte at PC underlined, bytes written here in orange,
  ROM and addresses without memory grey
- a clicked byte takes two hex digits and is written at once, also while the Z1013 runs; then the next byte is
  selected. Arrows move, Page Up and Page Down page, Esc drops a digit
- below: address, value in hex and decimal, the kind of memory and the name of the selected byte, if it has one

**Commands:**
- a search field
- the general form `X aaaa bbbb cccc ⏎`; `:` repeats the last parameters, `?` means error
- the commands:

| Command | Meaning |
|---|---|
| `A` | Alpha: keyboard back to its normal state (after `H`) |
| `B hadr` | Set a breakpoint in RAM; shows BP, BS and all registers |
| `C adr1 adr2 anz` | Compare two areas; Enter searches on, any other key stops |
| `D aadr eadr` | Display memory: address, 8 bytes, checksum per line |
| `E sadr` | Start a program with the registers from the save area, breakpoint active |
| `F aadr anz bb …` | Find a byte sequence, then continue as `M`; otherwise NOT FOUND |
| `G` | Continue after a breakpoint or single step |
| `H` | Hex keyboard: H to Q give 0 to 9 without shift |
| `I` | Initialise like reset, clear the register save area |
| `J sadr` | Start a program without breakpoint |
| `K aadr eadr bb` | Fill an area with bb; without parameters clear everything (then reset) |
| `L aadr eadr` | Load from tape with checksum (error: `CS<aerr`) |
| `M aadr` | View and change bytes; `R` goes back, `;` ends |
| `N` | Single step (after `B` and `E`) |
| `R rg` · `R :` | Change a register pair · show all registers |
| `S aadr eadr` | Save to tape in blocks of 32 bytes |
| `T aadr zadr anz` | Move an area; overlapping is allowed |
| `W aaaa eeee` | Set the scroll window; `EC00 F000` = whole screen |

- the S4 control keys: A alpha mode, G graphics mode, T clear screen, U Enter, P cursor left, Q cursor right

## Keyboard

Four rows of eight keys. S1 to S4 select a layer, and the active layer's labels are highlighted.

| Row | Normal | S1 | S2 |
|---|---|---|---|
| 1 | `@ A B C D E F G` | `X Y Z [ \ ] ^ _` | `x y z { \| } ~ DEL` |
| 2 | `H I J K L M N O` | `0 1 2 3 4 5 6 7` | `Space ! " # $ % & '` |
| 3 | `P Q R S T U V W` | `8 9 : ; < = > ?` | `( ) * + , - . /` |
| 4 | `S1 S2 S3 S4 ← Space → Ent` | | |

S3 gives lower case letters (`` ` a b … w``), and S4 is the control layer: row 1 gives the codes
10–17, row 2 00–07, row 3 08–0F. In the sketch the keys are #1b6e6b on a body of #2b2f34. Each key
keeps an aspect ratio of about 1.36 : 1.

## Settings dialog

The dialog has these groups:
- **Monitor:** a fixed info line "2.02 from Riesa, original 8 × 4 keyboard · built in".
- **Memory:** 1, 16 or 64 KB, default 16 KB.
- **Clock:** 1, 2, 4 MHz or unlimited, default 2 MHz.
- **Keyboard input:**
  - translate characters (recommended) or keep key positions
  - translated characters and on-screen keyboard clicks are typed at 80 ms a character, 100 ms with a shift key
  - a struck or typed key, and a PC key released in positional mode, stays down until shortly after the program has read it
    (at most a second at 2 MHz), for programs that poll the keyboard only now and then, such as Mazogs every 256 ms
  - a checkbox for the on-screen keyboard
- **Image:** colour (white by default, green, amber), scaling (integer or smooth), glow, scan lines.
- **Sound:** on or off, with a volume control (default on, 50 %). The speaker is port B bit 7 of the PIO, the tape
  output; it is silent while paused and with the unlimited clock.

The footer reads "Defaults: 16 KB, 2 MHz. The memory size takes effect after a reset." Buttons: Defaults, Cancel, Apply.
The settings, the clock rate chosen in the toolbar and the switches for keyboard, sidebar and only the picture are
kept for the next start; full screen is not.

## Board drawing

The board follows the assembly plan of the main board; its proportions are 975 : 905. Its look follows the
original boards:
- cream base #d6cd9e with tinned track bundles
- black DIP packages with the part numbers of a photographed board: a mix of DDR (U2616, U214D30, D175D,
  DL010D, DL020D, UB855D, UB880D, U2632), Soviet (К155ИР1, К555ЛА3, К555ЛА9, КР580ВА86) and imported western
  types (SN74LS257AN, SN7442AN, 74LS04, 74LS74A, 74LS93), as on the real boards
- the RAMs К565РУ3 as ceramic packages, pink with a gold lid, each with an orange disc capacitor beside it
- a metal can for the HF modulator
- the regulator MA7805 on a finned heat sink
- blue electrolytic capacitors
- grey connectors

The board is drawn in 2.5D with the light from the top left: every raised part throws a soft shadow
to the bottom right, shows a dark side face below and a highlight on its top left; the higher the
part, the longer its shadow. The board itself throws a shadow onto the work surface.

Main parts in percent of the board width and height:

| Part | x | y |
|---|---|---|
| HF modulator | 2–24 | 2–24 |
| Character ROM U2616 | 25–39 | 8–13 |
| Tape socket X5 | 0–6 | 28–38 |
| Keyboard connector X2 | 0–4 | 56–75 |
| User port X4 | 0–4 | 79–94 |
| PIO UB855D (vertical) | 13–21 | 59–81 |
| RAM, 8 × К565РУ3 in a column | 28–36 | 46–95 |
| Reset key | 5–15 | 85–96 |
| Monitor ROM U2632 (vertical) | 57–64 | 79–94 |
| CPU (vertical) | 67–75 | 76–95 |
| Regulator with heat sink | 74–94 | 43–61 |
| Quartz | 91–95 | 3–9 |
| Bus connector X1 | 95–100 | 56–99 |

## Colours of the dark theme

| Use | Colour |
|---|---|
| Window background | #16181b |
| Panels and toolbar | #1a1d21 |
| Title and status bar | #101215 |
| Lines | #22262b / #2c3036 |
| Text, secondary text | #e6e8eb, #9aa1ab |
| Accent (selection, active button) | #3fb8b0 on #1d3534 |
| Reset key | gradient #f0443f → #c8201b → #9e1612 in a housing of #bdbdb7 |
