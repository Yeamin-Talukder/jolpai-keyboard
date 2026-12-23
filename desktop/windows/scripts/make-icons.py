#!/usr/bin/env python3
"""Draws Jolpai's Windows icons into desktop/windows/resources (needs Pillow; run on a Mac, for its Bangla font).

    python3 desktop/windows/scripts/make-icons.py
"""
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

HERE = Path(__file__).resolve().parent.parent
OUT = HERE / "resources"
FONT = "/System/Library/Fonts/KohinoorBangla.ttc"
SIZES = [16, 20, 24, 32, 40, 48, 64, 128, 256]


def keyboard_icon(letter: str, tile: str) -> Image.Image:
    """A white letter on an olive tile, readable on a light and on a dark taskbar."""
    big = 1024
    image = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    draw.rounded_rectangle((32, 32, big - 33, big - 33), radius=220, fill=tile)
    font = ImageFont.truetype(FONT, 760, index=2)
    box = draw.textbbox((0, 0), letter, font=font)
    x = (big - (box[2] - box[0])) / 2 - box[0]
    y = (big - (box[3] - box[1])) / 2 - box[1]
    draw.text((x, y), letter, font=font, fill="white")
    return image


def save(image: Image.Image, name: str, sizes=SIZES) -> None:
    image.resize((sizes[-1], sizes[-1]), Image.LANCZOS).save(OUT / name, sizes=[(s, s) for s in sizes], bitmap_format="bmp",
        append_images=[image.resize((s, s), Image.LANCZOS) for s in sizes[:-1]])


OUT.mkdir(exist_ok=True)
save(Image.open(HERE.parent.parent / "website/images/icon-512.png").convert("RGBA"), "Jolpai.ico")
save(keyboard_icon("অ", "#6E8A2C"), "Avro.ico", SIZES[:7])
save(keyboard_icon("ক", "#3F521A"), "Bijoy.ico", SIZES[:7])
