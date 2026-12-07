"""Prepare licensed pet recordings. See pet_audio_sources.json and docs/AUDIO_SOURCES.md."""
from pathlib import Path
from array import array
import argparse
import hashlib
import json
import math
import subprocess
import tempfile
import wave

ROOT = Path(__file__).resolve().parents[1]


def prepare(spec, folder, ffmpeg):
    source = folder / spec['file']
    if hashlib.sha256(source.read_bytes()).hexdigest() != spec['source_sha256']:
        raise ValueError(f"Unexpected recording: {source.name}")
    filters = list(spec.get('filters', ['highpass=f=100', 'lowpass=f=7200', 'afftdn=nr=10:nf=-40']))
    if spec.get('pitch_factor', 1) != 1:
        filters += [f"asetrate={22050 * spec['pitch_factor']:.0f}", 'aresample=22050']
    with tempfile.TemporaryDirectory() as temporary:
        decoded = Path(temporary) / 'decoded.wav'
        subprocess.run([
            ffmpeg, '-v', 'error', '-y', '-i', str(source),
            '-ss', str(spec['start']), '-t', str(spec['duration']),
            '-ac', '1', '-ar', '22050', '-c:a', 'pcm_s16le',
            '-af', ','.join(['aresample=22050'] + filters), str(decoded)
        ], check=True)
        with wave.open(str(decoded)) as audio:
            samples = array('h', audio.readframes(audio.getnframes()))
    if not samples:
        raise ValueError(f"Empty recording: {source.name}")
    # Similar RMS across voices, with a conservative peak ceiling and soft edges.
    mean = sum(samples) / len(samples)
    centered = [value - mean for value in samples]
    peak = max(abs(value) for value in centered)
    rms = math.sqrt(sum(value * value for value in centered) / len(centered))
    gain = min(.55 * 32767 / max(1, peak), spec.get('rms_target', .09) * 32767 / max(1, rms))
    fade = round(spec.get('fade_ms', 10) / 1000 * 22050)
    for i, value in enumerate(centered):
        edge = min(1, i / fade, (len(samples) - i - 1) / fade)
        samples[i] = round(value * gain * edge)
    repeat = spec.get('repeat', 1)
    if repeat > 1:
        bark = array('h', samples)
        pause = array('h', [0]) * round(spec.get('gap_ms', 140) / 1000 * 22050)
        for _ in range(repeat - 1):
            samples.extend(pause)
            samples.extend(bark)
    target = ROOT / f"app/src/main/res/raw/pet_{spec['pet']}.wav"
    with wave.open(str(target), 'wb') as audio:
        audio.setnchannels(1)
        audio.setsampwidth(2)
        audio.setframerate(22050)
        audio.writeframes(samples.tobytes())
    print(f"{spec['pet']}: {len(samples)/22050:.2f} s")


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--sources', type=Path, required=True)
    parser.add_argument('--ffmpeg', required=True)
    parser.add_argument('--pet', action='append', help='Prepare only the selected pet(s); preserve all other voices')
    args = parser.parse_args()
    for spec in json.loads((ROOT / 'tools/pet_audio_sources.json').read_text()):
        if not args.pet or spec['pet'] in args.pet:
            prepare(spec, args.sources, args.ffmpeg)
