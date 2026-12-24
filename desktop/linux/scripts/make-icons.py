#!/usr/bin/env python3
"""Draws the two keyboards' icons as SVG outlines (needs fontTools; run on a Mac, for its Bangla font).

    python3 desktop/linux/scripts/make-icons.py
"""
from pathlib import Path

from fontTools.pens.boundsPen import BoundsPen
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.ttLib import TTCollection

OUT = Path(__file__).resolve().parent.parent / "data"
FONT = "/System/Library/Fonts/KohinoorBangla.ttc"  # the same font and weight as the Windows icons

font = TTCollection(FONT).fonts[2]
glyphs, names = font.getGlyphSet(), font.getBestCmap()
for file, letter, tile in (("jolpai-avro", "অ", "#6E8A2C"), ("jolpai-bijoy", "ক", "#3F521A")):
    glyph = glyphs[names[ord(letter)]]
    bounds = BoundsPen(glyphs)
    glyph.draw(bounds)
    x0, y0, x1, y1 = bounds.bounds
    scale = 20.5 / max(x1 - x0, y1 - y0)
    path = SVGPathPen(glyphs, ntos=lambda n: f"{n:g}")
    glyph.draw(path)
    move = f"translate({16 - scale * (x0 + x1) / 2:.3f} {16 + scale * (y0 + y1) / 2:.3f}) scale({scale:.5f} {-scale:.5f})"
    (OUT / f"{file}.svg").write_text(
        f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 32 32"><rect x="1" y="1" width="30" height="30" rx="7" fill="{tile}"/>'
        f'<path fill="#fff" transform="{move}" d="{path.getCommands()}"/></svg>\n')
