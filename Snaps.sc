CancellableTimer {
	var <>action;
	var cancelled = false;

	*new { |delta, action, clock = (SystemClock)|
		^super.new.init(delta, action, clock);
	}

	cancel {
		cancelled = true;
	}

	init { |delta, argAction, clock|
		action = argAction;
		clock.sched(delta, {
			if (cancelled.not) {
				action.value;
			};
		});
	}
}

Snaps {
	classvar <minTransposition = -9;
	classvar <maxTransposition = 5;
	classvar <rhythmMaxSubdivision = 16;
	classvar <>globalTransposition = 0;  // NEW: getter + setter
	classvar <>humanizeAmount = 0.0;  // NEW: amount of timing randomness (0.0–1.0)

	// When waiting in a loop in a Routine, ensure the wait time is no less than this
	// duration in seconds. This is a bandage to prevent sclang from locking up when
	// asked to do heavy computations + waits in a loop.
	classvar <minWaitSeconds = 0.02;

	*defineSynthDefs {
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

		SynthDef(\loopStereo, {
			var snd;
						snd = PlayBuf.ar(2, \buf.kr(0), BufRateScale.kr(\buf.kr(0)) * \rate.kr(1).lag(2), loop: 1);
			snd = Balance2.ar(snd[0], snd[1], \pan.kr(0));
			snd = snd * Env.asr(0.1, 1, 0.1).ar(Done.freeSelf, \gate.kr(1));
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
	}

	*findTransposition { |oldTransposition, originalPitchClasses, scale|
		var possibleTranspositions;
		possibleTranspositions = oldTransposition + [0, -1, 1, -2, -3, 2, -4, 3, -5, 4, -6, 5, 6];
		possibleTranspositions = possibleTranspositions.select { |transposition|
			(Snaps.minTransposition <= transposition) and: { transposition <= Snaps.maxTransposition };
		};
		possibleTranspositions.do { |transpose|
			if(((originalPitchClasses + transpose) % 12).isSubsetOf(scale)) {
				^transpose;
			};
		};
		^nil;
	}

	*alphanumSplit { |string|
		var indices, indices2, chunks;
		indices = string.findAllRegexp("(\\d+|\\D+)").asSet.asArray.sort;
		indices2 = indices[1..] ++ [string.size];
		^indices.collect { |index, i|
			var chunk;
			chunk = string[index..indices2[i] - 1];
			if("0123456789".includes(chunk[0])) {
				chunk.asInteger;
			} {
				chunk;
			};
		};
	}

	*alphanumCompare { |string1, string2|
		var array1, array2;
		array1 = Snaps.alphanumSplit(string1);
		array2 = Snaps.alphanumSplit(string2);
		array2.do { |chunk2, i|
			var chunk1;
			chunk1 = array1[i];
			if(chunk1.isNil) {
				// array2 starts with array1
				^true;
			};
			if(chunk1.isKindOf(Integer)) {
				if(chunk2.isKindOf(Integer)) {
					// Both integers, exit if they are different
					if(chunk1 < chunk2) {
						^true;
					};
					if(chunk1 > chunk2) {
						^false;
					};
				} {
					// Chunk1 integer, chunk2 string, exit
					^true;
				};
			} {
				if(chunk2.isKindOf(Integer)) {
					// Chunk1 string, chunk2 integer, exit
					^false;
				} {
					// Both strings, exit if they are different
					if(chunk1 < chunk2) {
						^true;
					};
					if(chunk1 > chunk2) {
						^false;
					};
				};
			};
		};
		// array1 starts with array2
		^false;
	}

	*removeExtension { |fileName|
		var parts;
		parts = fileName.asString.splitext;
		^parts[0];
	}

	*getRhythm { |rhythms, rhythmKnobPosition|
		var binaryRhythms, index;
		binaryRhythms = rhythms.collect { |rhythm|
			var binaryRhythm;
			binaryRhythm = [];
			rhythm.do { |noteDuration|
				var logNoteDuration, length, array;
				logNoteDuration = noteDuration.log2;
				if(noteDuration > Snaps.rhythmMaxSubdivision) {
					Error("Invalid note duration %".format(noteDuration)).throw;
				};
				length = (2 ** (Snaps.rhythmMaxSubdivision.log2 - noteDuration.log2)).round.asInteger;
				array = 0 ! length;
				array[0] = 1;
				binaryRhythm = binaryRhythm ++ array;
			};
			binaryRhythm;
		};
		index = (rhythmKnobPosition * rhythms.size).asInteger;
		// Handle the case where rhythmKnobPosition == 1.0
		if(index == rhythms.size) {
			index = rhythms.size - 1;
		};
		^binaryRhythms[index];
	}
}

SnapsPlayer {
	var <>rhythms = #[[4]];
	var <scale;
	var <particles;
	var <maxParticles = 8;
	var <>rhythmKnobPosition = 0.0;
	var <>weights = nil;
	var library;
	var <>channelOffset = 0;
	var <playing = false;


	*new { |library|
		^super.new.init(library);
	}

	init { |argLibrary|
		library = argLibrary;
		scale = [];
		particles = SnapsParticles(maxParticles: maxParticles);
	}

	scale_ { |argScale|
		scale = argScale;
		particles.setScale(scale);
	}

	maxParticles_ { |argMaxParticles|
		maxParticles = argMaxParticles;
		particles.maxParticles = maxParticles;
	}

	stop {
		playing = false;
	}

	play { |clock|
		playing = true;
		Routine {
			var rhythmPhase;
			rhythmPhase = 0;
			{ playing }.while {
				var tatum, rhythm;
				var temp;
				var key, sample, pitchClasses;
				var particle;
				tatum = 4 / Snaps.rhythmMaxSubdivision;
				rhythm = Snaps.getRhythm(rhythms, rhythmKnobPosition);
				key = library.chooseSample(weights);
				if (key.notNil and: (rhythm[rhythmPhase] == 1)) {
					sample = library.samples[key];
					key.post;
					" ".post;
					particle = SnapsParticle(key, sample[\buffer], sample[\pitchClasses], scale, channelOffset);
					if (particle.active) {
						particle.transposition.postln;
					};
					particles.add(particle);
				};

               // humanized wait
               {
                   var human, maxFrac, jitter, waitTime;
                   human = Snaps.humanizeAmount ? 0.0;
                   maxFrac = 2;
                   jitter = (human * maxFrac).rand2;
                   waitTime = tatum * (1 + jitter);
                   waitTime = waitTime.max(clock.tempo * Snaps.minWaitSeconds);       // avoid zero / negative waits
                   waitTime.wait;
               }.();
				rhythmPhase = (rhythmPhase + 1) % rhythm.size;
			};
		} .play(clock, 1);
	}
}

SnapsMIDI {
	var player;
	var timer;
	var midiChannel;

	*new { |player, midiChannel|
		^super.new.init(player, midiChannel);
	}

	init { |argPlayer, argMidiChannel|
		var notes, pitchClasses, updatePitchClasses;
		player = argPlayer;
		midiChannel = argMidiChannel;

		notes = false ! 128;

		updatePitchClasses = {
			if(timer.notNil) {
				timer.cancel;
			};
			timer = CancellableTimer(0.1, {
				pitchClasses = [];
				notes.do { |value, i|
					if(value and: { pitchClasses.includes(i % 12).not }) {
						pitchClasses = pitchClasses.add(i % 12);
					};
				};
				player.scale = pitchClasses;
			});
		};

		MIDIFunc.noteOn({ |val, num, chan, src|
			notes[num] = true;
			updatePitchClasses.();
		}, chan: midiChannel);
		MIDIFunc.noteOff({ |val, num, chan, src|
			notes[num] = false;
			updatePitchClasses.();
		}, chan: midiChannel);
	}
}

SnapsLibrary {
	var <samples;
	var samplesToLoad;
	var json;

	*new {
		^super.new.init;
	}

	init {
		samples = ();
		samplesToLoad = [];
	}

	loadJSON { |jsonFile|
		json = jsonFile.parseYAMLFile;
	}

	loadCategory { |category|
		this.loadNTStyle(
			category,
			json["root"].standardizePath +/+ json["paths"][category.asString]
		);
	}

	loadNTStyle { |category, rootDir, metaFileName = "samples_data.json"|
		var samplesDir, metaFile, metadata;
		samplesDir = rootDir +/+ "samples";
		metaFile = rootDir +/+ metaFileName;
		metadata = metaFile.parseYAMLFile;
		if(metadata.isNil) {
			Error("JSON parsing returned nil: \"%\"".format(metaFile)).throw;
		};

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
				category: category.asSymbol,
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
				category: samplesToLoad[0][\category],
				pitchClasses: samplesToLoad[0][\pitchClasses],
				buffer: Buffer.read(Server.default, samplesToLoad[0][\path], action: {
					this.loadSample;
				}),
				key: samplesToLoad[0][\key],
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

	chooseSample { |weights|
		var theWeights, categories;
		var keys, values, category;
		theWeights = weights;
		if(theWeights.isNil) {
			theWeights = ();
			categories = samples.values.collect { |sample|
				sample[\category]
			} .asSet;
			categories.do { |category|
				theWeights[category] = 1;
			};
		};
		keys = theWeights.keys.asArray;
		values = keys.collect { |key| theWeights[key] };
		if (values.sum == 0) {
			^nil;
		};
		values = values.normalizeSum;
		category = keys.wchoose(values);
		^samples.keys.select { |key|
			samples[key][\category] == category;
		} .choose;
	}

	chooseSampleAlphanumeric { |category, lastKey, scale|
		var sortedKeys, sortedKeys2, index, transposition, key;
		sortedKeys = samples.keys.select { |key|
			samples[key][\category] == category
		};
		sortedKeys = sortedKeys.as(Array);
		if(samples.keys.includes(lastKey).not) {
			sortedKeys = sortedKeys.add(lastKey);
		};
		sortedKeys = sortedKeys.sort({ |string1, string2|
			var stem1, stem2;
			stem1 = Snaps.removeExtension(string1);
			stem2 = Snaps.removeExtension(string2);
			Snaps.alphanumCompare(stem1, stem2);
		});
		index = sortedKeys.indexOf(lastKey);
		sortedKeys2 = sortedKeys[index + 1..] ++ sortedKeys[..index];
		sortedKeys2.do { |key|
			var sample;
			sample = samples[key];
			if (sample.notNil) {
				transposition = Snaps.findTransposition(0, sample[\pitchClasses], scale);
				if (transposition.notNil) {
					^(key: key, transposition: transposition);
				};
			};
		};
		^(key: nil, transposition: nil);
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

	// You must call .clean before calling isFull for accurate results.
	isFull {
		^particles.size >= maxParticles;
	}

	add { |particle|
		this.clean;
		if (this.isFull) {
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

	setGlobalTransposition {
		particles.do { |particle|
			if(particle.active and: { particle.synth.notNil }) {
				particle.synth.set(\rate, particle.getEffectiveTransposition.midiratio);
			};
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
	var <channelOffset;
	var validTranspositions;
	var transpositionIndex;

	*new { |key, buffer, originalPitchClasses, scale, channelOffset, initialTransposition = nil|
		^super.new.init(key, buffer, originalPitchClasses, scale, channelOffset, initialTransposition);
	}

	init { |argKey, argBuffer, argOriginalPitchClasses, argScale, argChannelOffset, initialTransposition|
		key = argKey;
		buffer = argBuffer;
		originalPitchClasses = argOriginalPitchClasses;
		scale = argScale;
		transposition = 0;
		if(initialTransposition.notNil) {
			transposition = initialTransposition;
			active = true;
		} {
			this.findTransposition;
		};
		channelOffset = argChannelOffset;
		this.computeValidTranspositions;
	}

	computeValidTranspositions {
		var all;
		// All possible transpositions in the allowed range
		all = (Snaps.minTransposition .. Snaps.maxTransposition);
		// Keep only those where all pitch classes still fit the current scale
		validTranspositions = all.select { |t|
			(((originalPitchClasses + t) % 12).isSubsetOf(scale))
		};
		// Fallback: if somehow none are valid, at least keep the current one
		if(validTranspositions.isEmpty) {
			validTranspositions = [transposition];
		};
		// Where in that list is our current base transposition?
		transpositionIndex = validTranspositions.indexOf(transposition);
		if(transpositionIndex.isNil) {
			transpositionIndex = 0;
		};
	}

	getEffectiveTransposition {
		var list, idx, steps;
		// if for some reason validTranspositions isn't set, fall back to the base transposition
		list = validTranspositions ? [transposition];
		steps = Snaps.globalTransposition;  // CC 60 value mapped to integer steps
		// step along the valid list; clamp at ends (no wrap)
		idx = (transpositionIndex + steps).clip(0, list.size - 1);
		^list[idx];
	}

	play {
		if (active.not) { ^nil };
		switch(buffer.numChannels)
		{ 1 } {
			synth = Synth(\bufMono, [buf: buffer, rate: this.getEffectiveTransposition.midiratio, out: channelOffset]);
			NodeWatcher.register(synth);
		}
		{ 2 } {
			synth = Synth(\bufStereo, [buf: buffer, rate: this.getEffectiveTransposition.midiratio, out: channelOffset]);
			NodeWatcher.register(synth);
		} {
			active = false;
		};
	}

	findTransposition {
		var possibleTranspositions;
		possibleTranspositions = transposition + [0, -1, 1, -2, -3, 2, -4, 3, -5, 4, -6, 5, -7, 6];
		possibleTranspositions = possibleTranspositions.select { |transposition|
			(Snaps.minTransposition <= transposition) and: { transposition <= Snaps.maxTransposition };
		};
		block { |break|
			possibleTranspositions.do { |transpose|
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
			this.computeValidTranspositions;
			if (active.not) {
				synth.set(\gate, 0);
			} {
				synth.set(\rate, this.getEffectiveTransposition.midiratio);
			};
		};
	}
}

SnapsLoopPlayer {
	var <scale;
	var library;
	var <>category;
	var <>channelOffset = 0;
	var <playing = false;
	var <>index = 0;

	var synth;
	var key;
	var transposition;

	getEffectiveTransposition {
		^(transposition + Snaps.globalTransposition);
	}

	*new { |library|
		^super.new.init(library);
	}

	init { |argLibrary|
		library = argLibrary;
		scale = [];

		transposition = 0;
	}

	scale_ { |argScale|
		scale = argScale;
		this.onScaleChange;
	}

	stop {
		playing = false;
		key = nil;
		this.stopSynth;
	}

	play {
		playing = true;
		this.onScaleChange;
	}

	stopSynth {
		if (synth.notNil) {
			Server.default.makeBundle(Server.default.latency, {
				synth.set(\gate, 0);
			});
		};
	}

	reRandomize {
		var keys, transpositions, buffer;
		if(key.isNil) {
			"SnapsLoopPlayer is not playing, cannot rerandomize".postln;
			^this;
		};
		this.stopSynth;
		keys = library.samples.values.select { |sample| sample[\category] == category } .collect { |sample| sample[\key] };
		keys = keys.select { |newKey| newKey != key };
		transpositions = Dictionary();
		keys.do { |key|
			var sampleTransposition;
			sampleTransposition = this.findTransposition(
				0,
				library.samples[key][\pitchClasses],
				scale
			);
			if(sampleTransposition.notNil) {
				transpositions[key] = sampleTransposition;
			};
		};
		if(transpositions.isEmpty) {
			"Can't re-randomize, no other samples available".postln;
			^this;
		};
		key = transpositions.keys.choose;
		transposition = transpositions[key];

		buffer = library.samples[key][\buffer];

		"Looping sample '%' with transposition %".format(key, transposition).postln;
		Server.default.makeBundle(Server.default.latency, {
			synth = Synth(\loopStereo, [buf: buffer, rate: this.getEffectiveTransposition.midiratio, out: channelOffset]);
		});
	}

	onScaleChange {
		var keys, transpositions, buffer, currentPitchClasses, rampTransposition;

		if (this.playing.not) {
			^this;
		};

		if (key.notNil) {
			currentPitchClasses = library.samples[key][\pitchClasses];
			rampTransposition = this.findTransposition(transposition, currentPitchClasses, scale);
			if(rampTransposition.notNil) {
				if(rampTransposition == transposition) {
					"No transposition change needed for sample '%'".format(key).postln;
				} {
					// If the current sample can be transposed to the scale, ramp by using synth.set instead of
					// stopping and starting the synth.
					transposition = rampTransposition;
					"Transposing sample '%' to %".format(key, transposition).postln;
					Server.default.makeBundle(Server.default.latency, {
						synth.set(\rate, this.getEffectiveTransposition.midiratio);
					});
				};
				^this;
			} {
				// If the current sample cannot be transposed to the scale, end the
				// synth and try to look for another sample.
				this.stopSynth;
			};
		};

		keys = library.samples.values.select { |sample| sample[\category] == category } .collect { |sample| sample[\key] };
		transpositions = Dictionary();
		keys.do { |key|
			var sampleTransposition;
			sampleTransposition = this.findTransposition(
				0,
				library.samples[key][\pitchClasses],
				scale
			);
			if(sampleTransposition.notNil) {
				transpositions[key] = sampleTransposition;
			};
		};
		if (transpositions.isEmpty) {
			"No samples found".postln;
			key = nil;
			^this;
		};
		key = transpositions.keys.choose;
		transposition = transpositions[key];

		buffer = library.samples[key][\buffer];

		"Looping sample '%' with transposition %".format(key, transposition).postln;
		Server.default.makeBundle(Server.default.latency, {
			synth = Synth(\loopStereo, [buf: buffer, rate: transposition.midiratio, out: channelOffset]);
		});
	}

	findTransposition { |lastTransposition, originalPitchClasses, scale|
		var possibleTranspositions;
		possibleTranspositions = (lastTransposition ? 0) + [0, -1, 1, -2, -3, 2, -4, 3, -5, -6];
		possibleTranspositions = possibleTranspositions.select { |transposition|
			(Snaps.minTransposition <= transposition) and: { transposition <= Snaps.maxTransposition };
		};
		possibleTranspositions.do { |transpose|
			if(((originalPitchClasses + transpose) % 12).isSubsetOf(scale)) {
				^transpose;
			};
		};
		^nil;
	}
}

SnapsAlphanumericPlayer {
	var <>rhythms = #[[4]];
	var <scale;
	var <particles;
	var <maxParticles = 8;
	var <>rhythmKnobPosition = 0.0;
	var <>category;
	var library;
	var <>channelOffset = 0;
	var <playing = false;
	var lastKey = \;


	*new { |library|
		^super.new.init(library);
	}

	init { |argLibrary|
		library = argLibrary;
		scale = [];
		particles = SnapsParticles(maxParticles: maxParticles);
	}

	scale_ { |argScale|
		scale = argScale;
		particles.setScale(scale);
	}

	maxParticles_ { |argMaxParticles|
		maxParticles = argMaxParticles;
		particles.maxParticles = maxParticles;
	}

	stop {
		playing = false;
	}

	play { |clock|
		playing = true;
		Routine {
			var rhythmPhase;
			rhythmPhase = 0;
			{ playing }.while {
				var tatum, rhythm;
				var temp;
				var key, transposition, sample, pitchClasses;
				var particle;
				tatum = 4 / Snaps.rhythmMaxSubdivision;
				rhythm = Snaps.getRhythm(rhythms, rhythmKnobPosition);
				particles.clean;
				if (particles.isFull.not) {
					temp = library.chooseSampleAlphanumeric(
						category: category,
						lastKey: lastKey,
						scale: scale
					);
					key = temp[\key];
					transposition = temp[\transposition];
					if (key.notNil and: (rhythm[rhythmPhase] == 1)) {
						sample = library.samples[key];
						key.post;
						" ".post;
						particle = SnapsParticle(key, sample[\buffer], sample[\pitchClasses], scale, channelOffset, transposition);
						if (particle.active) {
							particle.transposition.postln;
						};
						particles.add(particle);
						lastKey = key;
					};
				};
               // humanized wait
               {
                   var human, maxFrac, jitter, waitTime;
                   human = Snaps.humanizeAmount ? 0.0;   // 0.0–1.0
                   maxFrac = 0.25;                       // max ±25% of tatum
                   jitter = (human * maxFrac).rand2;     // uniform in [-human*maxFrac, +human*maxFrac]
                   waitTime = tatum * (1 + jitter);
                   waitTime = waitTime.max(clock.tempo * Snaps.minWaitSeconds);       // avoid zero / negative waits
                   waitTime.wait;
               }.();
				rhythmPhase = (rhythmPhase + 1) % rhythm.size;
			};
		} .play(clock, 1);
	}
}