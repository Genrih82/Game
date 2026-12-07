"""Archived sound prototypes only. App voices use licensed recordings; see prepare_pet_recordings.py."""
import math
import random
import wave
from pathlib import Path
from array import array

RATE = 22050
DEST = Path(__file__).resolve().parents[1] / 'build/pet-sound-prototypes'
DEST.mkdir(parents=True, exist_ok=True)

def voice(pet, duration, pulses, pitch, noise=0.0):
    rng = random.Random(pet)
    data = []
    phase = 0.0
    low_noise = 0.0
    for i in range(int(RATE * duration)):
        t = i / RATE
        u = t / duration
        frequency = pitch(u)
        phase += 2 * math.pi * frequency / RATE
        envelope = 0.0
        for start, length in pulses:
            v = (t - start) / length
            if 0 < v < 1:
                envelope = max(envelope, math.sin(math.pi * v) ** 1.5)
        low_noise += 0.18 * (rng.uniform(-1, 1) - low_noise)
        # A rounded voice, without sharp square waves or high volume peaks.
        tone = math.sin(phase) + 0.3 * math.sin(2 * phase) + 0.13 * math.sin(3 * phase)
        if pet == 'cat':
            tone += 0.20 * math.sin(4 * phase) * math.sin(math.pi * u)
        sample = envelope * (0.17 * tone * (1 - noise) + low_noise * noise * 0.75)
        data.append(round(max(-0.8, min(0.8, sample)) * 32767))
    with wave.open(str(DEST / f'pet_{pet}.wav'), 'wb') as out:
        out.setnchannels(1)
        out.setsampwidth(2)
        out.setframerate(RATE)
        out.writeframes(array('h', data).tobytes())

voice('cat', .65, [(0, .62)], lambda u: 430 + 360 * math.sin(math.pi * u) - 190 * u)
# Do not overwrite pet_dog.wav: use prepare_dog_bark.py (see docs/AUDIO_SOURCES.md).
voice('mouse', .40, [(0, .12), (.19, .14)], lambda u: 1500 + 700 * math.sin(math.pi * u))
voice('capybara', .55, [(0, .23), (.31, .20)], lambda u: 650 + 330 * math.sin(2 * math.pi * u))
voice('rabbit', .40, [(0, .13), (.19, .17)], lambda u: 320 + 90 * math.sin(5 * u), .85)
voice('fox', .48, [(0, .16), (.23, .21)], lambda u: 850 - 390 * u + 110 * math.sin(12 * u), .12)
voice('panda', .55, [(0, .22), (.29, .23)], lambda u: 130 + 35 * math.sin(12 * u), .50)


if __name__ == '__main__':
    import argparse
    import shutil
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--restore-cat', action='store_true', help='Restore the original app cat voice')
    if parser.parse_args().restore_cat:
        shutil.copyfile(DEST / 'pet_cat.wav', Path(__file__).resolve().parents[1] / 'app/src/main/res/raw/pet_cat.wav')
