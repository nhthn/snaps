SnapsSample {
	var scale;
	var transposition;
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
			synth = Synth(\buf, [buf: buffer, rate: transposition.midiratio]);
			NodeWatcher.register(synth);
		};
	}

	findTransposition {
		block { |break|
			(transposition + [0, -1, 1, -2, -3, -4, -5, -6, 2, 3, 4, 5]).do { |transpose|
				if(((originalPitchClasses + transpose) % 12).isSubsetOf(scale)) {
					transposition = transpose;
					break.value();
				};
			};
		};
		active = transposition.notNil;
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