#!/usr/bin/env python3
"""Generates the app's original board sounds (wooden piece knocks) as WAV files.

The sounds are synthesised from scratch, so they are original to this project and
GPL v3 like the rest of the code. Re-run after changing a recipe:

    python3 scripts/generate-sounds.py app/src/main/res/raw
"""
import sys
import wave
from pathlib import Path

import numpy as np

RATE = 44100
PEAK = 0.7  # about -3 dBFS
RNG = np.random.default_rng(seed=7)  # fixed seed: identical files on every run


def silence(seconds: float) -> np.ndarray:
    return np.zeros(int(RATE * seconds))


def knock(pitch: float, loudness: float = 1.0, length: float = 0.12) -> np.ndarray:
    """A wooden piece set down on a wooden board: a click plus a few fast-decaying body modes."""
    t = np.arange(int(RATE * length)) / RATE
    # Inharmonic modes of a small wooden block; higher modes die faster.
    modes = [(1.0, 1.0, 0.030), (2.32, 0.55, 0.018), (3.87, 0.30, 0.011), (5.41, 0.15, 0.007)]
    body = sum(amp * np.sin(2 * np.pi * pitch * ratio * t) * np.exp(-t / decay) for ratio, amp, decay in modes)
    thump = 0.6 * np.sin(2 * np.pi * 130 * t) * np.exp(-t / 0.015)
    click = RNG.normal(0, 1, t.size) * np.exp(-t / 0.0015)
    attack = np.minimum(1.0, t / 0.0004)  # avoids a hard edge
    return loudness * attack * (body + thump + 0.5 * click)


def bell(pitch: float, length: float = 0.45, loudness: float = 0.5) -> np.ndarray:
    """Soft bell tone for notifications such as game end."""
    t = np.arange(int(RATE * length)) / RATE
    tone = np.sin(2 * np.pi * pitch * t) + 0.3 * np.sin(2 * np.pi * pitch * 2.01 * t)
    return loudness * np.minimum(1.0, t / 0.005) * tone * np.exp(-t / 0.15)


def mix(*parts: tuple) -> np.ndarray:
    """Mixes (offset_seconds, samples) parts into one buffer."""
    end = max(int(RATE * offset) + samples.size for offset, samples in parts)
    out = np.zeros(end)
    for offset, samples in parts:
        start = int(RATE * offset)
        out[start:start + samples.size] += samples
    return out


RECIPES = {
    "sound_move": lambda: knock(520),
    "sound_capture": lambda: mix((0.0, knock(610, 0.7)), (0.028, knock(440, 1.2, 0.14))),
    "sound_castle": lambda: mix((0.0, knock(520)), (0.11, knock(470, 0.9))),
    "sound_check": lambda: mix((0.0, knock(700, 1.1)), (0.0, bell(1400, 0.18, 0.25))),
    "sound_promote": lambda: mix((0.0, knock(520)), (0.07, bell(880, 0.2, 0.3)), (0.15, bell(1320, 0.3, 0.3))),
    "sound_game_end": lambda: mix((0.0, bell(660)), (0.18, bell(990))),
}


def write_wav(path: Path, samples: np.ndarray) -> None:
    samples = np.concatenate([samples, silence(0.02)])
    fade = min(256, samples.size)
    samples[-fade:] *= np.linspace(1, 0, fade)
    scaled = samples / np.max(np.abs(samples)) * PEAK
    pcm = (scaled * 32767).astype("<i2")
    with wave.open(str(path), "wb") as out:
        out.setnchannels(1)
        out.setsampwidth(2)
        out.setframerate(RATE)
        out.writeframes(pcm.tobytes())


def main() -> None:
    if len(sys.argv) != 2:
        sys.exit("usage: generate-sounds.py <output-dir>")
    target = Path(sys.argv[1])
    target.mkdir(parents=True, exist_ok=True)
    for name, recipe in RECIPES.items():
        write_wav(target / f"{name}.wav", recipe())
        print(f"wrote {name}.wav")


if __name__ == "__main__":
    main()
