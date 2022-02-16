(
~config = "config.json".resolveRelative.parseYAMLFile;
~numPlayers = ~config["players"].size + ~config["loopPlayers"].size;
Server.default.options.memSize =  8192 * 16; // memSize is 8192 by default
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
~srcID = MIDIClient.sources.detect { |e| e.device.containsi("MIDI Mix") }.uid;
)

Server.default.options.memSize.postln;

(
~scaleNavigatorMidiChannel = 5;
~players = ~config["players"].size.collect { |i|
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
				"stop".postln;
			} {
				player.play;
				"play".postln;
			};
		});
	}, playerConfig["startStopMidiNote"].asInteger, 0, ~srcID);
	MIDIFunc.cc({ |val, num, chan, source|
		player.particlesPerSecond = val.linlin(0, 127, 0.5, 8);
	}, playerConfig["particlesPerSecondCC"].asInteger, 0, ~srcID);
	MIDIFunc.cc({ |val, num, chan, source|
		player.maxParticles = val.linlin(0, 127, 1, 40).floor;
	}, playerConfig["maxParticlesCC"].asInteger, 0, ~srcID);
	MIDIFunc.cc({ |val, num, chan, source|
		player.weights = ();
		player.weights[playerConfig["categories"][0].asSymbol] = val.linlin(0, 127, 1, 0);
		player.weights[playerConfig["categories"][1].asSymbol] = val.linlin(0, 127, 0, 1);
	}, playerConfig["categoriesCC"].asInteger, 0, ~srcID);
};

~loopPlayers = ~config["loopPlayers"].size.collect { |i|
	var timer;
	var playerConfig = ~config["loopPlayers"][i];
	var loopPlayer;
	loopPlayer = SnapsLoopPlayer(~library);
	loopPlayer.channelOffset = i * 2;

	~library.loadCategory(playerConfig["category"]);

	SnapsMIDI(loopPlayer, ~scaleNavigatorMidiChannel);

	MIDIFunc.noteOn({
		if (timer.notNil) {
			timer.cancel;
		};
		timer = CancellableTimer(0.05, {
			if (loopPlayer.playing) {
				loopPlayer.stop;
				"stop".postln;
			} {
				loopPlayer.play;
				"play".postln;
			};
		});
	}, playerConfig["startStopMidiNote"].asInteger, 0, ~srcID);
	MIDIFunc.cc({ |val, num, chan, source|
		player.index = val.linlin(0, 127, 0, 1);
	}, playerConfig["indexCC"].asInteger, 0, ~srcID);
};
)