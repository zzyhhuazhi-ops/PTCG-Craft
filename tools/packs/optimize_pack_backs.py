"""Losslessly compress generated pack reverses before distributing them."""
from concurrent.futures import ThreadPoolExecutor
from io import BytesIO
from pathlib import Path
from tempfile import NamedTemporaryFile

from PIL import Image


ROOT = Path(__file__).resolve().parents[2]
BACKS = ROOT / "src/main/resources/assets/ptcglive/textures/gui/pack_backs"


def optimize(path):
    original_size = path.stat().st_size
    with Image.open(path) as original:
        if original.mode == "P" and "transparency" in original.info:
            return 0
        original.load()
        if original.mode != "RGBA" or original.info or original.is_animated:
            raise ValueError(f"Expected a plain RGBA pack reverse: {path}")
        buffer = BytesIO()
        original.save(buffer, format="PNG", optimize=True)
        if buffer.tell() >= original_size:
            return 0
        with Image.open(buffer) as candidate:
            if candidate.size != original.size or candidate.tobytes() != original.tobytes():
                raise ValueError(f"PNG pixel mismatch: {path}")

    data = buffer.getvalue()
    temp = NamedTemporaryFile(dir=path.parent, suffix=".tmp", delete=False)
    temp_path = Path(temp.name)
    try:
        with temp:
            temp.write(data)
        temp_path.replace(path)
    finally:
        temp_path.unlink(missing_ok=True)
    return original_size - len(data)


if __name__ == "__main__":
    paths = sorted(BACKS.rglob("*.png"))
    if not paths:
        raise SystemExit("No pack reverses found")
    with ThreadPoolExecutor(max_workers=6) as workers:
        saved = sum(workers.map(optimize, paths))
    print(f"Checked {len(paths)} pack reverses, saved {saved:,} bytes")
