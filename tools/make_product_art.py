import os, subprocess, sys, math

W, H = 720, 450
CX, BASE = 360, 345
OUT_SVG = sys.argv[1]
OUT_JPG = sys.argv[2]
os.makedirs(OUT_SVG, exist_ok=True)
os.makedirs(OUT_JPG, exist_ok=True)

DEFS = """
<defs>
  <radialGradient id="bg" cx="50%" cy="38%" r="75%">
    <stop offset="0" stop-color="#4a2e22"/><stop offset="0.55" stop-color="#2f1e16"/><stop offset="1" stop-color="#1e120c"/>
  </radialGradient>
  <radialGradient id="shadow" cx="50%" cy="50%" r="50%">
    <stop offset="0" stop-color="#000" stop-opacity="0.55"/><stop offset="1" stop-color="#000" stop-opacity="0"/>
  </radialGradient>
  <linearGradient id="ceramic" x1="0" x2="1" y1="0" y2="0">
    <stop offset="0" stop-color="#d9cbbd"/><stop offset="0.35" stop-color="#fbf6ef"/><stop offset="1" stop-color="#c9b8a6"/>
  </linearGradient>
  <linearGradient id="glass" x1="0" x2="1" y1="0" y2="0">
    <stop offset="0" stop-color="#ffffff" stop-opacity="0.22"/><stop offset="0.3" stop-color="#ffffff" stop-opacity="0.06"/><stop offset="1" stop-color="#ffffff" stop-opacity="0.16"/>
  </linearGradient>
  <linearGradient id="bake" x1="0" x2="0" y1="0" y2="1">
    <stop offset="0" stop-color="#eab060"/><stop offset="1" stop-color="#a65f25"/>
  </linearGradient>
  <linearGradient id="burnt" x1="0" x2="0" y1="0" y2="1">
    <stop offset="0" stop-color="#2a140a"/><stop offset="1" stop-color="#6b3a1c"/>
  </linearGradient>
  <filter id="soft"><feGaussianBlur stdDeviation="1.2"/></filter>
</defs>
"""

def page(body, steam=False):
    s = ""
    if steam:
        s = "".join(
            f'<path d="M{x} 150 c -14 -22 14 -34 0 -58 c -12 -20 10 -30 2 -46" fill="none" stroke="#fdf9f4" stroke-opacity="0.22" stroke-width="7" stroke-linecap="round"/>'
            for x in (330, 362, 394))
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}">{DEFS}'
            f'<rect width="{W}" height="{H}" fill="url(#bg)"/>'
            f'<ellipse cx="{CX}" cy="{BASE + 18}" rx="230" ry="34" fill="url(#shadow)"/>{s}{body}</svg>')

def cup(w, h, liquid, extra="", saucer=True, top=None):
    top = top if top is not None else BASE - h
    by = BASE
    l, r = CX - w / 2, CX + w / 2
    ry = w * 0.17
    out = ""
    if saucer:
        out += (f'<ellipse cx="{CX}" cy="{by + 6}" rx="{w * 0.95}" ry="{w * 0.2}" fill="#e9ded2"/>'
                f'<ellipse cx="{CX}" cy="{by + 2}" rx="{w * 0.62}" ry="{w * 0.12}" fill="#cdbdad"/>')
    out += (f'<path d="M{r - 6} {top + h * 0.22} c {w * 0.34} -10 {w * 0.34} {h * 0.62} -4 {h * 0.5}" '
            f'fill="none" stroke="#e9ded2" stroke-width="{w * 0.075}" stroke-linecap="round"/>')
    out += (f'<path d="M{l} {top} C {l} {top + h * 0.78} {CX - w * 0.36} {by} {CX - w * 0.24} {by} '
            f'L {CX + w * 0.24} {by} C {CX + w * 0.36} {by} {r} {top + h * 0.78} {r} {top} Z" fill="url(#ceramic)"/>')
    out += f'<ellipse cx="{CX}" cy="{top}" rx="{w / 2}" ry="{ry}" fill="#f7efe6"/>'
    out += f'<ellipse cx="{CX}" cy="{top + 2}" rx="{w / 2 - 9}" ry="{ry - 6}" fill="{liquid}"/>'
    return out + extra

def glass(wt, wb, h, liquid_top, liquid, inside="", rim_extra=""):
    top = BASE - h
    lt, rt, lb, rb = CX - wt / 2, CX + wt / 2, CX - wb / 2, CX + wb / 2
    ly = top + liquid_top
    k = (ly - top) / h
    llx, lrx = lt + (lb - lt) * k, rt + (rb - rt) * k
    out = (f'<path d="M{llx + 4} {ly} L{lb + 5} {BASE - 4} Q {CX} {BASE + 10} {rb - 5} {BASE - 4} L{lrx - 4} {ly} Z" fill="{liquid}"/>'
           f'<ellipse cx="{CX}" cy="{ly}" rx="{(lrx - llx) / 2 - 4}" ry="9" fill="{liquid}" />'
           f'<ellipse cx="{CX}" cy="{ly}" rx="{(lrx - llx) / 2 - 4}" ry="9" fill="#ffffff" fill-opacity="0.12"/>')
    out += inside
    out += (f'<path d="M{lt} {top} L{lb} {BASE - 4} Q {CX} {BASE + 12} {rb} {BASE - 4} L{rt} {top}" fill="url(#glass)" stroke="#fdf9f4" stroke-opacity="0.45" stroke-width="3"/>'
            f'<ellipse cx="{CX}" cy="{top}" rx="{wt / 2}" ry="10" fill="none" stroke="#fdf9f4" stroke-opacity="0.55" stroke-width="3"/>'
            f'<path d="M{lt + 14} {top + 20} L{lb + 12} {BASE - 30}" stroke="#ffffff" stroke-opacity="0.35" stroke-width="6" stroke-linecap="round"/>')
    return out + rim_extra

def heart(cx, cy, s, color):
    return (f'<path d="M{cx} {cy + s * 0.9} C {cx - s * 1.6} {cy - s * 0.1} {cx - s * 0.9} {cy - s * 1.2} {cx} {cy - s * 0.45} '
            f'C {cx + s * 0.9} {cy - s * 1.2} {cx + s * 1.6} {cy - s * 0.1} {cx} {cy + s * 0.9} Z" fill="{color}"/>')

def dots(points, r, color, opacity=1):
    return "".join(f'<circle cx="{x}" cy="{y}" r="{r}" fill="{color}" fill-opacity="{opacity}"/>' for x, y in points)

art = {}
art["COF-001"] = page(cup(170, 150, "#2a140a",
    f'<ellipse cx="{CX}" cy="{197}" rx="70" ry="20" fill="none" stroke="#7a4524" stroke-width="5" stroke-opacity="0.8"/>'), steam=True)

latte_top = BASE - 165
art["COF-002"] = page(cup(200, 165, "#b97b48",
    heart(CX, latte_top + 2, 22, "#f6e7d4") + f'<path d="M{CX} {latte_top + 22} l 0 10" stroke="#f6e7d4" stroke-width="5" stroke-linecap="round"/>'
    + f'<ellipse cx="{CX}" cy="{latte_top + 2}" rx="54" ry="19" fill="none" stroke="#f6e7d4" stroke-width="5" stroke-opacity="0.55"/>'), steam=True)

cap_top = BASE - 160
cocoa = [(CX + 40 * math.cos(a) * r, cap_top + 2 + 13 * math.sin(a) * r) for r in (0.35, 0.7, 1.0) for a in [i * 0.7 for i in range(9)]]
art["COF-003"] = page(cup(196, 160, "#efdcc6",
    f'<ellipse cx="{CX}" cy="{cap_top + 2}" rx="60" ry="20" fill="#8a5330" fill-opacity="0.55" filter="url(#soft)"/>' + dots(cocoa, 2.6, "#5b2f16", 0.8)), steam=True)

esp_top = BASE - 108
art["COF-004"] = page(cup(140, 108, "#8a4a1f",
    f'<ellipse cx="{CX}" cy="{esp_top + 2}" rx="40" ry="11" fill="#c27a3a" fill-opacity="0.85"/>'
    + f'<ellipse cx="{CX - 8}" cy="{esp_top}" rx="14" ry="4" fill="#e3a865" fill-opacity="0.8"/>'))
mug_top = BASE - 165
art["NCF-001"] = page(
    f'<path d="M{CX + 85} {mug_top + 35} c 60 -6 60 92 -2 86" fill="none" stroke="#fdf9f4" stroke-opacity="0.5" stroke-width="13"/>'
    + glass(180, 160, 165, 32, "#8fa63a")
    + f'<path d="M{CX - 30} {mug_top + 26} q 22 -34 54 -10 q -26 22 -54 10 Z" fill="#6f8f2f"/>'
    + f'<path d="M{CX - 30} {mug_top + 26} q 26 -10 54 -10" stroke="#4d6b1e" stroke-width="2" fill="none"/>', steam=True)

pearls = [(CX - 50 + (i % 6) * 20 + (6 if (i // 6) % 2 else 0), BASE - 14 - (i // 6) * 15) for i in range(16)]
art["NCF-002"] = page(glass(150, 116, 230, 30, "#c99a6b",
    inside=f'<path d="M{CX - 66} {BASE - 200} q 30 40 10 90 q 40 -50 40 -88" fill="#7a4524" fill-opacity="0.7"/>'
           f'<path d="M{CX + 20} {BASE - 200} q 30 40 6 110 q 40 -60 34 -110" fill="#7a4524" fill-opacity="0.55"/>'
           + dots(pearls, 8.5, "#2a140a"),
    rim_extra=f'<rect x="{CX + 14}" y="{BASE - 300}" width="15" height="170" rx="7" fill="#f7d9c4" transform="rotate(12 {CX} {BASE - 230})"/>'))

ice = "".join(f'<rect x="{x}" y="{y}" width="40" height="36" rx="9" fill="#ffffff" fill-opacity="0.28" stroke="#ffffff" stroke-opacity="0.4" stroke-width="2" transform="rotate({a} {x + 20} {y + 18})"/>'
              for x, y, a in ((CX - 58, BASE - 192, -12), (CX + 4, BASE - 178, 15), (CX - 30, BASE - 140, 8)))
lemon_cx, lemon_cy = CX + 66, BASE - 232
segs = "".join(f'<line x1="{lemon_cx}" y1="{lemon_cy}" x2="{lemon_cx + 30 * math.cos(i * math.pi / 4)}" y2="{lemon_cy + 30 * math.sin(i * math.pi / 4)}" stroke="#fff6c2" stroke-width="3"/>' for i in range(8))
art["NCF-003"] = page(glass(150, 116, 230, 30, "#c8742a", inside=ice,
    rim_extra=f'<circle cx="{lemon_cx}" cy="{lemon_cy}" r="38" fill="#f2d33a"/><circle cx="{lemon_cx}" cy="{lemon_cy}" r="31" fill="#f8e57a"/>{segs}'
              f'<rect x="{CX - 40}" y="{BASE - 300}" width="15" height="170" rx="7" fill="#f7d9c4" transform="rotate(-10 {CX} {BASE - 230})"/>'))
lobes = ""
for i, (dx, rx, ry) in enumerate(((-150, 46, 40), (-95, 56, 58), (0, 74, 72), (95, 56, 58), (150, 46, 40))):
    cy = BASE - 70 + abs(dx) * 0.28
    lobes += (f'<ellipse cx="{CX + dx}" cy="{cy}" rx="{rx}" ry="{ry}" fill="url(#bake)" stroke="#8a4a1f" stroke-width="3"/>'
              f'<path d="M{CX + dx - rx * 0.5} {cy - ry * 0.6} q {rx * 0.5} -{ry * 0.25} {rx} 0" stroke="#fbd796" stroke-width="5" stroke-linecap="round" fill="none" stroke-opacity="0.7"/>')
art["PAS-001"] = page(f'<ellipse cx="{CX}" cy="{BASE - 6}" rx="250" ry="34" fill="#e9ded2"/>' + lobes)

pleats = "".join(f'<line x1="{CX - 92 + i * 23}" y1="{BASE - 120}" x2="{CX - 66 + i * 16.5}" y2="{BASE - 4}" stroke="#a8968a" stroke-width="3"/>' for i in range(9))
berries = dots([(CX - 60, BASE - 175), (CX - 5, BASE - 205), (CX + 55, BASE - 170), (CX + 20, BASE - 150), (CX - 35, BASE - 140), (CX + 75, BASE - 135)], 13, "#3a3566")
crumbs = dots([(CX - 80 + (i * 37) % 160, BASE - 190 + (i * 23) % 60) for i in range(14)], 5, "#f3cf8e", 0.9)
art["PAS-002"] = page(
    f'<path d="M{CX - 92} {BASE - 120} L{CX - 66} {BASE - 4} L{CX + 66} {BASE - 4} L{CX + 92} {BASE - 120} Z" fill="#d8c7b5"/>' + pleats
    + f'<path d="M{CX - 118} {BASE - 112} C {CX - 130} {BASE - 250} {CX + 130} {BASE - 250} {CX + 118} {BASE - 112} Q {CX} {BASE - 92} {CX - 118} {BASE - 112} Z" fill="url(#bake)"/>'
    + berries + crumbs)

chips = "".join(f'<ellipse cx="{x}" cy="{y}" rx="11" ry="8" fill="#2a140a" transform="rotate({(x * 7) % 50 - 25} {x} {y})"/><ellipse cx="{x - 3}" cy="{y - 3}" rx="4" ry="2.5" fill="#6b3a1c"/>' for x, y in
                ((CX - 90, BASE - 120), (CX - 30, BASE - 160), (CX + 40, BASE - 130), (CX + 90, BASE - 100), (CX - 50, BASE - 80), (CX + 10, BASE - 60), (CX + 60, BASE - 175), (CX - 110, BASE - 70)))
art["PAS-003"] = page(
    f'<ellipse cx="{CX}" cy="{BASE - 110}" rx="170" ry="104" fill="#a8652a"/>'
    f'<ellipse cx="{CX}" cy="{BASE - 118}" rx="164" ry="96" fill="#d59446"/>'
    f'<path d="M{CX - 70} {BASE - 150} q 30 10 50 -6 M{CX + 30} {BASE - 90} q 30 8 50 -10 M{CX - 100} {BASE - 100} q 20 6 34 -4" stroke="#a8652a" stroke-width="4" fill="none" stroke-linecap="round"/>'
    + chips)
art["DESSERTS"] = page(
    f'<ellipse cx="{CX}" cy="{BASE - 4}" rx="250" ry="40" fill="#e9ded2"/>'
    f'<path d="M{CX - 170} {BASE - 40} L{CX + 120} {BASE - 30} L{CX + 120} {BASE - 140} L{CX - 170} {BASE - 150} Z" fill="#f2dcab"/>'
    f'<path d="M{CX + 120} {BASE - 30} L{CX + 190} {BASE - 70} L{CX + 190} {BASE - 180} L{CX + 120} {BASE - 140} Z" fill="#dcbf86"/>'
    f'<path d="M{CX - 170} {BASE - 150} L{CX + 120} {BASE - 140} L{CX + 190} {BASE - 180} L{CX - 100} {BASE - 200} Z" fill="url(#burnt)"/>'
    f'<path d="M{CX - 170} {BASE - 150} q 10 -8 0 -16 M{CX + 190} {BASE - 180} q 10 -6 0 -14" stroke="#2a140a" stroke-width="10" stroke-linecap="round" fill="none"/>'
    f'<path d="M{CX - 170} {BASE - 40} L{CX + 120} {BASE - 30} L{CX + 120} {BASE - 44} L{CX - 170} {BASE - 54} Z" fill="#c99a5b"/>'
    + dots([(CX - 60, BASE - 175), (CX + 40, BASE - 168), (CX + 120, BASE - 178)], 6, "#120804", 0.6))

grill = "".join(f'<line x1="{x}" y1="{y1}" x2="{x + 60}" y2="{y1 - 40}" stroke="#6b3a1c" stroke-width="7" stroke-linecap="round"/>' for x, y1 in
                ((CX - 190, BASE - 70), (CX - 160, BASE - 50), (CX - 130, BASE - 30), (CX + 40, BASE - 70), (CX + 70, BASE - 50), (CX + 100, BASE - 30)))
art["MEALS"] = page(
    f'<ellipse cx="{CX}" cy="{BASE - 6}" rx="260" ry="44" fill="#e9ded2"/>'
    f'<path d="M{CX - 210} {BASE - 30} L{CX - 20} {BASE - 30} L{CX - 115} {BASE - 190} Z" fill="#f2b632"/>'
    f'<path d="M{CX - 214} {BASE - 40} L{CX - 16} {BASE - 40} L{CX - 115} {BASE - 200} Z" fill="#7aa64a"/>'
    f'<path d="M{CX - 206} {BASE - 52} L{CX - 24} {BASE - 52} L{CX - 115} {BASE - 206} Z" fill="url(#bake)" stroke="#8a4a1f" stroke-width="3"/>'
    f'<path d="M{CX + 20} {BASE - 30} L{CX + 210} {BASE - 30} L{CX + 115} {BASE - 190} Z" fill="#f2b632"/>'
    f'<path d="M{CX + 16} {BASE - 40} L{CX + 214} {BASE - 40} L{CX + 115} {BASE - 200} Z" fill="#7aa64a"/>'
    f'<path d="M{CX + 24} {BASE - 52} L{CX + 206} {BASE - 52} L{CX + 115} {BASE - 206} Z" fill="url(#bake)" stroke="#8a4a1f" stroke-width="3"/>'
    + grill)

for name, svg in art.items():
    svg_path = os.path.join(OUT_SVG, name + ".svg")
    with open(svg_path, "w") as f:
        f.write(svg)
    png = os.path.join(OUT_SVG, name + ".png")
    subprocess.run(["rsvg-convert", "-w", str(W), "-h", str(H), "-o", png, svg_path], check=True)
    subprocess.run(["magick", png, "-quality", "86", os.path.join(OUT_JPG, name + ".jpg")], check=True)
print("rendered", len(art))
