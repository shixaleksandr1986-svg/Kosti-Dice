#!/usr/bin/env python3
"""Turn a portrait photo into a layered graphite-pencil drawing.

Usage: python graphite_portrait.py input.jpg output.png
Requires Pillow and NumPy.
"""
from __future__ import annotations
import sys
from pathlib import Path
import numpy as np
from PIL import Image, ImageFilter, ImageOps, ImageEnhance


def graphite_render(source: Image.Image) -> Image.Image:
    """Render a monochrome graphite study while preserving facial structure."""
    rgb = ImageOps.exif_transpose(source).convert("RGB")
    gray = ImageOps.grayscale(rgb)
    gray = ImageEnhance.Contrast(gray).enhance(1.18)
    gray = ImageEnhance.Brightness(gray).enhance(1.08)

    inverted = ImageOps.invert(gray)
    blur = inverted.filter(ImageFilter.GaussianBlur(radius=18))
    a = np.asarray(gray, dtype=np.float32) / 255.0
    b = np.asarray(blur, dtype=np.float32) / 255.0
    dodge = np.clip(a / np.maximum(1.0 - b, 0.12), 0.0, 1.0)
    pencil = Image.fromarray((dodge * 255).astype(np.uint8), "L")
    pencil = Image.blend(pencil, gray, 0.48)

    edges = gray.filter(ImageFilter.FIND_EDGES).filter(ImageFilter.GaussianBlur(0.55))
    edges = ImageOps.autocontrast(edges).point(lambda p: int(p * 0.34))
    pencil = Image.blend(pencil, ImageOps.invert(edges), 0.12)
    pencil = ImageEnhance.Contrast(pencil).enhance(1.28)

    arr = np.asarray(pencil, dtype=np.float32)
    h, w = arr.shape
    yy, xx = np.mgrid[0:h, 0:w]
    grain = (np.sin(xx * 0.73 + yy * 0.19) + np.sin(yy * 0.61 - xx * 0.13)) * 0.42
    grain += np.random.default_rng(1986).normal(0, 1.15, (h, w))
    arr = np.clip(arr + grain, 0, 255).astype(np.uint8)

    paper = np.empty((h, w, 3), dtype=np.uint8)
    paper[:] = (247, 244, 235)
    ink = (255 - arr).astype(np.float32) / 255.0
    for c, tone in enumerate((58, 57, 55)):
        paper[:, :, c] = np.clip(
            paper[:, :, c].astype(np.float32) * (1 - ink * 0.88) + tone * ink * 0.88,
            0, 255
        )
    result = Image.fromarray(paper, "RGB")

    nx = (xx - w / 2) / (w * 0.78)
    ny = (yy - h / 2) / (h * 0.78)
    falloff = np.clip((nx * nx + ny * ny - 0.20) * 55, 0, 34).astype(np.uint8)
    mask = Image.fromarray(falloff, "L").filter(ImageFilter.GaussianBlur(35))
    shade = Image.new("RGB", (w, h), (80, 78, 74))
    return Image.composite(shade, result, mask)


def main() -> None:
    if len(sys.argv) != 3:
        raise SystemExit("Usage: python graphite_portrait.py input.jpg output.png")
    source_path, output_path = map(Path, sys.argv[1:])
    with Image.open(source_path) as source:
        result = graphite_render(source)
    result.save(output_path, format="PNG", optimize=True)
    print(f"Saved graphite portrait: {output_path}")


if __name__ == "__main__":
    main()
