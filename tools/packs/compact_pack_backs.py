"""Compact existing pack backs without resizing or changing their alpha channel."""
from io import BytesIO
from pathlib import Path
from concurrent.futures import ThreadPoolExecutor
import numpy as np
from PIL import Image

root = Path(__file__).resolve().parents[2]
backs = root / "src/main/resources/assets/ptcglive/textures/gui/pack_backs"

def compact(path):
    with Image.open(path) as source:
        if source.mode == "P":
            return 0
        if source.mode != "RGBA" or source.info or source.is_animated:
            raise ValueError(f"Unexpected image format: {path}")
        pixels = np.asarray(source)
        alpha = pixels[:, :, 3]
        edge = alpha != 255
        # Keep every translucent edge colour and its exact opacity.
        edge_colors, edge_indices = np.unique(pixels[edge], axis=0, return_inverse=True)
        count = 256 - len(edge_colors)
        if count < 128:
            return 0
        colors = source.convert("RGB").quantize(colors=count, method=Image.Quantize.MEDIANCUT)
        indices = np.array(colors)
        indices[edge] = count + edge_indices.reshape(-1)
        compacted = Image.frombytes("P", source.size, indices.tobytes())
        palette = colors.getpalette()[:3 * count] + edge_colors[:, :3].ravel().tolist()
        compacted.putpalette(palette)
        opacity = bytes([255] * count + edge_colors[:, 3].tolist())
        out = BytesIO()
        compacted.save(out, "PNG", transparency=opacity, optimize=True)
        with Image.open(out) as check:
            result = np.asarray(check.convert("RGBA"))
            if not np.array_equal(result[:, :, 3], alpha):
                raise ValueError(f"Alpha mismatch: {path}")
            delta = result[:, :, :3].astype(np.float32) - pixels[:, :, :3]
            if np.mean(delta * delta) > 9:
                return 0
    data = out.getvalue()
    saved = path.stat().st_size - len(data)
    if saved > 0:
        temp = path.with_suffix(".png.tmp")
        temp.write_bytes(data)
        temp.replace(path)
        return saved
    return 0

if __name__ == "__main__":
    with ThreadPoolExecutor(max_workers=2) as workers:
        sizes = list(workers.map(compact, sorted(backs.rglob("*.png"))))
    print(f"Optimized {sum(x > 0 for x in sizes)}/{len(sizes)} images; saved {sum(sizes):,} bytes")
