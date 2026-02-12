(
~config = "config.json".resolveRelative.parseYAMLFile;
~numPlayers = ~config["players"].size + ~config["alphanumericPlayers"].size + ~config["loopPlayers"].size;
Server.default.options.memSize =  8192 * 32; // memSize is 8192 by default
Server.default.options.maxNodes = 32768;
Server.default.options.device = ~config["device"];
Server.default.options.numOutputBusChannels = ~numPlayers * 2;
)

(
Server.default.boot;
Snaps.defineSynthDefs;
~library = SnapsLibrary();
~library.loadJSON("library.json".resolveRelative);
)

(
MIDIClient.init;
MIDIIn.connectAll;
~srcID = MIDIClient.sources.detect { |e| e.device.containsi("MIDI Mix") };
if (~srcID.notNil) {
	~srcID = ~srcID.uid;
	"Found MIDI Mix (srcID: %)".format(~srcID).postln;
} {
	"Warning: MIDI Mix not found. Connect it and re-run this block.".postln;
};

  ////////////////////////////////////////////////
  // CLEAR ALL MIDIMix BUTTON LEDS AT STARTUP   //
  ////////////////////////////////////////////////

~midimixOut = MIDIOut.newByName("MIDI Mix", "MIDI Mix");
if(~midimixOut.isNil) {
    "[Snaps] Warning: could not open MIDI Mix for LED feedback".postln;
} {
    24.do { |n|
        ~midimixOut.noteOn(0, n, 0);  // LED off
    };
    "Cleared all MIDIMix LEDs".postln;
};
)

// Run this to print all MIDI messages to the post window.
MIDIFunc.trace(true);
// Run this to stop.
MIDIFunc.trace(false);


(
var channelOffset, setTempo, rhythms, initialScale, baseTempo, tempoFactor;

baseTempo = 60 / 60;
tempoFactor = 1.0;
~clock = TempoClock(baseTempo);

setTempo = { |bpm|
	baseTempo = bpm / 60;
	~clock.tempo = baseTempo * tempoFactor;
};

initialScale = (0..11);

channelOffset = 0;

rhythms = ~config["rhythms"].collect { |rhythm|
	rhythm.collect { |duration|
		duration.asInteger;
	};
};

~loopPlayers = ~config["loopPlayers"].size.collect { |i|
	var timer, startNote;
	var playerConfig = ~config["loopPlayers"][i];
	var loopPlayer, category, midiChannel;

	loopPlayer = SnapsLoopPlayer(~library);
	loopPlayer.scale = initialScale;
	loopPlayer.channelOffset = channelOffset;
	channelOffset = channelOffset + 2;
	category = playerConfig["category"].asSymbol;

	~library.loadCategory(category);
	loopPlayer.category = category;

	midiChannel = playerConfig["MidiChannel"].asInteger;
	SnapsMIDI(loopPlayer, midiChannel);

	startNote = playerConfig["startStopMidiNote"].asInteger;

	MIDIFunc.noteOn({
		if (timer.notNil) {
			timer.cancel;
		};
		timer = CancellableTimer(0.05, {
			if (loopPlayer.playing) {
				loopPlayer.stop;
				"stop".postln;
				if(~midimixOut.notNil) {
					// LED off
					~midimixOut.noteOn(0, startNote, 0);
				};
			} {
				loopPlayer.play;
				"play".postln;
				if(~midimixOut.notNil) {
					// LED on
					~midimixOut.noteOn(0, startNote, 127);
				};
			};
		});
	}, startNote, 0, ~srcID);

	MIDIFunc.noteOn({
		loopPlayer.reRandomize;
	}, playerConfig["reRandomizeMidiNote"].asInteger, 0, ~srcID);
	loopPlayer;
};

~alphanumericPlayers = ~config["alphanumericPlayers"].size.collect { |i|
	var timer, startNote;
	var playerConfig = ~config["alphanumericPlayers"][i];
	var player, category, midiChannel;

	player = SnapsAlphanumericPlayer(~library);
	player.scale = initialScale;
	player.rhythms = rhythms;
	player.channelOffset = channelOffset;
	channelOffset = channelOffset + 2;
	category = playerConfig["category"].asSymbol;

	~library.loadCategory(category);
	player.category = category;

	midiChannel = playerConfig["MidiChannel"].asInteger;
	SnapsMIDI(player, midiChannel);

	startNote = playerConfig["startStopMidiNote"].asInteger;

	MIDIFunc.noteOn({
		if (timer.notNil) {
			timer.cancel;
		};
		timer = CancellableTimer(0.05, {
			if (player.playing) {
				player.stop;
				"stop".postln;
				if(~midimixOut.notNil) {
					// LED off
					~midimixOut.noteOn(0, startNote, 0);
				};
			} {
				player.play(~clock);
				"play".postln;
				if(~midimixOut.notNil) {
					// LED on
					~midimixOut.noteOn(0, startNote, 127);
				};
			};
		});
	}, startNote, 0, ~srcID);

	MIDIFunc.cc({ |val, num, chan, source|
		player.rhythmKnobPosition = val.linlin(0, 127, 0, 1);
	}, playerConfig["rhythmCC"].asInteger, 0, ~srcID);

	MIDIFunc.cc({ |val, num, chan, source|
		player.maxParticles = val.linlin(0, 127, 1, 40).floor;
	}, playerConfig["maxParticlesCC"].asInteger, 0, ~srcID);
	player;
};

~oneShotPlayers = ~config["players"].size.collect { |i|
	var timer, startNote;
	var playerConfig = ~config["players"][i];
	var player, midiChannel;

	player = SnapsPlayer(~library);
	player.scale = initialScale;
	player.rhythms = rhythms;
	player.channelOffset = channelOffset;
	channelOffset = channelOffset + 2;
	player.weights = ();

	playerConfig["categories"].do { |category|
		~library.loadCategory(category.asSymbol);
	};

	midiChannel = playerConfig["MidiChannel"].asInteger;
	SnapsMIDI(player, midiChannel);

	startNote = playerConfig["startStopMidiNote"].asInteger;

	MIDIFunc.noteOn({
		if (timer.notNil) {
			timer.cancel;
		};
		timer = CancellableTimer(0.05, {
			if (player.playing) {
				player.stop;
				"stop".postln;
				if(~midimixOut.notNil) {
					// LED off
					~midimixOut.noteOn(0, startNote, 0);
				};
			} {
				player.play(~clock);
				"play".postln;
				if(~midimixOut.notNil) {
					// LED on
					~midimixOut.noteOn(0, startNote, 127);
				};
			};
		});
	}, startNote, 0, ~srcID);

	MIDIFunc.cc({ |val, num, chan, source|
		player.rhythmKnobPosition = val.linlin(0, 127, 0, 1);
	}, playerConfig["rhythmCC"].asInteger, 0, ~srcID);

	MIDIFunc.cc({ |val, num, chan, source|
		player.maxParticles = val.linlin(0, 127, 1, 40).floor;
	}, playerConfig["maxParticlesCC"].asInteger, 0, ~srcID);

	MIDIFunc.cc({ |val, num, chan, source|
		player.weights = ();
		player.weights[playerConfig["categories"][0].asSymbol] = val.linlin(0, 127, 1, 0);
		player.weights[playerConfig["categories"][1].asSymbol] = val.linlin(0, 127, 0, 1);
	}, playerConfig["categoriesCC"].asInteger, 0, ~srcID);
	player;
};

MIDIFunc.cc({ |val, num, chan, source|
	var steps;
	steps = val.linlin(0, 127, -8, 8).round;  // map CC → transpose steps; tweak range if you want
	"Global transpose steps: %".format(steps).postln;
	Snaps.globalTransposition = steps;

	[~loopPlayers, ~alphanumericPlayers, ~oneShotPlayers].do { |group|
		group.do { |player|
			if(player.notNil and: { player.respondsTo(\particles) }) {
				player.particles.setGlobalTransposition;
			};
		};
	};
}, 60, 0, ~srcID);

MIDIFunc.cc({ |val, num, chan, source|
	var bpm;
	bpm = val.linlin(0, 127, 20, 180);
	"Set BPM to % (base)".format(bpm).postln;
	setTempo.(bpm);
}, ~config["bpmCC"].asInteger, 0, ~srcID);

MIDIFunc.cc({ |val, num, chan, source|
    var factors, idx, factor, fracString, bpm;

    // Discrete musical ratios
    factors = [1/4, 1/2, 5/8, 4/6, 3/4, 5/6, 1, 9/8, 5/4, 4/3, 3/2, 5/3, 2];

    // Force integer
    idx = (val.linlin(0, 127, 0, factors.size - 0.0001)).floor.asInteger;

    factor = factors[idx];

    // Pretty-printed fractions
    fracString = [
        "1/4", "1/2", "5/8", "2/3", "3/4", "5/6", "1",
        "9/8", "5/4", "4/3", "3/2", "5/3", "2"
    ][idx];

    tempoFactor = factor;
    ~clock.tempo = baseTempo * tempoFactor;

    bpm = (baseTempo * 60).round(0.1);

    "BPM % * % = %"
        .format(
            bpm,
            fracString,
            ((~clock.tempo * 60).round(0.1))
        )
        .postln;

}, 56, 0, ~srcID);



// ------------------------------------------------------------
// Global Humanize Timing — CC 52
// Stores a 0.0–1.0 value. No behavior added yet.
// ------------------------------------------------------------
MIDIFunc.cc({ |val, num, chan, source|
    var amt;
    amt = val.linlin(0, 127, 0.0, 1.0);
    Snaps.humanizeAmount = amt;
	"Humanize amount: %".format(Snaps.humanizeAmount).postln;
}, 52, 0, ~srcID);
)
