# ZEXDOC and ZEXALL

Z80 instruction set exercisers by Frank D. Cringle, used by the tests to check the CPU emulation.
`zexdoc.com` compares the documented flags only, `zexall.com` also the undocumented flags 3 and 5.
Both are CP/M programs: they are loaded at 0100 and print through BDOS calls at 0005.

The binaries and their sources (`zexdoc.z80`, `zexall.z80`) come from YAZE-AG 2.51.3 by Andreas
Gerlich (https://agl.yaze-ag.de/). They are licensed under the GNU General Public License v2.0
(`LICENSE`), not under the license of this project.
