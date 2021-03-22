// SNAPS = Scale Navigator Particle System

Buffer.freeAll;

~library = SnapsLibrary();
~library.loadNTStyle("~/music/samples/feldman_violin".standardizePath, "feldman_violin.json");
~library.loadNTStyle("~/music/samples/sample-laboratory-master".standardizePath, "samples_data.json");

(
SynthDef(\bufMono, {
	var snd;
	snd = PlayBuf.ar(1, \buf.kr(0), BufRateScale.kr(\buf.kr(0)) * \rate.kr(1).lag(2), doneAction: Done.freeSelf);
	snd = Pan2.ar(snd, \pan.kr(0));
	snd = snd * Env.asr(0, 1, 0.5).ar(Done.freeSelf, \gate.kr(1));
	Out.ar(\out.kr(0), snd);
}).add;

SynthDef(\bufStereo, {
	var snd;
	snd = PlayBuf.ar(2, \buf.kr(0), BufRateScale.kr(\buf.kr(0)) * \rate.kr(1).lag(2), doneAction: Done.freeSelf);
	snd = Balance2.ar(snd[0], snd[1], \pan.kr(0));
	snd = snd * Env.asr(0, 1, 0.5).ar(Done.freeSelf, \gate.kr(1));
	Out.ar(\out.kr(0), snd);
}).add;

SynthDef(\fx, {
	var snd;
	snd = In.ar(0, 2);
	snd = snd + (NHHall.ar(snd, 1) * -10.dbamp);
	snd = Limiter.ar(snd);
	ReplaceOut.ar(\out.kr(0), snd);
}).add;
)

(
var parseNoteName = { |noteName|
	var degree, accidental;
	noteName = noteName.toLower;
	degree = "cdefgab".indexOf(noteName[0]);
	accidental = 0;
	if(noteName.size > 1) {
		accidental = switch(noteName[1])
		{ $s } { 1 }
		{ $f } { -1 }
		{ 0 };
	};
	([0, 2, 4, 5, 7, 9, 11][degree] + accidental) % 12;
};
var setScale;
var scale, particles;

scale = [];
particles = [];

setScale = { |argScale|
	scale = argScale;
	scale.postln;
	particles = particles.select { |particle| particle.active };
	particles.do { |particle| particle.setScale(scale) };
};

Routine {
	Synth.tail(nil, \fx);
	Server.default.sync;
	fork {
		setScale.([0, 2, 4, 5, 7, 9, 11]);
		loop {
			30.wait;
			setScale.((scale + 7) % 12);
		};
	};
	inf.do {
		var key, sample, pitchClasses;
		var particle;
		key = ~library.samples.keys.choose;
		sample = ~library.samples[key];
		pitchClasses = sample[\noteNames].collect { |noteName|
			parseNoteName.(noteName);
		};
		key.post;
		" ".post;
		particle = SnapsSample(sample[\buffer], pitchClasses, scale);
		if (particle.active) {
			particle.transposition.postln;
		} {
			"INACTIVE".postln;
		};
		particles = particles.add(particle);
		1.wait;
	};
} .play;
)