# Z1013

![The emulator after the monitor command D F000 F07F](docs/screenshot.png)

Emulator of the Robotron Z1013, the East German single-board home computer from VEB Robotron-Elektronik
Riesa (1985), with Java 27 and JavaFX 27.

The emulator reproduces the standard configuration: U880 CPU (Z80 compatible) at 2 MHz, 16 KB RAM,
monitor 2.02, 32 × 32 character screen and the original 8 × 4 foil keyboard.

## Requirements

JDK 27 as `JAVA_HOME` (Maven runs on it) and as a toolchain in `~/.m2/toolchains.xml` (compiling, tests, running and
packaging use it).

## Build and run

| Command | Result |
|---|---|
| `./mvnw verify` | Compiles (warnings are errors), checks the code style with Checkstyle, runs the tests, checks the Javadoc for completeness |
| `./mvnw -Pzex verify` | The same, plus the CPU exercisers ZEXDOC and ZEXALL (about a minute more) |
| `./mvnw compile exec:exec` | Starts the emulator |
| `./mvnw -Ppackage package` | Runtime image (`target/image`), application folder (`target/dist/Z1013`) and its ZIP |

## Examples

The folder `examples` is delivered with the application. The programs come from these sources; the manual and the
program cassette are those of Robotron for the Z1013:

| Source | Programs |
|---|---|
| Manual part II B | `machine-code`: Reassembler, Musikmodul, Orgel, Sirene, Zählermodul, Ohne Fleiß kein Preis |
| Manual part II B and program cassette M 0111 | `machine-code/Basic 3K`; everything in `basic-3k` except Squares |
| Program cassette M 0111 | `machine-code/KC Basic 10K`, `basic-kc/Mondlandung` |
| A Z1013 software archive | `machine-code/EDAS`, `machine-code/Mazogs` |
| Saved in the emulator with `CSAVE` | `basic-3k/Squares`, `basic-kc/Squares` |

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
jpackage requires). The property `app.version` never has the suffix and must already be the release version. To release
`1.0.0` from an up-to-date `main` without local changes (the quotes are for PowerShell):

```
./mvnw versions:set "-DnewVersion=1.0.0" "-DgenerateBackupPoms=false"
./mvnw verify
git commit -am "Release 1.0.0"
git tag v1.0.0
./mvnw versions:set "-DnewVersion=1.0.1-SNAPSHOT" "-DgenerateBackupPoms=false"
./mvnw versions:set-property "-Dproperty=app.version" "-DnewVersion=1.0.1" "-DgenerateBackupPoms=false"
git commit -am "Start development of 1.0.1"
git push origin main v1.0.0
```

The tag starts `release.yml`, which stops if the tag, the project version and `app.version` differ. It builds, tests
and publishes a GitHub release with unsigned ZIPs for Windows and Linux (x64). Afterwards, complete the release notes on
GitHub: the generated ones list only pull requests. If the workflow fails because of the code, fix it and release the
next version instead of moving the tag.

## License

[MIT License](LICENSE)
