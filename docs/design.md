# User interface design

## Decisions

| Topic | Decision |
|---|---|
| Layout | One window: the work surface on the left, a collapsible sidebar on the right |
| Work surface | The circuit board lies dimmed in the background and shows no activity. Screen and keyboard lie on it and scale together with it |
| Reset | The red key at its real position on the board |
| Screen | A television set of the 1980s; all its controls are decoration, without a brand. The tube is always black, whatever the theme. White is the default phosphor colour, as most Z1013 hung on a black-and-white television |
| Keyboard | The original foil keyboard. The PC keyboard translates characters (default) or keeps key positions |
| Monitor | Only monitor 2.02 from Riesa |
| Language, theme | English and German, light and dark, each following the system |
| Full screen | Only F11 leaves it, as Esc belongs to the sidebar |
| Recordings | A recording that cannot be saved is kept until the user discards it |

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
