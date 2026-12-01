"""Generate PetMin's original, offline quiz feedback sounds (standard library only)."""
import math
from pathlib import Path
import struct
import wave

RATE = 22050
OUTPUT = Path(__file__).resolve().parents[2] / "app/src/main/res/raw"


def create(name, notes):
    samples = []
    for frequency, duration in notes:
        frequencies = frequency if isinstance(frequency, tuple) else (frequency,)
        count = round(RATE * duration)
        for index in range(count):
            progress = index / (count - 1)
            decay = 0.8 if len(frequencies) > 1 else 2
            envelope = math.sin(math.pi * progress) ** 0.7 * math.exp(-decay * progress)
            tone = 0
            for pitch in frequencies:
                phase = 2 * math.pi * pitch * index / RATE
                tone += (math.sin(phase) + 0.18 * math.sin(2 * phase)) / len(frequencies)
            samples.append(round(14000 * envelope * tone))
        samples.extend([0] * round(RATE * 0.015))
    assert 0 < max(abs(sample) for sample in samples) < 32767
    OUTPUT.mkdir(parents=True, exist_ok=True)
    target = OUTPUT / name
    with wave.open(str(target), "wb") as sound:
        sound.setnchannels(1)
        sound.setsampwidth(2)
        sound.setframerate(RATE)
        sound.writeframes(struct.pack(f"<{len(samples)}h", *samples))
    with wave.open(str(target), "rb") as sound:
        assert sound.getnchannels() == 1 and sound.getsampwidth() == 2
        assert 0.1 < sound.getnframes() / sound.getframerate() < 3
        assert sound.getnframes() == len(samples)
    print(f"{target.name}: {len(samples) / RATE:.2f} s, PCM mono 16-bit, no clipping")


if __name__ == "__main__":
    create("quiz_correct.wav", [(523.25, 0.10), (659.25, 0.10), (783.99, 0.12), (1046.5, 0.20)])
    create("quiz_incorrect.wav", [(392.00, 0.14), (329.63, 0.22)])
    create("quiz_complete.wav", [
        (523.25, 0.10), (659.25, 0.10), (783.99, 0.12),
        (1046.50, 0.12), (1174.66, 0.14), (1318.51, 0.12),
        ((261.63, 523.25, 659.25, 783.99, 1046.50), 0.85),
    ])
