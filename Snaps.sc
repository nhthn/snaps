SnapsLibrary {
	var <samples;
	var samplesToLoad;

	*new {
		^super.new.init;
	}

	init {
		samples = ();
		samplesToLoad = [];
	}

	loadNTStyle { |rootDir, metaFileName|
		var samplesDir, metaFile, metadata;
		samplesDir = rootDir +/+ "samples";
		metaFile = rootDir +/+ metaFileName;
		metadata = metaFile.parseYAMLFile;

		metadata.keysValuesDo { |key, value|
			var path, pitchClasses;
			path = samplesDir +/+ (key ++ ".wav");
			if (value["note_names"].isNil) {
				Error("missing note_names").throw;
			};
			pitchClasses = value["note_names"].collect { |noteName|
				this.parseNoteName(noteName)
			};
			samplesToLoad = samplesToLoad.add((
				key: key,
				path: path,
				pitchClasses: pitchClasses,
			));
		};

		this.loadSample;
	}

	loadSample {
		if (samplesToLoad.size != 0) {
			samplesToLoad[0][\key].postln;
			samples[samplesToLoad[0][\key]] = (
				pitchClasses: samplesToLoad[0][\pitchClasses],
				buffer: Buffer.read(Server.default, samplesToLoad[0][\path], action: {
					this.loadSample;
				});
			);
			samplesToLoad = samplesToLoad[1..];
		};
	}

	parseNoteName { |noteName|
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
		^([0, 2, 4, 5, 7, 9, 11][degree] + accidental) % 12;
	}
}

SnapsParticles {
	var <>maxParticles;
	var <particles;

	*new { |maxParticles|
		^super.new.init(maxParticles);
	}

	init { |argMaxParticles|
		maxParticles = argMaxParticles;
		particles = [];
	}

	add { |particle|
		this.clean;
		if (particles.size >= maxParticles) {
			"at maximum particles".postln;
			^nil;
		};
		if (particle.active.not) {
			"no transposition found".postln;
			^nil;
		};
		if(particles.any { |x| x.key == particle.key }) {
			"already playing".postln;
			^nil;
		};
		particles = particles.add(particle);
		particle.play;
	}

	clean {
		particles = particles.select { |particle|
			particle.active and: { particle.synth.isPlaying }
		};
	}

	setScale { |scale|
		particles.do { |particle|
			particle.setScale(scale);
		}
	}
}

SnapsParticle {
	var scale;
	var <key;
	var <transposition;
	var <buffer, <originalPitchClasses;
	var <active;
	var <synth;

	*new { |key, buffer, originalPitchClasses, scale|
		^super.new.init(key, buffer, originalPitchClasses, scale);
	}

	init { |argKey, argBuffer, argOriginalPitchClasses, argScale|
		key = argKey;
		buffer = argBuffer;
		originalPitchClasses = argOriginalPitchClasses;
		scale = argScale;
		transposition = 0;
		this.findTransposition;
	}

	play {
		if (active.not) { ^nil };
		switch(buffer.numChannels)
		{ 1 } {
			synth = Synth(\bufMono, [buf: buffer, rate: transposition.midiratio]);
			NodeWatcher.register(synth);
		}
		{ 2 } {
			synth = Synth(\bufStereo, [buf: buffer, rate: transposition.midiratio]);
			NodeWatcher.register(synth);
		} {
			active = false;
		};
	}

	findTransposition {
		block { |break|
			(transposition + [0, -1, 1, -2, -3, 2]).do { |transpose|
				if(((originalPitchClasses + transpose) % 12).isSubsetOf(scale)) {
					transposition = transpose;
					active = true;
					break.value();
				};
			};
			active = false;
		};
	}

	setScale { |argScale|
		if(synth.isPlaying.not) {
			active = false;
		} {
			scale = argScale;
			this.findTransposition;
			if (active.not) {
				synth.set(\gate, 0);
			} {
				synth.set(\rate, transposition.midiratio);
			};
		};
	}
}