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
			var path;
			path = samplesDir +/+ (key ++ ".wav");
			if (value["note_names"].isNil) {
				Error("missing note_names").throw;
			};
			samplesToLoad = samplesToLoad.add((key: key, path: path, noteNames: value["note_names"]));
		};

		this.loadSample;
	}

	loadSample {
		if (samplesToLoad.size != 0) {
			samplesToLoad[0][\key].postln;
			samples[samplesToLoad[0][\key]] = (
				noteNames: samplesToLoad[0][\noteNames],
				buffer: Buffer.read(Server.default, samplesToLoad[0][\path], action: {
					this.loadSample;
				});
			);
			samplesToLoad = samplesToLoad[1..];
		};
	}
}

SnapsSample {
	var scale;
	var <transposition;
	var <buffer, <originalPitchClasses;
	var <active;
	var synth;

	*new { |buffer, originalPitchClasses, scale|
		^super.new.init(buffer, originalPitchClasses, scale);
	}

	init { |argBuffer, argOriginalPitchClasses, argScale|
		buffer = argBuffer;
		originalPitchClasses = argOriginalPitchClasses;
		scale = argScale;
		transposition = 0;
		this.findTransposition;
		if(active) {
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