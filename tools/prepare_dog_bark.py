"""Prepare the current licensed double bark. Source: docs/AUDIO_SOURCES.md."""
import argparse
import json
from pathlib import Path
from prepare_pet_recordings import prepare, ROOT

if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('source', type=Path)
    parser.add_argument('--ffmpeg', required=True)
    args = parser.parse_args()
    spec = next(item for item in json.loads((ROOT / 'tools/pet_audio_sources.json').read_text()) if item['pet'] == 'dog')
    spec['file'] = args.source.name
    prepare(spec, args.source.parent, args.ffmpeg)
