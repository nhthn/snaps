(
~numPlayers = 3;
Server.default.options.numOutputBusChannels = ~numPlayers * 2;
)

(
Server.default.boot;
Snaps.defineSynthDefs;

~library = SnapsLibrary();
~library.loadJSON("library.json");
)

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