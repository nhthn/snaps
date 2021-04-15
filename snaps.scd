(
~numPlayers = 3;
Server.default.options.numOutputBusChannels = ~numPlayers * 2;
)

Server.default.boot;
Snaps.defineSynthDefs;

~library = SnapsLibrary();

~library.loadNTStyle(\rhcp, "~/music/samples/rhcp/".standardizePath);
~library.loadNTStyle(\long_drones, "~/music/samples/long_drones/".standardizePath);
~library.loadNTStyle(\violin, "~/music/samples/feldman_violin".standardizePath);
~library.loadNTStyle(\feldpiano, "~/music/samples/feldman_piano".standardizePath);
~library.loadNTStyle(\ilyaf, "~/music/samples/ilyaf/".standardizePath);
~library.loadNTStyle(\baritone, "~/music/samples/baritone_vowels/".standardizePath);
~library.loadNTStyle(\godette, "~/music/samples/godette-samples/".standardizePath);
~library.loadNTStyle(\cream, "~/music/samples/whiteroom/".standardizePath);
~library.loadNTStyle(\strings, "~/music/samples/strings_misc".standardizePath);
~library.loadNTStyle(\gong, "~/music/samples/gong".standardizePath);
~library.loadNTStyle(\wildrose, "~/music/samples/wildrose".standardizePath);
~library.loadNTStyle(\horns, "~/music/samples/holst_horns".standardizePath);
~library.loadNTStyle(\piano, "~/music/samples/piano_misc".standardizePath);
~library.loadNTStyle(\yoshimatsu, "~/music/samples/yoshimatsu_strings".standardizePath);
~library.loadNTStyle(\flute, "~/music/samples/flute".standardizePath);
~library.loadNTStyle(\voice, "~/music/samples/voice".standardizePath);
~library.loadNTStyle(\reed, "~/music/samples/reed".standardizePath);
~library.loadNTStyle(\bassflute, "~/music/samples/bassflute".standardizePath);
~library.loadNTStyle(\enosynth, "~/music/samples/eno_synth".standardizePath);
~library.loadNTStyle(\trills, "~/music/samples/trills".standardizePath);
~library.loadNTStyle(\guitar, "~/music/samples/guitar".standardizePath);
~library.loadNTStyle(\bells, "~/music/samples/prayerbowls".standardizePath);
~library.loadNTStyle(\tak, "~/music/samples/takemitsu".standardizePath);

(
~players = ~numPlayers.collect { SnapsPlayer(~library) };
~players.do { |player, i|
	player.channelOffset = i * 2;
	player.scale = [0, 2, 4, 5, 7, 9, 11];
	player.maxParticles = 1;
	player.particlesPerSecond = 5;
	player.play;
};
)

(
~players[0].weights = (
	rhcp: 0,
	ilyaf: 0,
	baritone: 0.01,
	violin: 1,
	cream: 0,
	strings: 1,
	yoshimatsu: 1,
	long_drones: 1,
	wildrose: 0,
	piano: 0,
	feldpiano: 1,
	gong: 0.1,
	voice:0,
	flute:0,
	reed:0,
	bassflute:0.5,
	enosynth:0,
	godette:0,
	horns:1,
	trills:0,
	guitar:0,
	bells:2,
	tak:1
);
)

(
MIDIClient.init;
MIDIIn.connect(0, MIDIIn.findPort("IAC Driver", "INTERSTICES"));
)

(
var channel = 6;
~players.do { |player|
	SnapsMIDI(player, channel - 1);
};
)