# 3K BASIC

`Basic 3K.z80` is the BASIC interpreter supplied with the Z1013, "robotron Z1013 BASIC 3.01".
It is a Tiny BASIC: it handles whole numbers only, 26 variables, one array and short strings,
and it takes 3 KB of memory (0100–0BFF).

## Loading and starting

1. **Load program …** `machine-code/Basic 3K.z80`, then **Start**, or type `J 100` in the monitor.
   `J 100` initialises the interpreter and clears the program.
2. The interpreter shows `READY` and the prompt `>`.
3. `BYE` goes back to the monitor (it shows `?` and its prompt `#`). `J 103` returns to BASIC and
   keeps the program.

## Entering programs

A line that begins with a number is stored. The same number again replaces the line, and the
number alone deletes it. A line without a number runs at once, for example `PRINT 3*4`.

Several statements in one line are separated by `;`:

```
10 A=3;B=A*2;PRINT A,B
```

Keywords may be shortened with a full stop: `P.` for `PRINT`, `F.` for `FOR`, `T.` for `TO`,
`N.` for `NEXT`, `G.` for `GOTO`, `L.` for `LIST`.

## Numbers and variables

- Whole numbers from -32767 to 32767; division drops the remainder (`7/2` is 3).
- Variables `A` to `Z`, one letter each.
- One array, `@(n)`, from `@(0)` up to the free memory.
- Operators: `+ - * /`, comparisons `= # < > <= >=` (`#` is "not equal"), which give 1 or 0.
- `HEX(FF)` reads a hexadecimal number (255).

## Commands

| Command | Effect |
|---|---|
| `RUN` | runs the program |
| `LIST`, `LIST n` | lists the program, from line `n` on |
| `NEW` | deletes the program |
| `CSAVE "name"` | saves the program on tape |
| `CLOAD` | loads the next program from tape and shows its name |
| `END n` | sets the end of memory for BASIC (`SORRY` if it is too low) |
| `BYE` | back to the monitor |

## Statements

| Statement | Effect |
|---|---|
| `LET A=…` or `A=…` | assigns a value |
| `PRINT …` | prints numbers and strings in `"…"` or `'…'`, separated by `,`; a `,` at the end keeps the line open; `#n` sets the width for numbers (default 6) |
| `INPUT A`, `INPUT "text"A` | reads a number; the prompt is the text or the variable name with `:` |
| `IF condition statement` | runs the statement if the condition is not 0: `IF A>5 PRINT "GROSS"` |
| `GOTO n`, `GOSUB n`, `RETURN` | jumps; `n` may be an expression |
| `FOR I=a TO b STEP c` … `NEXT I` | loop |
| `REM …` | comment |
| `STOP` | ends the program |
| `TAB(n)` | prints `n` spaces |
| `BYTE(n)`, `WORD(n)` | prints `n` as two or four hexadecimal digits |
| `OUTCHAR n` | prints the character with code `n` |
| `I$(adr)`, `O$(adr)` | reads a line of text into memory at `adr`, prints the text stored there |
| `POKE adr,n` | writes a byte to memory |
| `CALL adr` | calls a machine code routine |
| `OUT(port)=n` | writes to a port |

## Functions

| Function | Value |
|---|---|
| `RND(n)` | random number from 1 to `n` |
| `ABS(n)` | absolute value |
| `PEEK(adr)` | byte in memory |
| `IN(port)` | byte from a port |
| `INCHAR` | waits for a key and gives its code |
| `SIZE` | free memory for the program in bytes |
| `TOP` | first free address after the program |

## Error messages

The faulty line is shown with a `?` where the interpreter stopped.

| Message | Meaning |
|---|---|
| `WHAT?` | not understood: a mistyped keyword, or a variable name with more than one letter |
| `HOW?` | not possible: a number out of range, division by 0, or a line that does not exist |
| `SORRY` | not enough memory |

## Memory

The program lies from 1152H on, with a work area before it: 1000H–1151H holds the stack, the
variables `A` to `Z` and the end of the program. `CSAVE` saves from 1000H, so a program loaded
with `CLOAD` brings its end address along. Each line is stored as its number (2 bytes), its text
and a carriage return.

## Typing

While `INPUT` waits, the interpreter changes the monitor's keyboard table: digits come without a
shift key. The emulator takes this into account when it translates PC keys.

## Example

```
10 REM QUADRATE
20 FOR I=1 TO 5
30 PRINT I,I*I
40 NEXT I
50 INPUT "ZAHL"N
60 PRINT "DOPPELT",N*2
```

`RUN` prints the squares of 1 to 5, asks `ZAHL:` and prints twice the number typed.

The BASIC programs in `basic-3k` are loaded with `CLOAD` after choosing them under **Tape** for
`L`.
