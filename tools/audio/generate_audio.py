#!/usr/bin/env python3
"""Synthesises Plumora's sound files: every sound is made here from plain waves and noise.

The files are our own work, so there is nothing to license. They are simple placeholders,
good enough to ship, and meant to be replaced by a sound designer's files later. Replace a
file by writing one with the same name (16-bit PCM WAV, mono); the game needs no change.

    python3 tools/audio/generate_audio.py

Files written to composeApp/src/commonMain/composeResources/files/audio/:
    swap.wav           two pieces change places
    reject.wav         a swap that makes no match bounces back
    match_1..6.wav     a match; each cascade plays the next, higher tone
    rocket.wav         a rocket goes off
    bomb.wav           a bomb goes off
    rainbow.wav        a rainbow goes off
    hammer.wav         the hammer booster hits a cell
    win.wav            level complete
    lose.wav           level lost
    button.wav         a button press
    music_garden.wav   background music, a seamless 20-second loop

The output is the same on every run: the only randomness is a seeded generator.
"""

import math
import random
import struct
import wave
from pathlib import Path

EFFECT_RATE = 44_100
MUSIC_RATE = 22_050
OUTPUT = Path(__file__).resolve().parents[2] / "composeApp/src/commonMain/composeResources/files/audio"

# D major pentatonic, rising: the six cascade tones.
MATCH_NOTES = [587.33, 659.25, 739.99, 880.00, 987.77, 1174.66]


def silence(seconds, rate=EFFECT_RATE):
    return [0.0] * int(seconds * rate)


def mix_into(target, source, start_seconds, gain=1.0, rate=EFFECT_RATE, wrap=False):
    """Adds source into target from start_seconds; with wrap the overflow continues at the start."""
    start = int(start_seconds * rate)
    length = len(target)
    for index, value in enumerate(source):
        position = start + index
        if position >= length:
            if not wrap:
                break
            position %= length
        target[position] += value * gain


def envelope(samples, attack, rate=EFFECT_RATE, release=0.01):
    """Short fades at both ends, so no sound starts or stops with a click."""
    attack_len = max(1, int(attack * rate))
    release_len = max(1, int(release * rate))
    count = len(samples)
    for index in range(min(attack_len, count)):
        samples[index] *= index / attack_len
    for index in range(min(release_len, count)):
        samples[count - 1 - index] *= index / release_len
    return samples


def pluck(frequency, seconds, rng, rate=EFFECT_RATE, brightness=0.5, decay=0.996):
    """A plucked string (Karplus-Strong), close to a dutar or a rubab."""
    period = max(2, int(rate / frequency))
    ring = [rng.uniform(-1.0, 1.0) for _ in range(period)]
    out = []
    previous = 0.0
    for index in range(int(seconds * rate)):
        current = ring[index % period]
        smoothed = decay * (brightness * current + (1 - brightness) * previous)
        ring[index % period] = smoothed
        previous = current
        out.append(current)
    return envelope(out, attack=0.002, rate=rate, release=0.03)


def tone(frequency, seconds, rate=EFFECT_RATE, decay=6.0, harmonics=(1.0, 0.3, 0.1), end_frequency=None):
    """A sine with a few harmonics fading out; an end_frequency glides the pitch on the way."""
    out = []
    phase = 0.0
    count = int(seconds * rate)
    for index in range(count):
        t = index / rate
        progress = index / count
        current = frequency if end_frequency is None else frequency * (end_frequency / frequency) ** progress
        phase += 2 * math.pi * current / rate
        value = sum(weight * math.sin(phase * (number + 1)) for number, weight in enumerate(harmonics))
        out.append(value * math.exp(-decay * t))
    return envelope(out, attack=0.004, rate=rate)


def noise(seconds, rng, rate=EFFECT_RATE, smoothing=0.0, decay=8.0):
    """White noise fading out; smoothing between 0 and 1 makes it darker."""
    out = []
    previous = 0.0
    for index in range(int(seconds * rate)):
        value = rng.uniform(-1.0, 1.0)
        previous = smoothing * previous + (1 - smoothing) * value
        out.append(previous * math.exp(-decay * index / rate))
    return envelope(out, attack=0.002, rate=rate)


def normalise(samples, peak):
    loudest = max(abs(value) for value in samples) or 1.0
    return [value * peak / loudest for value in samples]


def write(name, samples, rate=EFFECT_RATE, peak=0.89, loop=False):
    """Writes a mono 16-bit file. An effect fades out at its very end; a loop must not."""
    OUTPUT.mkdir(parents=True, exist_ok=True)
    if not loop:
        envelope(samples, attack=0.001, rate=rate, release=0.015)
    frames = b"".join(struct.pack("<h", int(max(-1.0, min(1.0, value)) * 32_767)) for value in normalise(samples, peak))
    with wave.open(str(OUTPUT / f"{name}.wav"), "wb") as file:
        file.setnchannels(1)
        file.setsampwidth(2)
        file.setframerate(rate)
        file.writeframes(frames)


def effects(rng):
    swap = silence(0.12)
    mix_into(swap, tone(520, 0.12, decay=18, harmonics=(1.0, 0.15), end_frequency=820), 0)
    mix_into(swap, noise(0.08, rng, smoothing=0.7, decay=30), 0, gain=0.15)
    write("swap", swap)

    reject = silence(0.26)
    mix_into(reject, tone(330, 0.12, decay=22, harmonics=(1.0, 0.4, 0.2)), 0)
    mix_into(reject, tone(247, 0.14, decay=20, harmonics=(1.0, 0.4, 0.2)), 0.1)
    write("reject", reject)

    for number, frequency in enumerate(MATCH_NOTES, start=1):
        match = silence(0.4)
        mix_into(match, pluck(frequency, 0.4, rng, brightness=0.55, decay=0.995), 0)
        mix_into(match, tone(frequency * 2, 0.25, decay=14, harmonics=(1.0,)), 0, gain=0.25)
        write(f"match_{number}", match)

    rocket = silence(0.4)
    mix_into(rocket, tone(300, 0.4, decay=4, harmonics=(1.0, 0.2), end_frequency=1500), 0, gain=0.6)
    mix_into(rocket, noise(0.4, rng, smoothing=0.5, decay=5), 0, gain=0.5)
    write("rocket", rocket)

    bomb = silence(0.6)
    mix_into(bomb, tone(90, 0.6, decay=6, harmonics=(1.0, 0.5), end_frequency=38), 0)
    mix_into(bomb, noise(0.45, rng, smoothing=0.92, decay=7), 0, gain=1.4)
    write("bomb", bomb)

    rainbow = silence(0.8)
    for index, frequency in enumerate(MATCH_NOTES):
        mix_into(rainbow, pluck(frequency * 2, 0.45, rng, brightness=0.6, decay=0.994), index * 0.045, gain=0.7)
    mix_into(rainbow, tone(MATCH_NOTES[0] * 4, 0.6, decay=5, harmonics=(1.0,)), 0.25, gain=0.15)
    write("rainbow", rainbow)

    hammer = silence(0.25)
    mix_into(hammer, tone(180, 0.2, decay=25, harmonics=(1.0, 0.6, 0.3)), 0)
    mix_into(hammer, noise(0.06, rng, smoothing=0.3, decay=60), 0, gain=0.8)
    write("hammer", hammer)

    win = silence(1.6)
    for index, frequency in enumerate([587.33, 739.99, 880.00, 1174.66]):
        mix_into(win, pluck(frequency, 1.2, rng, brightness=0.5, decay=0.998), index * 0.12)
    for frequency in (587.33, 880.00, 1174.66):
        mix_into(win, tone(frequency, 1.1, decay=2.5, harmonics=(1.0, 0.2)), 0.48, gain=0.25)
    write("win", win)

    lose = silence(1.4)
    for index, frequency in enumerate([440.00, 349.23, 293.66]):
        mix_into(lose, pluck(frequency, 0.9, rng, brightness=0.4, decay=0.997), index * 0.28)
    mix_into(lose, tone(146.83, 0.9, decay=3, harmonics=(1.0, 0.3)), 0.56, gain=0.3)
    write("lose", lose)

    button = silence(0.05)
    mix_into(button, tone(1500, 0.05, decay=70, harmonics=(1.0, 0.2)), 0)
    write("button", button, peak=0.6)


def music(rng):
    """A calm garden tune in D Hijaz: a drone, a frame drum and a plucked melody.

    96 beats a minute, 8 bars of 4 beats: exactly 20 seconds. The drone frequencies are whole
    numbers, so they complete whole cycles and the end joins the start without a seam; notes
    that ring past the end wrap around to the start.
    """
    rate = MUSIC_RATE
    beat = 60 / 96
    length = 32 * beat
    out = [0.0] * int(length * rate)

    # Drone on D and A with a slow swell (5 cycles in the loop).
    for index in range(len(out)):
        t = index / rate
        swell = 0.75 + 0.25 * math.sin(2 * math.pi * 0.25 * t)
        out[index] += swell * (0.20 * math.sin(2 * math.pi * 73 * t) + 0.12 * math.sin(2 * math.pi * 110 * t))

    # Frame drum: low "dum" on beats 1 and 3, light "tak" on the off-beats.
    for bar in range(8):
        for beat_index in range(4):
            start = (bar * 4 + beat_index) * beat
            if beat_index in (0, 2):
                mix_into(out, tone(80, 0.3, rate=rate, decay=14, harmonics=(1.0, 0.3)), start, gain=0.5, rate=rate, wrap=True)
            mix_into(out, noise(0.05, rng, rate=rate, smoothing=0.2, decay=70), start + beat / 2, gain=0.18, rate=rate, wrap=True)

    # D Hijaz: D Eb F# G A Bb C D, written as semitones above D4; None is a rest.
    d4 = 293.66
    scale = [0, 1, 4, 5, 7, 8, 10, 12]
    melody = [
        (0, 1), (2, 1), (3, 1), (4, 1), (5, 2), (4, 1), (3, 1),
        (2, 1), (3, 1), (2, 1), (1, 1), (0, 4),
        (4, 1), (5, 1), (6, 1), (7, 1), (6, 2), (5, 1), (4, 1),
        (3, 1), (4, 1), (2, 1), (1, 1), (0, 2), (None, 2),
    ]
    position = 0.0
    for step, beats in melody:
        if step is not None:
            frequency = d4 * 2 ** (scale[step] / 12)
            mix_into(out, pluck(frequency, 1.6, rng, rate=rate, brightness=0.5, decay=0.997), position, gain=0.55, rate=rate, wrap=True)
        position += beats * beat
    assert abs(position - length) < 1e-9, "the melody must fill the loop exactly"

    write("music_garden", out, rate=rate, peak=0.7, loop=True)


def main():
    rng = random.Random(2026)
    effects(rng)
    music(rng)
    for file in sorted(OUTPUT.glob("*.wav")):
        print(f"{file.name}: {file.stat().st_size // 1024} KB")


if __name__ == "__main__":
    main()
