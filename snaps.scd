(
Server.default.boot;
Snaps.defineSynthDefs;

~library = SnapsLibrary();
~library.loadJSON("library.json".resolveRelative);
~library.loadCategory(\lyre_short);
~library.loadCategory(\tom);

~clock = TempoClock(60 / 60);
)


(
MIDIClient.init;
MIDIIn.connect(0, MIDIIn.findPort("change", "this"));
)

SnapsMIDI(~player, 0);

(
var player;
~player = player = SnapsPlayer(~library);
player.channelOffset = 0;
player.scale = [0, 2, 4, 5, 7, 9, 11];
player.maxParticles = 10;
player.particlesPerSecond = 5;
player.weights = (feldman_violin: 1);
player.play;
)

(
var player;
~player = player = SnapsLoopPlayer(~library);
player.channelOffset = 0;
player.scale = [0, 2, 4, 5, 7, 9, 11];
player.category = \latinchordloops;
player.play;
)

(
var player;
~player = player = SnapsAlphanumericPlayer(~library);
player.channelOffset = 0;
player.scale = [0, 2, 4, 5, 7, 9, 11];
player.category = \lyre_short;
player.rhythmKnobPosition = 0.0;
player.maxParticles = 100;
player.play(~clock);
)

(
var player;
~player = player = SnapsAlphanumericPlayer(~library);
player.channelOffset = 0;
player.scale = [0, 2, 4, 5, 7, 9, 11];
player.category = \lyre_short;
player.rhythmKnobPosition = 0.0;
player.maxParticles = 100;
player.play(~clock);
)