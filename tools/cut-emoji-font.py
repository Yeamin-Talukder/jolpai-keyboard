#!/usr/bin/env python3
# Cuts Noto Color Emoji down to the emoji added in Emoji <min version> and later, for
# keyboard-ui/src/main/res/font/noto_color_emoji_newer.ttf. Needs fontTools.
# Usage: cut-emoji-font.py NotoColorEmoji.ttf emoji-test.txt 12.0 out.ttf
# (the font: github.com/googlefonts/noto-emoji 2D/fonts; the list: unicode.org emoji-test.txt, version 17.0)

import re, sys, collections, os
from fontTools.ttLib import TTFont
from fontTools import subset
FONT, LIST, MIN_VER, OUT = sys.argv[1], sys.argv[2], float(sys.argv[3]), sys.argv[4]
f = TTFont(FONT)
cmap = f.getBestCmap()
gsub = f['GSUB'].table
lig = collections.defaultdict(list)
for l in gsub.LookupList.Lookup:
    for st in l.SubTable:
        for first, ls in getattr(st, 'ligatures', {}).items():
            for x in ls: lig[first].append((tuple(x.Component), x.LigGlyph))
def resolve(cps):
    names = [cmap.get(c) for c in cps]
    if None in names: return None
    if len(cps) == 1: return names[0], names
    for comps, out in lig.get(names[0], []):
        if comps == tuple(names[1:]): return out, names
def find(cps):
    r = resolve(cps)
    if r is None and 0xFE0F in cps: r = resolve([c for c in cps if c != 0xFE0F])
    return r
keep, seqs = set(), []
for line in open(LIST, encoding='utf-8'):
    m = re.match(r'^([0-9A-F ]+?)\s*;\s*(\S+)\s*# \S+ E(\d+\.\d+) ', line)
    if not m or m.group(2) != 'fully-qualified' or float(m.group(3)) < MIN_VER: continue
    cps = [int(x, 16) for x in m.group(1).split()]
    out, comps = find(cps)
    keep.add(out); keep.update(comps); seqs.append(cps)
opts = subset.Options()
opts.layout_features = ['ccmp']; opts.layout_closure = False; opts.notdef_outline = True
opts.name_IDs = [0, 1, 2, 3, 4, 5, 6, 13, 14]; opts.glyph_names = False
sub = subset.Subsetter(opts); sub.populate(glyphs=sorted(keep)); sub.subset(f)
f.save(OUT)
# check: the cut-down font still joins every wanted sequence into one picture
g = TTFont(OUT); cmap, gsub = g.getBestCmap(), g['GSUB'].table
lig = collections.defaultdict(list)
for l in gsub.LookupList.Lookup:
    for st in l.SubTable:
        for first, ls in getattr(st, 'ligatures', {}).items():
            for x in ls: lig[first].append((tuple(x.Component), x.LigGlyph))
bad = sum(1 for c in seqs if find(c) is None)
print(f'from E{MIN_VER}: {len(seqs)} emoji, {len(keep)} glyphs, {os.path.getsize(OUT)/1e6:.2f} MB, unresolved after cut: {bad}')
