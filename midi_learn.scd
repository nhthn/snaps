(
MIDIFunc.cc({ |value, number, channel, source|
	"MIDI CC message: number = %, value = %".format(number, value).postln;
});

MIDIFunc.noteOn({ |value, number, channel, source|
	"MIDI note on message: number = %, value = %".format(number, value).postln;
});

MIDIFunc.noteOff({ |value, number, channel, source|
	"MIDI note off message: number = %, value = %".format(number, value).postln;
});
)