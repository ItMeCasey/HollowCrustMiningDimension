#!/usr/bin/env python3
"""Slice uniform sprite sheets into individual PNG tiles with transparent backgrounds."""
import argparse
from pathlib import Path
from PIL import Image


def slice_sheet(input_path: Path, out_dir: Path, cols: int, rows: int, target_size: int, prefix: str) -> None:
    out_dir.mkdir(parents=True, exist_ok=True)
    img = Image.open(input_path).convert("RGBA")
    w, h = img.size
    cell_w = w / cols
    cell_h = h / rows

    idx = 0
    for r in range(rows):
        for c in range(cols):
            left = int(round(c * cell_w))
            top = int(round(r * cell_h))
            right = int(round((c + 1) * cell_w))
            bottom = int(round((r + 1) * cell_h))
            crop = img.crop((left, top, right, bottom))
            resized = crop.resize((target_size, target_size), Image.Resampling.NEAREST)
            out_file = out_dir / f"{prefix}_{r}_{c}_{idx:02d}.png"
            resized.save(out_file)
            idx += 1


def main() -> None:
    parser = argparse.ArgumentParser(description="Slice sprite sheets into fixed-size PNGs.")
    parser.add_argument("input_png", type=Path)
    parser.add_argument("output_dir", type=Path)
    parser.add_argument("--cols", type=int, required=True)
    parser.add_argument("--rows", type=int, required=True)
    parser.add_argument("--size", type=int, required=True)
    parser.add_argument("--prefix", type=str, default="tile")
    args = parser.parse_args()
    slice_sheet(args.input_png, args.output_dir, args.cols, args.rows, args.size, args.prefix)


if __name__ == "__main__":
    main()
