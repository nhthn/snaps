(
Server.default.boot;
Snaps.defineSynthDefs;

~library = SnapsLibrary();
~library.loadJSON("library.json".resolveRelative);
~library.loadCategory(\feldman_violin);
)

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
MIDIClient.init;
MIDIIn.connect(0, MIDIIn.findPort("change", "this"));
)

SnapsMIDI(~player, 0);



(
var player;
~player = player = SnapsLoopPlayer(~library);
player.channelOffset = 0;
player.scale = [0, 2, 4, 5, 7, 9, 11];
player.category = \feldman_violin;
player.play;
)

~player.stop;