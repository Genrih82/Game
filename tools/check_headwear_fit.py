"""Проверка контакта уборов с реальной шерстью на PNG (Pillow, без изменения изображений)."""
from pathlib import Path
import json
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
manifest = json.loads((ROOT / 'design/pets/art-manifest.json').read_text())
assets = ROOT / 'app/src/main/res/drawable-nodpi'
hats = Image.open(assets / 'outfits_hats.png').convert('RGBA')
widths = dict(crown=.33, cap=.36, beanie=.36, party_hat=.25, wizard_hat=.36)
contacts = dict(crown=.779, cap=.762, beanie=.770, party_hat=.845, wizard_hat=.842)
checks = 0
for pet_id, fit in manifest['pets'].items():
    pet = Image.open(assets / fit['file']).convert('RGBA')
    for item_id, desired_width in widths.items():
        l, t, r, b = manifest['items'][item_id]['source']
        aspect = (b - t) * hats.height / ((r - l) * hats.width)
        contact = contacts[item_id]
        contact_y = min(fit['hat'][1] + (.015 if item_id == 'crown' else 0),
                        min(fit['leftEye'][1], fit['rightEye'][1]) - .075)
        height = min(desired_width * aspect, (contact_y + .085) / contact)
        top = contact_y - height * contact
        source_x = int((l + r) * hats.width / 2)
        last_y = max(y for y in range(int(t * hats.height), int(b * hats.height))
                     if hats.getpixel((source_x, y))[3] > 200)
        fraction = (last_y / hats.height - t) / (b - t)
        x = int(fit['hat'][0] * pet.width)
        y = int((top + height * fraction) * pet.height)
        assert pet.getpixel((x, y))[3] > 128, f'floating hat: {pet_id}/{item_id}'
        checks += 1
    if pet_id in ('rabbit', 'capybara'):
        x, y = fit['hairBow']
        assert pet.getpixel((int(x * pet.width), int(y * pet.height)))[3] > 128, f'floating bow: {pet_id}'
        checks += 1
print(f'Headwear PNG contact checks: {checks} passed')
