# SNAPS : Scale Navigator Particle System

## Intro

A "Sample Particle" is an audio sample of any length. It contains a set of metadata that describes the audio sample's properties: sample name and pitch classes.

The Sample Particle's logic governs how the sample is played in real time: transposition, filtering, volume, compression, panning, etc.

An important feature of the Sample Particle is that it comes into being within the harmonic context of the "Current Scale".

## Triggering

When a Sample Particle is triggered, the pitches of its "pitch_classes" array is checked against the pitches of the Current Scale's "pitch_classes" array. 

- If the pitches of the Sample Particle exist as a subset of the Current Scale, the Sample Particle can trigger playback without transposition.
- If the pitches of the Sample Particle could exist as a subset of the Current Scale IF THEY WERE TRANSPOSED by an amount, then the Sample Particle must transpose its audio sample by that amount (via sample rate transposition), and then the Sample Particle can trigger playback.
- If the pitches Sample Particle are not a subset of the Current Scale, and cannot be transposed to become a subset of the Current Scale, then the Sample Particle does not trigger playback.

## Contrapuntal Behavior

As a Sample Particle plays its audio, the global harmonic context will change as a new Current Scale is selected. When this happens, the Sample Particle must perform another check of its pitches against the pitches of the new Current Scale.

- If the pitches of the Sample Particle exist as a subset of the Current Scale, the audio continues playback without transposition.
- If the pitches of the Sample Particle could exist as a subset of the Current Scale IF THEY WERE TRANSPOSED by an amount, then the Sample Particle transposes its audio by that amount in real time. The user may specify a length of time that it takes to ramp from one transposition to another.
- If the pitches Sample Particle are not a subset of the Current Scale, and cannot be transposed to become a subset of the Current Scale:
    1. The audio will fade out. The length of this fade-out is determined by the user.
    2. Alternatively, the Sample Particle could perform a check on each of its pitches to see if any of them (as individual pitches) are contained within the Current Scale. Whichever of these pitches that do exist within the Current Scale (or whichever pitch requires the LEAST amount of transposition to become a member of the Current Scale) is then selected by a band pass filter, which sweeps in and cuts out all other frequencies save that of the selected note. The length of this band pass sweep is determined by the user. As a new Current Scale is selected and another pitch check is performed, if the pitches Sample Particle are a subset of the new Current Scale or can be transposed to be a subset of the new Current Scale, the the band pass filter sweeps back out.

## Orchestration Behavior

The audio of a Sample Particle can contain any combination of High, Mid, and Low frequencies. The Sample Particle performs an FFT analysis of its audio to determine whether it contains "Mostly Low", "Mostly Mid", and "Mostly High". 

- Any number of "Mostly High" Sample Particles can be playing back at a time.
- Only 5 "Mostly Mid" Sample Particles can be playing back at a time.
- To avoid bass muddiness, Only 1 "Mostly Low" Sample Particle can be playing back at a time.

## Particle Interaction Behavior

### Panning

As new Sample Particles trigger playback, each Sample Particle takes into account the existence of every other Sample Particle to determine panning behavior. 

- When a "Mostly High" Sample Particle triggers playback, it's assigned a random panning. As more "Mostly High" Sample Particles come into existence, they all migrate to a panning position in which all "Mostly High" Sample Particles are evenly distributed across the stereo field. The user may specify a length of time that it takes to migrate from one panning to another.
- When a "Mostly Mid" Sample Particle triggers playback, it is assigned a random panning within a narrower stereo field (I.e. more close to mono). These samples also migrate to fill an even distribution of the Mid stereo field.
- A "Mostly Mid" Sample Particle plays back as mono. Only 1 of these exists at any given time.

### Volume

Once a Sample Particle System reaches a certain density (I.e. once a Sample Particle System surpasses x number of Sample Particles playing back at a given time), it may become necessary to introduce a new "volume" behavior, which would "duck" the volume of a Sample Particle as new Sample Particles are introduced. The user may specify a length of time that it takes to duck from one volume to a lower volume. 

## Other Ideas to Explore

- RHYTHM: As of now, the Sample Particle System is rhythm agnostic. It could be interesting to include BPM in a Sample Particle's metadata, and to explore some of the resultant polyrhythms. FFT could be used instead of sample-rate transposition so that the rhythm of a given sample stays in tact while its pitches are altered.
- VIDEO: Each Sample Particle has an associated video file whose playback / frame rate is altered by all the same rules outlined above.

## Example

Current Scale:

	Name: "C Diatonic"

	Pitch Classes: [0, 2, 4, 5, 7, 9, 11]



Potential Sample Particle:

	Name: "weezer_guitar_dyad"

	Pitch Classes: [1, 3]



Outcome:

	"weezer_guitar_dyad" can be transposed by -1, 1, 4, 6, 8.

	8 = -4

	possible transpositions: [-4, -1, 1, 4, 6]

	choses either -1 or 1 at random because both are equally close.



New Current Scale:

	Name: "0,3 Hexatonic"

	Pitch Classes: [0, 3, 4, 7, 8, 11]



Outcome:

	"weezer_guitar_dyad" is a major 2nd, and "0,3 Hexatonic" contains no major 2nd.

	It does, however, contain the 3 pitch class (c#).

	No transposition.

	band pass filter sweep in on ALL OCTAVES frequency that "3" (c#) represents, cutting out all frequency content. I guess this is more of a tooth comb filter of all octaves of the c# frequency.