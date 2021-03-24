~library = SnapsLibrary();

~library.loadNTStyle("~/music/samples/feldman_violin".standardizePath, "feldman_violin.json");
~library.loadNTStyle("~/music/samples/sample-laboratory-master".standardizePath, "samples_data.json");

(
SynthDef(\bufMono, {
	var snd;
	snd = PlayBuf.ar(1, \buf.kr(0), BufRateScale.kr(\buf.kr(0)) * \rate.kr(1).lag(2), doneAction: Done.freeSelf);
	snd = Pan2.ar(snd, \pan.kr(0));
	snd = snd * Env.asr(0, 1, 2).ar(Done.freeSelf, \gate.kr(1));
	snd = snd * \amp.kr(-6.dbamp);
	Out.ar(\out.kr(0), snd);
}).add;

SynthDef(\bufStereo, {
	var snd;
	snd = PlayBuf.ar(2, \buf.kr(0), BufRateScale.kr(\buf.kr(0)) * \rate.kr(1).lag(2), doneAction: Done.freeSelf);
	snd = Balance2.ar(snd[0], snd[1], \pan.kr(0));
	snd = snd * Env.asr(0, 1, 2).ar(Done.freeSelf, \gate.kr(1));
	snd = snd * \amp.kr(-6.dbamp);
	Out.ar(\out.kr(0), snd);
}).add;

SynthDef(\fx, {
	var snd;
	snd = In.ar(0, 2);
	snd = Limiter.ar(snd);
	snd = snd.clip2;
	ReplaceOut.ar(\out.kr(0), snd);
}).add;
)

// You can edit these and re-run them while the below block of code is playing.
(
~scale = [0, 2, 4, 5, 7, 9, 11];
~maxParticles = 8;
~particlesPerSecond = 1;
)

(
var setScale;
var scale, particles;

particles = SnapsParticles(maxParticles: ~maxParticles);
scale = [];

setScale = { |argScale|
	scale = argScale;
	particles.setScale(scale);
};

Routine {
	Synth.tail(nil, \fx);
	Server.default.sync;
	fork {
		loop {
			0.5.wait;
			setScale.(~scale);
			particles.maxParticles = ~maxParticles;
		};
	};
	inf.do {
		var key, sample, pitchClasses;
		var particle;
		key = ~library.samples.keys.choose;
		sample = ~library.samples[key];
		key.post;
		" ".post;
		particle = SnapsParticle(key, sample[\buffer], sample[\pitchClasses], scale);
		if (particle.active) {
			particle.transposition.postln;
		};
		particles.add(particle);
		(1 / ~particlesPerSecond).max(0.1).wait;
	};
} .play;
)

MIDIClient.init;
MIDIIn.connect(0, MIDIIn.findPort("Oxygen 49", "Oxygen 49 MIDI 1"));

(
var notes, pitchClasses, updatePitchClasses;
notes = false ! 128;

updatePitchClasses = {
	pitchClasses = [];
	notes.do { |value, i|
		if(value and: { pitchClasses.includes(i % 12).not }) {
			pitchClasses = pitchClasses.add(i % 12);
		};
	};
	~scale = pitchClasses;
};

MIDIdef.noteOn(\on, { |val, num, chan, src|
	notes[num] = true;
	updatePitchClasses.();
});
MIDIdef.noteOff(\off, { |val, num, chan, src|
	notes[num] = false;
	updatePitchClasses.();
});
)

