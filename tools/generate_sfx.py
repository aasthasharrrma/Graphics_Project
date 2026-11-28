#!/usr/bin/env python3
"""Synthesise Lumen Labyrinth's sound effects as 16-bit mono WAV files.

All audio is generated from sine waves and filtered noise, so the project has
no third-party audio files or licences to track. Re-run after tweaking:

    python3 tools/generate_sfx.py

Output: core/src/main/resources/sfx/*.wav (bundled into the jar on build).
"""
import math
import os
import random
import struct
import wave

RATE = 22050
OUT = os.path.join(os.path.dirname(__file__), "..", "core", "src", "main", "resources", "sfx")


def write(name, samples):
    peak = max(1e-9, max(abs(s) for s in samples))
    gain = 0.85 / peak
    path = os.path.join(OUT, name)
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(b"".join(struct.pack("<h", int(s * gain * 32767)) for s in samples))
    print(f"wrote {os.path.relpath(path)} ({len(samples) / RATE:.2f}s)")


def env(t, attack, decay):
    """Fast linear attack followed by exponential decay."""
    return (t / attack if t < attack else 1.0) * math.exp(-max(0.0, t - attack) / decay)


def bell(freq, seconds, decay):
    # Inharmonic partials give a glassy "crystal" timbre.
    partials = [(1.0, 1.0), (2.76, 0.45), (5.40, 0.22), (8.93, 0.10)]
    out = []
    for i in range(int(seconds * RATE)):
        t = i / RATE
        s = sum(a * math.sin(2 * math.pi * freq * r * t) * math.exp(-t * r / decay) for r, a in partials)
        out.append(s * env(t, 0.004, decay))
    return out


def mix(*tracks):
    n = max(len(t) for t in tracks)
    return [sum(t[i] for t in tracks if i < len(t)) for i in range(n)]


def delay(track, seconds):
    return [0.0] * int(seconds * RATE) + track


def pickup():
    # A5 chime with a soft fifth above; the game raises its pitch per crystal.
    return mix(bell(880, 1.1, 0.35), [s * 0.4 for s in delay(bell(1318.5, 0.9, 0.3), 0.06)])


def gate():
    # Rising A-minor-add9 arpeggio over a low rumble: "something big unlocked".
    notes = [220, 261.6, 329.6, 440, 493.9]
    tones = [delay(bell(f, 1.4, 0.45), i * 0.11) for i, f in enumerate(notes)]
    rumble = []
    rnd = random.Random(7)
    last = 0.0
    for i in range(int(1.6 * RATE)):
        t = i / RATE
        last = last * 0.985 + rnd.uniform(-1, 1) * 0.015  # low-passed noise
        rumble.append((last * 3 + 0.5 * math.sin(2 * math.pi * 55 * t)) * env(t, 0.25, 0.5))
    return mix(*tones, [s * 0.8 for s in rumble])


def win():
    # Two bright major chords (D -> A) with a shimmer tail.
    chord1 = [293.7, 370.0, 440.0, 587.3]
    chord2 = [440.0, 554.4, 659.3, 880.0]
    parts = [bell(f, 2.0, 0.6) for f in chord1]
    parts += [delay(bell(f, 2.4, 0.8), 0.45) for f in chord2]
    parts += [delay([s * 0.5 for s in bell(1760, 1.6, 0.5)], 0.45 + i * 0.09) for i in range(4)]
    return mix(*parts)


def step():
    # Short low thud: band-limited noise burst with a quick decay.
    rnd = random.Random(3)
    out, lp = [], 0.0
    for i in range(int(0.14 * RATE)):
        t = i / RATE
        lp = lp * 0.82 + rnd.uniform(-1, 1) * 0.18
        out.append((lp + 0.6 * math.sin(2 * math.pi * 90 * t)) * env(t, 0.003, 0.035))
    return out


def ambient():
    # Seamless 8 s drone. Every frequency completes a whole number of cycles in
    # 8 s, so the loop point has no click.
    seconds = 8.0
    layers = [(55.0, 0.5), (82.5, 0.3), (110.0, 0.22), (165.0, 0.08), (220.25, 0.05)]
    out = []
    for i in range(int(seconds * RATE)):
        t = i / RATE
        swell = 0.75 + 0.25 * math.sin(2 * math.pi * t / seconds)
        out.append(swell * sum(a * math.sin(2 * math.pi * f * t) for f, a in layers))
    return out


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    write("pickup.wav", pickup())
    write("gate.wav", gate())
    write("win.wav", win())
    write("step.wav", step())
    write("ambient.wav", [s * 0.35 for s in ambient()])
