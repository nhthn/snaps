(
~config = "config.json".resolveRelative.parseYAMLFile;
~numPlayers = ~config["players"].size;
Server.default.options.device = "Loopback Audio";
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
MIDIIn.connect(0, MIDIIn.findPort("IAC Driver", "INTERSTICES"));
MIDIIn.connect(0, MIDIIn.findPort("MIDI Mix", "MIDI Mix"));
MIDIIn.connectAll;
)

(
~scaleNavigatorMidiChannel = 5;
~players = ~numPlayers.collect { |i|
	var timer;
	var playerConfig = ~config["players"][i];
	var player;
	player = SnapsPlayer(~library);
	player.channelOffset = i * 2;
	player.weights = ();

	playerConfig["categories"].do { |category|
		~library.loadCategory(category.asSymbol);
	};

	SnapsMIDI(player, ~scaleNavigatorMidiChannel);

	MIDIFunc.noteOn({
		if (timer.notNil) {
			timer.cancel;
		};
		timer = CancellableTimer(0.05, {
			if (player.playing) {
				player.stop;
			} {
				player.play;
			};
		});
	}, playerConfig["startStopMidiNote"].asInteger);
	MIDIFunc.cc({ |val, num, chan, source|
		player.particlesPerSecond = val.linlin(0, 127, 0.5, 8);
	}, playerConfig["particlesPerSecondCC"].asInteger);
	MIDIFunc.cc({ |val, num, chan, source|
		player.maxParticles = val.linlin(0, 127, 1, 40).floor;
	}, playerConfig["maxParticlesCC"].asInteger);
	MIDIFunc.cc({ |val, num, chan, source|
		player.weights = ();
		player.weights[playerConfig["categories"][0].asSymbol] = val.linlin(0, 127, 1, 0);
		player.weights[playerConfig["categories"][1].asSymbol] = val.linlin(0, 127, 0, 1);
	}, playerConfig["categoriesCC"].asInteger);
};
)