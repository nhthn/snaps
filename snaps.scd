Server.default.boot;
Snaps.defineSynthDefs;

~library = SnapsLibrary();

~library.loadNTStyle("~/music/samples/feldman_violin".standardizePath, "feldman_violin.json");
~library.loadNTStyle("~/music/samples/sample-laboratory-master".standardizePath, "samples_data.json");

~player = SnapsPlayer(~library);
~player.play;

// You can edit these and re-run them while playing.
(
~player.scale = [0, 2, 4, 5, 7, 9, 11];
~player.maxParticles = 5;
~player.particlesPerSecond = 1;
)

MIDIClient.init;
MIDIIn.connect(0, MIDIIn.findPort("Oxygen 49", "Oxygen 49 MIDI 1"));

SnapsMIDI(~player);