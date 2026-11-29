"""Synthesizes the film's music bed: calm electronic, 90 BPM, 153 s, 48 kHz stereo -> audio/music.wav.

Pads on a four-chord loop, a soft plucked arpeggio, a light kick and hat that enter after the opening,
a hard 0.5 s silence before the pilot numbers (108.4 s) and a long final chord. Deterministic (fixed seed).
Run: python tools-music.py
"""
import wave
from pathlib import Path

import numpy as np

SR, DUR, BPM = 48000, 153.0, 90
BEAT = 60 / BPM
N = int(SR * DUR)
t = np.arange(N) / SR
rng = np.random.default_rng(7)


def hz(m):
    return 440.0 * 2 ** ((m - 69) / 12)


def lowpass(x, cutoff):
    a = np.exp(-2 * np.pi * cutoff / SR)
    y = np.empty_like(x)
    acc = 0.0
    for i in range(len(x)):  # one-pole, fine for a few million samples
        acc = (1 - a) * x[i] + a * acc
        y[i] = acc
    return y


# Am9 - Fmaj7 - C(add9) - G6, two bars each (bar = 4 beats)
CHORDS = [[57, 60, 64, 67, 71], [53, 57, 60, 64, 69], [48, 55, 60, 62, 64], [55, 59, 62, 64, 67]]
BAR = 4 * BEAT
CH_LEN = 2 * BAR

pad = np.zeros(N)
arp = np.zeros(N)
bass = np.zeros(N)
idx = (t // CH_LEN).astype(int) % 4
for c, notes in enumerate(CHORDS):
    mask = idx == c
    tt = t[mask]
    for m in notes:
        for det in (-0.06, 0.06):
            f = hz(m + det)
            pad[mask] += np.sin(2 * np.pi * f * tt) + 0.25 * np.sin(2 * np.pi * 2 * f * tt)
    bass[mask] += np.sin(2 * np.pi * hz(notes[0] - 12) * tt)
# smooth chord changes (crossfade by lowpassing the gain-weighted sum)
pad = lowpass(pad / 10, 900)

# arpeggio: a different pattern per scene so the loop does not repeat for 2:33
# (scene 1 sparse, 2 rising eighths, 3 wider, the attack only a low pulse, the pilot numbers sixteenths, the close calm)
SECTIONS = [  # start s, step in beats, pattern of chord-tone indexes, octave shift, gain
    (0.0, 1.0, [0, 2, 4, 2], 12, 0.7),
    (20.0, 0.5, [0, 2, 4, 3, 1, 3, 4, 2], 12, 0.8),
    (55.0, 0.5, [0, 4, 2, 4, 1, 4, 3, 4], 12, 0.75),
    (76.8, 1.0, [0, 0, 0, 0], -12, 0.9),
    (86.0, 0.5, [0, 2, 4, 3, 4, 2, 3, 1], 12, 0.8),
    (95.0, 0.5, [4, 3, 2, 0, 2, 3, 4, 1], 12, 0.75),
    (108.9, 0.25, [0, 2, 4, 2, 1, 3, 4, 3], 24, 0.5),
    (122.0, 0.5, [0, 2, 4, 3, 1, 3, 4, 2], 12, 0.7),
    (143.5, 1.0, [0, 4, 2, 4], 12, 0.5),
]
for si, (start, beats, pat, octv, g) in enumerate(SECTIONS):
    end = SECTIONS[si + 1][0] if si + 1 < len(SECTIONS) else DUR
    step = BEAT * beats
    k0 = int(np.ceil(start / step))
    for k in range(k0, int(end / step)):
        s = k * step
        c = int(s // CH_LEN) % 4
        m = CHORDS[c][pat[k % len(pat)]] + octv
        decay = 3 if octv < 0 else 7
        i0, i1 = int(s * SR), min(N, int((s + 0.6) * SR))
        tt = np.arange(i1 - i0) / SR
        arp[i0:i1] += g * np.sin(2 * np.pi * hz(m) * tt) * np.exp(-tt * decay) * (0.8 if k % 2 == 0 else 0.55)

kick = np.zeros(N)
hat = np.zeros(N)
for b in range(int(DUR / BEAT)):
    s = b * BEAT
    i0 = int(s * SR)
    if b % 2 == 0:
        L = int(0.25 * SR)
        tt = np.arange(min(L, N - i0)) / SR
        kick[i0:i0 + len(tt)] += np.sin(2 * np.pi * (50 * tt + 60 * (1 - np.exp(-tt * 30)) / 30)) * np.exp(-tt * 14)
    h0 = int((s + BEAT / 2) * SR)
    L = int(0.05 * SR)
    if h0 + L < N:
        hat[h0:h0 + L] += rng.standard_normal(L) * np.exp(-np.arange(L) / SR * 80)
hat = hat - lowpass(hat, 6000)

# arrangement: sparse and darker in scene 1, full in the middle, back to pads for the close
def ramp(a, b, x0, x1):
    return np.clip((t - x0) / max(x1 - x0, 1e-6), 0, 1) * (b - a) + a

drums = np.minimum(ramp(0, 1, 19.5, 21), 1 - ramp(0, 1, 143.5, 145))
drums = drums * (1 - 0.85 * ((t >= 76.8) & (t < 86.0)))     # the attack: almost no beat, only the low pulse
arp_g = np.minimum(ramp(0.35, 1, 14, 16), 1 - ramp(0, 0.6, 143.5, 146))
mix = 0.55 * pad + 0.22 * bass + 0.16 * arp * arp_g + drums * (0.35 * kick + 0.05 * hat)

# hard 0.5 s silence before the pilot numbers, re-entering with the first number
gate = np.ones(N)
gate[(t >= 108.35) & (t < 108.9)] = 0
gate *= np.clip((t - 108.9) / 0.4, 0, 1) * (t >= 108.9) + (t < 108.35)
mix *= gate

# long final note: from 146 s hold the tonic chord and let it ring out
end = t >= 146.0
tt = t[end] - 146.0
final = sum(np.sin(2 * np.pi * hz(m) * t[end]) for m in [45, 57, 60, 64, 71]) / 5
mix[end] = mix[end] * np.exp(-tt * 3) + 0.5 * final * (1 - np.exp(-tt * 4)) * np.exp(-tt * 0.45)
mix *= np.clip(t / 1.5, 0, 1)                     # gentle fade-in
mix *= np.clip((DUR - t) / 2.0, 0, 1)             # tail to silence at 153 s

mix /= np.max(np.abs(mix)) * 1.12
left = mix + 0.08 * np.roll(arp * arp_g, int(0.012 * SR)) * 0.16
right = mix + 0.08 * np.roll(arp * arp_g, int(0.019 * SR)) * 0.16
stereo = (np.stack([left, right], 1) * 32767 * 0.9).astype(np.int16)
out = Path(__file__).parent / 'audio' / 'music.wav'
with wave.open(str(out), 'wb') as w:
    w.setnchannels(2); w.setsampwidth(2); w.setframerate(SR); w.writeframes(stereo.tobytes())
print('wrote', out)
