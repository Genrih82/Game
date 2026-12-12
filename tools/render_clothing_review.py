"""Render a contact sheet from the Kotlin fit-test export; never modifies PNG assets."""
import argparse
import json
import re
import shutil
import subprocess
from pathlib import Path
from urllib.parse import urlencode

ROOT = Path(__file__).resolve().parents[1]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--item', default='all', choices=('all', 'none', 'blue_shirt', 'pink_shirt', 'blue_hoodie', 'pink_hoodie', 'dress', 'overalls', 'jacket'))
    parser.add_argument('--pet', choices=('cat', 'dog', 'mouse', 'capybara', 'rabbit', 'fox', 'panda'))
    parser.add_argument('--pose', default='idle', choices=('idle', 'walk', 'dance', 'jump', 'rest', 'wave'))
    parser.add_argument('--wave-frame', type=int, default=3, choices=range(8))
    parser.add_argument('--dark', action='store_true')
    parser.add_argument('--output', type=Path, required=True)
    args = parser.parse_args()
    report = ROOT / 'app/build/reports/clothing-fit/meshes.json'
    if not report.exists():
        parser.error('Run FittedClothingTest through gradle-run to export the actual runtime mesh first.')
    components = ROOT / 'app/src/main/java/com/learnlock/app/ui/components'
    sources = [components / (name + '.kt') for name in (
        'GarmentFit', 'FittedClothing', 'SleeveFitting', 'PetArtGeometry',
        'AnimalOutfits', 'PetSkeleton', 'PetComposite', 'PetWaveRig', 'GreetingMotion')]
    sources.append(ROOT / 'design/pets/art-manifest.json')
    if any(source.stat().st_mtime > report.stat().st_mtime for source in sources):
        parser.error('Runtime mesh export is stale. Rerun FittedClothingTest before rendering.')
    data = json.loads(report.read_text())
    candidates = [{'pet': pet, 'item': 'none'} for pet in data['pets']] if args.item == 'none' else data['cases']
    cases = [c for c in candidates if (args.item == 'all' or c['item'] == args.item) and (not args.pet or c['pet'] == args.pet)]
    columns = min(7, len(cases))
    width = 1400 if columns > 1 else 680
    rows = (len(cases) + columns - 1) // columns
    height = 100 + rows * (width // columns + 65)
    browser = shutil.which('chromium') or shutil.which('google-chrome')
    if not browser:
        parser.error('Chromium is required for the WebGL contact sheet.')
    parameters = dict(item=args.item, pose=args.pose, waveFrame=args.wave_frame, dark='1' if args.dark else '0')
    if args.pet:
        parameters['pet'] = args.pet
    url = (ROOT / 'design/pets/clothing-fit-review.html').as_uri() + '?' + urlencode(parameters)
    output = args.output.resolve()
    output.parent.mkdir(parents=True, exist_ok=True)
    result = subprocess.run([
        browser, '--headless', '--no-sandbox', '--disable-dev-shm-usage',
        '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist',
        '--allow-file-access-from-files', '--hide-scrollbars', '--dump-dom',
        '--virtual-time-budget=20000', f'--window-size={width},{height}',
        f'--screenshot={output}', url
    ], capture_output=True, text=True, timeout=90)
    title = re.search(r'<title>(.*?)</title>', result.stdout)
    title = title.group(1) if title else 'missing document title'
    if result.returncode or not title.startswith('READY') or not output.exists():
        raise SystemExit(f'Clothing preview failed: {title} (exit {result.returncode})')
    print(json.dumps(dict(file=str(output), bytes=output.stat().st_size, combinations=len(cases), pose=args.pose), ensure_ascii=False))


if __name__ == '__main__':
    main()
