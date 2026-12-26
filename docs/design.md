# User interface design

## Decisions

| Topic | Decision |
|---|---|
| Layout | "Workbench": one window. The work surface is on the left and a collapsible sidebar is on the right, with the tabs State, Commands and Memory |
| Work surface | The circuit board, drawn after the assembly plan, lies dimmed in the background. It shows no activity: no LEDs and no access display. The screen and the keyboard lie on it, and a ribbon cable runs from the keyboard to connector X2 |
| Reset | A square red key in a grey housing, at its real position at the bottom left of the board. Shortcut Ctrl+R |
| Screen | 32 × 32 characters on a television set of the 1980s, seen from the front: wooden cabinet, grey front, the picture tube in a glossy black surround, on the right indicator lamps, two knobs, eight program keys, the power key and a speaker grille, all decoration and without a brand. The tube is always black, whatever the theme: a dark, slightly translucent glass (82 % opaque) through which the board shows, with a glare from the top left and darker, curved edges; the characters are opaque. Phosphor colour white (default: most Z1013 hung on a black-and-white television), green or amber. Integer or smooth scaling, counted in pixels of the display whatever its display scaling, optional glow and scan lines (the lower part of each of the 256 lines darker, as on a tube) |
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

- Toolbar: symbols only, their names in the tooltips; buttons that belong together are joined into one bar with rounded
  ends. The symbols are drawn in `Icons` (16 × 16, no library) and take the text colour of the theme; a selected switch
  shows its symbol in the accent colour.
- Only the picture (F9) hides board, television, keyboard and reset key: the picture fills the work surface on black.
  Full screen keeps toolbar, sidebar and status bar; only F11 leaves it, as Esc belongs to the sidebar.
- The sidebar is 420 px wide. Bytes typed into the Memory tab are written at
  once, also while the Z1013 runs.
- A WAV file as tape is the real tape signal; other files are copied at once by the monitor commands `L` and `S`. A
  recording that cannot be saved is kept until the user discards it.
- "Follow PC" in the Memory tab is switched off by a jump, scrolling, selecting a byte or typing into it.

## Keyboard

Four rows of eight keys. S1 to S4 select a layer, and the active layer's labels are highlighted.

| Row | Normal | S1 | S2 |
|---|---|---|---|
| 1 | `@ A B C D E F G` | `X Y Z [ \ ] ^ _` | `x y z { \| } ~ DEL` |
| 2 | `H I J K L M N O` | `0 1 2 3 4 5 6 7` | `Space ! " # $ % & '` |
| 3 | `P Q R S T U V W` | `8 9 : ; < = > ?` | `( ) * + , - . /` |
| 4 | `S1 S2 S3 S4 ← Space → Ent` | | |

S3 gives lower case letters (`` ` a b … w``), and S4 is the control layer: row 1 gives the codes
10–17, row 2 00–07, row 3 08–0F. The keys are #1b6e6b on a body of #2b2f34. Each key
keeps an aspect ratio of about 1.36 : 1.

## Input and sound

- Translated characters and on-screen keyboard clicks are typed at 80 ms a character, 100 ms with a shift key.
- A struck or typed key, and a PC key released in positional mode, stays down until shortly after the program has read
  it (at most a second at 2 MHz), for programs that poll the keyboard only now and then.
- The speaker is port B bit 7 of the PIO, the tape output; it is silent while paused and with the unlimited clock.
- Settings and switches are kept for the next start; full screen is not.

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
