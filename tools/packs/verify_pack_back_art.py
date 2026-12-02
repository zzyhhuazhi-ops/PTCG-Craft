"""Check shipped pack-back coverage and preservation of the downloaded card back."""
import hashlib
import json
from pathlib import Path
from PIL import Image

root = Path(__file__).resolve().parents[2]
resources = root / 'src/main/resources'
textures = resources / 'assets/ptcglive/textures'
manifest = json.loads((resources / 'data/ptcglive/packs/self-designed-back-art.json').read_text(encoding='utf-8'))
fronts = {p.relative_to(textures / 'item/booster_packs') for p in (textures / 'item/booster_packs').rglob('*.png')}
backs = {p.relative_to(textures / 'gui/pack_backs') for p in (textures / 'gui/pack_backs').rglob('*.png')}
assert fronts == backs, f'Back coverage mismatch: {fronts ^ backs}'
assert len(manifest['packs']) == len(backs)
hashes = set()
for row in manifest['packs']:
    p = textures / 'gui/pack_backs' / row['setId'] / (row['variant'] + '.png')
    with Image.open(p) as image:
        assert image.size == (768, 1280), p
        assert image.mode == 'RGBA' or (image.mode == 'P' and 'transparency' in image.info), p
    hashes.add(hashlib.sha256(p.read_bytes()).hexdigest())
assert len(hashes) == len(backs), 'Duplicate reverse textures'
card_path = textures / 'gui/pack_opening/card_back.png'
source = json.loads((card_path.parent / 'art-provenance.json').read_text(encoding='utf-8-sig'))
assert hashlib.sha256(card_path.read_bytes()).hexdigest().upper() == source['sha256'] == source['originalSha256']
with Image.open(card_path) as image:
    assert image.size == (1024, 1420) and image.mode == 'RGBA'
    assert all(image.getpixel(point)[3] == 0 for point in [(0, 0), (1023, 0), (0, 1419), (1023, 1419)])
print(f'PASS: {len(backs)} matching unique pack backs, 768x1280 RGBA; original 1024x1420 blue card back, transparent corners, unchanged SHA256.')
