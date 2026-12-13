"""Lay out the PNGs from Previews two to a row: python3 sheet.py <png-dir> <prefix> <out.png>"""
import glob, sys
from PIL import Image
d, prefix, out = sys.argv[1:4]
ims = [Image.open(f) for f in sorted(glob.glob(f"{d}/{prefix}*.png"))]
cw = max(i.width for i in ims); rows = (len(ims) + 1) // 2
hs = [max(ims[r*2+c].height for c in range(2) if r*2+c < len(ims)) for r in range(rows)]
sheet = Image.new('RGB', (cw*2 + 10, sum(hs) + 10*rows), (40, 40, 40))
y = 0
for r in range(rows):
    for c in range(2):
        if r*2+c < len(ims): sheet.paste(ims[r*2+c], (c*(cw+10), y))
    y += hs[r] + 10
sheet.resize((sheet.width*2//3, sheet.height*2//3)).save(out)
print(out, sheet.size)
