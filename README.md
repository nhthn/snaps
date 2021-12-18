## SNAPS

SNAPS (Scale Navigator Particle System) is a SuperCollider library for creating real-time sound collages that conform to a particular key or scale. SNAPS is meant particularly to interface with the [Scale Navigator](http://www.scalenavigator.com/). It is also [Nathan Turczan's](https://www.nathanturczan.com/) personal software for electronic music performance, and it is largely built by Nathan Ho.

SNAPS requires a database of samples that have been manually tagged with pitch class information. It takes MIDI input, whose notes are interpreted as the pitch classes of the desired scale. Although this MIDI input is designed to work with the Scale Navigator, one can use any MIDI input, such as a keyboard. SNAPS then draws randomly from the sample database to produce samples whose pitch classes are the subset of the scale. Additionally, if a sample can be transposed in pitch to match the scale, SNAPS will repitch it using simple varispeed playback to make it in key. If the scale changes, SNAPS does something special: sample playback rates are changed to match the new scale, but with slow portamento. This lends a unique effect where a scale "melts" into another.

SNAPS is structured more as a library than a complete instrument. The file `nt.scd` is an example of SNAPS in practice, mapping SNAPS's various parameters to a MIDI interface. Edit `config.json` to map MIDI controls and select sample categories.

### Installation

To install:

- Launch SuperCollider IDE.
- Type `Platform.userExtensionDir` and hit Shift+Enter. This should print a path to the post window.
- Open a terminal and `cd` to `Platform.userExtensionDir`.
- From here, either move the SNAPS directory to the extensions directory, or use a symbolic link.
- In SuperCollider IDE, click on Language -> Reboot Interpreter.
