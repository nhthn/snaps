Server.default.boot;
Snaps.defineSynthDefs;

~library = SnapsLibrary();

~library.loadNTStyle(\rhcp, "~/git/samples/rhcp/".standardizePath, "rhcp_samples.json");
~library.loadNTStyle(\ilyaf, "~/git/samples/ilyaf/".standardizePath, "ilyaf_samples.json");
~library.loadNTStyle(\baritone, "~/git/samples/baritone_vowels/".standardizePath, "baritone_vowels_data.json");

~player = SnapsPlayer(~library);
~player.play;

// You can edit these and re-run them while playing.
~player.scale = [0, 2, 4, 5, 7, 9, 11];
~player.maxParticles = 5;
~player.particlesPerSecond = 1;
(
~player.weights = (
	rhcp: 1,
	ilyaf: 1,
	baritone: 1,
);
)


MIDIClient.init;
MIDIIn.connect(0, MIDIIn.findPort("Oxygen 49", "Oxygen 49 MIDI 1"));

SnapsMIDI(~player);
