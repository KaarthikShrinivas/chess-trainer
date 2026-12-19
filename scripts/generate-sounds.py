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


def resonate(signal: np.ndarray, freq: float, decay: float) -> np.ndarray:
    """Two-pole resonator: rings at [freq] Hz and dies away with time constant [decay] seconds.

    Driving resonators with noise (instead of adding pure sines) is what makes the result sound
    like a struck object rather than a synthesiser.
    """
    radius = np.exp(-1.0 / (decay * RATE))
    theta = 2 * np.pi * freq / RATE
    a1, a2 = -2 * radius * np.cos(theta), radius * radius
    gain = 1 - radius
    out = np.zeros_like(signal)
    y1 = y2 = 0.0
    for i, x in enumerate(signal):
        y = gain * x - a1 * y1 - a2 * y2
        out[i] = y
        y2, y1 = y1, y
    return out / (np.max(np.abs(out)) + 1e-12)


def lowpass(signal: np.ndarray, cutoff: float) -> np.ndarray:
    """One-pole low-pass, used to soften the contact (felt under the piece)."""
    alpha = 1 - np.exp(-2 * np.pi * cutoff / RATE)
    out = np.zeros_like(signal)
    y = 0.0
    for i, x in enumerate(signal):
        y += alpha * (x - y)
        out[i] = y
    return out


def contact(length: float, softness: float) -> np.ndarray:
    """The impact itself: a short noise burst under a half-sine pulse. Softer = longer, duller."""
    n = int(RATE * length)
    pulse_len = max(8, int(RATE * softness))
    burst = RNG.normal(0, 1, n)
    envelope = np.zeros(n)
    envelope[:pulse_len] = np.sin(np.linspace(0, np.pi, pulse_len))
    return lowpass(burst * envelope, cutoff=6000 * (0.0012 / softness))


def room(signal: np.ndarray, amount: float = 0.12) -> np.ndarray:
    """A few early reflections and a faint tail, like a table in a quiet room."""
    out = np.concatenate([signal, silence(0.09)])
    for delay, gain in [(0.007, 0.35), (0.013, 0.22), (0.021, 0.14), (0.034, 0.08)]:
        start = int(RATE * delay)
        out[start:start + signal.size] += amount * gain * 3 * signal
    return out


def knock(pitch: float, loudness: float = 1.0, length: float = 0.18, softness: float = 0.0018) -> np.ndarray:
    """A weighted wooden piece set down on a wooden board.

    Three layers, each from the same contact: the piece (bright, short wooden modes), the board
    (low, hollow body modes that ring a little longer) and the click of the contact itself.
    """
    hit = contact(length, softness)
    piece_modes = [(1.0, 1.0, 0.016), (1.71, 0.6, 0.011), (2.63, 0.35, 0.007), (3.9, 0.18, 0.004)]
    board_modes = [(118, 0.7, 0.030), (185, 0.9, 0.050), (262, 0.6, 0.038), (395, 0.35, 0.026)]
    piece = sum(amp * resonate(hit, pitch * ratio, decay) for ratio, amp, decay in piece_modes)
    board = sum(amp * resonate(hit, freq, decay) for freq, amp, decay in board_modes)
    click = hit / (np.max(np.abs(hit)) + 1e-12)
    t = np.arange(hit.size) / RATE
    fade = np.exp(-t / (length / 3))
    return room(loudness * fade * (0.45 * piece + 1.0 * board + 0.08 * click))


def marimba(pitch: float, length: float = 0.5, loudness: float = 0.5) -> np.ndarray:
    """Warm wooden bar tone (fundamental plus the bar's 4x overtone) for promotions and game end."""
    t = np.arange(int(RATE * length)) / RATE
    tone = np.sin(2 * np.pi * pitch * t) * np.exp(-t / 0.22) + 0.25 * np.sin(2 * np.pi * pitch * 3.93 * t) * np.exp(-t / 0.05)
    return room(loudness * np.minimum(1.0, t / 0.002) * tone, amount=0.08)


def mix(*parts: tuple) -> np.ndarray:
    """Mixes (offset_seconds, samples) parts into one buffer."""
    end = max(int(RATE * offset) + samples.size for offset, samples in parts)
    out = np.zeros(end)
    for offset, samples in parts:
        start = int(RATE * offset)
        out[start:start + samples.size] += samples
    return out


RECIPES = {
    # A weighted, felt-bottomed piece placed on a wooden board: warm and short.
    "sound_move": lambda: knock(680),
    # The captured piece is knocked aside (crisp wood-on-wood clack), then the capturing piece lands firmly.
    "sound_capture": lambda: mix((0.0, knock(1300, 0.6, 0.07, 0.0005)), (0.04, knock(720, 1.3, 0.2, 0.0012))),
    # King, then rook: two placements, the second a touch lower.
    "sound_castle": lambda: mix((0.0, knock(680)), (0.11, knock(600, 0.9))),
    # A firmer placement with a faint high bar tone.
    "sound_check": lambda: mix((0.0, knock(860, 1.25, 0.18, 0.0010)), (0.01, marimba(1568, 0.25, 0.16))),
    "sound_promote": lambda: mix((0.0, knock(680)), (0.06, marimba(784, 0.4, 0.4)), (0.14, marimba(1175, 0.5, 0.4))),
    # Rising three-note arpeggio.
    "sound_game_end": lambda: mix((0.0, marimba(523)), (0.12, marimba(659)), (0.24, marimba(784, 0.7))),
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
