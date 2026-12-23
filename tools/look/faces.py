"""Block face textures for tools/look.sh, from the block icons in the npm package minecraft-textures.

    mkdir -p /tmp/mctex && cd /tmp/mctex && npm pack minecraft-textures@26.4.0 && tar xzf minecraft-textures-26.4.0.tgz
    python3 tools/look/faces.py /tmp/mctex/package/dist/textures/json/26.4.id.json /tmp/mctex/faces

Each icon is a little isometric block; this unwarps its left face (the block's side) and top face
to 16x16, and keeps the icon itself for flat things (lanterns, flowers, items).
"""
import base64, io, json, os, sys
from PIL import Image

src, out = sys.argv[1], sys.argv[2]
os.makedirs(out, exist_ok=True)
items = json.load(open(src))['items']

def scale(img, f):
    px = img.load()
    for a in range(16):
        for b in range(16):
            r, g, bb, al = px[a, b]
            px[a, b] = (min(255, int(r * f)), min(255, int(g * f)), min(255, int(bb * f)), al)

for key, v in items.items():
    name = key.split(':')[1]
    im = Image.open(io.BytesIO(base64.b64decode(v['texture'].split(',')[1]))).convert('RGBA')
    im.save(os.path.join(out, name + '_sprite.png'))
    if im.size != (32, 32):
        continue
    side = Image.new('RGBA', (16, 16)); top = Image.new('RGBA', (16, 16))
    for u in range(16):
        for w in range(16):
            x = 2 + (u + 0.5) * 14 / 16; y = 7.5 + (u + 0.5) * 7.5 / 16 + (w + 0.5) * 15.5 / 16
            side.putpixel((u, w), im.getpixel((min(31, int(x)), min(31, int(y)))))
            x = 2 + (u + 0.5) * 14 / 16 + (w + 0.5) * 14 / 16; y = 7.5 - (u + 0.5) * 6.5 / 16 + (w + 0.5) * 7.5 / 16
            top.putpixel((u, w), im.getpixel((min(31, int(x)), min(31, int(y)))))
    scale(side, 1.33); scale(top, 0.92)
    side.save(os.path.join(out, name + '_side.png')); top.save(os.path.join(out, name + '_top.png'))
