# EDAS – editor and assembler

`EDAS.z80` is the Robotron editor/assembler "robotron Z 1013 EDAS 01.01". It keeps assembler
source in memory, line by line, translates it into machine code and starts it. It occupies
2800–3CDF and needs a Z1013 with 16 KB of RAM or more.

## Loading and starting

1. **Load program …** `machine-code/EDAS.z80`, then **Start**, or type `J 2800` in the monitor.
2. EDAS asks `NEUSTART (J):`. The first time, answer `J`: this clears the text buffer and sets up
   the memory areas. Any other key keeps the source already in memory. Use it when you come back
   to EDAS.
3. The prompt is `+`. EDAS now waits for a command or a source line.

## Memory areas

| Area | Default | Holds |
|---|---|---|
| TB (text buffer) | 0C00–27FF | the source lines |
| MC (machine code) | 0200–0BFF | the translated program, which `RUN` starts at its beginning |

`ASGN` shows each area as `start-end of what is used,last address`, for example `TB (0C00-0C1B,27FF):`.
Type new addresses, or press Enter to keep them.

## Entering source

A line that begins with a line number goes into the text buffer. Typing the same number again
replaces that line; lines are kept in the order of their numbers. A line without a number is
taken as a command.

```
number  [label:]  mnemonic  [operands]  [;comment]
```

- **Labels** have up to 5 letters and digits, followed by a colon. Register names such as `L` or
  `HL` cannot be labels.
- **Numbers** are decimal (`1234`), or hexadecimal with `H` (`41H`). A hexadecimal number that
  begins with a letter needs a leading 0 (`0F000H`).
- **Characters** and strings go in apostrophes: `LD A,'X'`, `DB 'HALLO'`.
- **Expressions** combine numbers and labels with `+` and `-`; `#` is the address of the current
  instruction.
- **Comments** after `;` are allowed but not stored, so they do not appear in `LIST`.

Mistakes are reported right after the line, between `+` signs. The line is still stored:
retype it with the same number to correct it.

| Message | Meaning |
|---|---|
| `+MNE+` | unknown mnemonic |
| `+OPD+` | wrong operand, also a jump distance out of range when translating |
| `+SYM+` | wrong label, for example one that is too long |
| `+NDS+` | label not defined, when translating |

When translating, EDAS shows the faulty line above the message.

## Mnemonics

EDAS uses the Robotron mnemonics of the U880 (the Z80 of the GDR). Most instructions are written
as for the Z80 (`LD`, `ADD`, `INC`, `PUSH`, `LDIR`, `DJNZ`, `RST 20H`, …), but conditions are part
of the mnemonic:

| Z80 | EDAS |
|---|---|
| `JP nn` | `JMP nn` |
| `JP Z,nn` / `NZ` / `C` / `NC` / `PE` / `PO` / `P` / `M` | `JPZ` / `JPNZ` / `JPC` / `JPNC` / `JPPE` / `JPPO` / `JPP` / `JPM` |
| `CALL Z,nn` … | `CAZ` / `CANZ` / `CAC` / `CANC` / `CAPE` / `CAPO` / `CAP` / `CAM` |
| `RET Z` … | `RZ` / `RNZ` / `RC` / `RNC` / `RPE` / `RPO` / `RP` / `RM` |
| `JR e` / `JR Z,e` / `NZ` / `C` / `NC` | `JR` / `JRZ` / `JRNZ` / `JRC` / `JRNC` |
| `CP r` | `CMP r` |
| `EX AF,AF'` | `EXAF` |
| `IM 0` / `IM 1` / `IM 2` | `IM0` / `IM1` / `IM2` |
| `IN A,(n)` / `OUT (n),A` | `IN n` / `OUT n` |

**Relative jumps** (`JR`, `JRZ`, …, `DJNZ`) take the distance, not the target. Write the target
minus the current address: `JRNZ LOOP-#`.

**Directives:**

| Directive | Meaning |
|---|---|
| `ORG adr` | translate the following lines for address `adr` |
| `name: EQU value` | gives the label a value |
| `DB n,…` | bytes, also strings: `DB 'HALLO'` |
| `DA nn` | a 16-bit word (the Z80's `DW`) |
| `PN name` | names the program |
| `END` | end of the source |

`DS` is not a directive here: it is a command, even in a numbered line.

## Commands

| Command | Effect |
|---|---|
| `LIST`, `LIST n`, `LIST n,m` | lists all lines, line `n`, or lines `n` to `m` |
| `KILL`, `KILL n`, `KILL n,m` | deletes all lines (the whole text), line `n`, or lines `n` to `m` |
| `STEP n` | renumbers all lines in steps of `n` (10, 20, 30, … with `STEP 10`) |
| `RUN` | translates the text into the MC area and starts it there |
| `ADDR expr` | translates the text and shows the address of a label or expression, such as `ADDR LOOP` or `ADDR LOOP+2` |
| `ASGN` | shows and changes the memory areas |
| `DR` | shows the registers |
| `SAVE` | saves the text on tape under a name (`filename:`) |
| `LOAD` | loads a text saved with `SAVE` (`filename:`) |
| `CM` | back to the monitor (it shows `?` and its prompt `#`) |

`MCSV` (save machine code), `READ` and `WRIT` (asks `DEVICE (C/(S)):`), and `DS` are also commands.
They have not been tried in the emulator.

A program can end with `JMP 2800H`. EDAS then asks `NEUSTART (J):` again, and `N` keeps the
source. A program that ends with `RET` returns to the monitor instead.

## Tape

`SAVE` and `LOAD` use the monitor's tape routines, so the emulator's **Tape** menu works as for
`S` and `L`. Choose a file for `S` before `SAVE` and a file for `L` before `LOAD`. The text is
saved as two recordings, the name and then the text. Saved to one file, both are read back by one
`LOAD`.

## Example

Prints `HALLO` and the alphabet, then returns to EDAS:

```
10 START: RST 20H
20 DB 2
30 DB 'HALLO'
40 DB 8DH
50 LD A,41H
60 LOOP: RST 20H
70 DB 0
80 INC A
90 CMP 5BH
100 JRNZ LOOP-#
110 JMP 2800H
```

`RST 20H` followed by a byte calls the monitor. `DB 2` (PRST7) prints the text that follows up to
a character with bit 7 set: `8DH` is the carriage return with bit 7. `DB 0` (OUTCH) prints the
character in `A`.

Type `RUN`: the screen shows `HALLO` and `ABCDEFGHIJKLMNOPQRSTUVWXYZ`, then `NEUSTART (J):`.
Answer `N`, and `LIST` shows the source again. `ADDR LOOP` gives `020AH`. The program starts at
0200, the beginning of the MC area. From the monitor, `J 200` runs it again.
