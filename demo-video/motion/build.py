"""CaPera POS demo v3 ("The overwhelmed café"): writes index.html, compositions/*.html and assets/music.mp3.

Everything is timed in beats of the music (124 BPM). Screen regions are in the captures' logical pixels
(the HD PNGs are 2x: a 3840 x 2160 file is a 1920 x 1080 screen).
Run:  python3 build.py
"""
import json, re, struct, subprocess
from PIL import Image
from pathlib import Path

HERE = Path(__file__).parent
SCREENS = HERE.parent / "assets" / "screens-hd"   # 2x PNG captures; build writes sized JPEGs to assets/screens
USED = {}                                          # png -> largest scale it is shown at

def use(png, scale):
    USED[png] = max(USED.get(png, 0), scale)
B = 60 / 124
TOTAL_BEATS = 239
MUSIC_IN = 11.63          # track offset at film 0: the drop (track 30.98 s) lands on beat 40

def b(n):
    return round(n * B, 3)

def f(x):
    return f"{x:.2f}".rstrip("0").rstrip(".")

def logical(png):
    d = (SCREENS / png).read_bytes()[:24]
    w, h = struct.unpack(">II", d[16:24])
    return w // 2, h // 2

INK, MUTED, CREAM, ACCENT, HL = "#2a1a12", "#6e5a4e", "#fdf9f4", "#9a5f3a", "#f2a65a"
FONTS = """
    @font-face { font-family: "Jakarta"; src: url("assets/fonts/PlusJakartaSans-ExtraBold.ttf"); font-weight: 800; }
    @font-face { font-family: "Jakarta"; src: url("assets/fonts/PlusJakartaSans-Bold.ttf"); font-weight: 700; }
    @font-face { font-family: "Jakarta"; src: url("assets/fonts/PlusJakartaSans-SemiBold.ttf"); font-weight: 600; }"""
CURSOR_SVG = ('<svg viewBox="0 0 24 24" width="54" height="54"><path d="M3 2 L3 19 L7.5 14.8 L10.6 21.6 L13.6 20.3 '
              'L10.6 13.6 L16.8 13.6 Z" fill="#ffffff" stroke="#1e120c" stroke-width="1.6" stroke-linejoin="round"/></svg>')

SFX_PEAK = {"click-soft": 0.072, "click": 0.072, "coins": 0.571, "crowd": 0, "cup": 0.079, "drawer-receipt": 1.906,
            "espresso": 0.355, "impact-bass-1": 0.073, "impact-bass-2": 0.126, "key-press": 0.075, "paper": 1.089,
            "pop": 0.119, "register": 0.35, "riser": 3.526, "scratch": 0.747, "shutter": 0.109, "tick": 0,
            "whoosh-cinematic": 2.502, "whoosh-short": 0.161, "whoosh": 0.161}
SFX_LEN = {"click-soft": 0.37, "click": 0.37, "coins": 1.86, "crowd": 11.44, "cup": 0.39, "drawer-receipt": 2.32,
           "espresso": 1.21, "impact-bass-1": 2.12, "impact-bass-2": 2.59, "key-press": 0.4, "paper": 3.14, "pop": 0.72,
           "register": 1.55, "riser": 10.03, "scratch": 1.88, "shutter": 0.3, "tick": 5.92, "whoosh-cinematic": 5.54,
           "whoosh-short": 0.57, "whoosh": 0.57}
SFX_MEDIA_START = {"register": 12.9}      # the "ching" at the end of a 14.8 s take
FRAME = 1 / 30
SFX = []                                   # (film seconds of the picture, name, volume, explicit length or None)

def sfx(t, name, vol, length=None, at_start=False):
    SFX.append((t, name, vol, length, at_start))

WHOOSHES = ["whoosh", "whoosh-short", "whoosh-cinematic"]
_wi = [0]
def whoosh(t, vol=0.32):
    name = WHOOSHES[_wi[0] % 2]   # rotate the two short takes; the cinematic one is kept for the zooms
    _wi[0] += 1
    sfx(t, name, vol)


class TL:
    """Collects GSAP calls as strings."""
    def __init__(self):
        self.lines = []
    def add(self, s):
        self.lines.append("    " + s)
    def set(self, sel, props, t):
        self.add(f'tl.set("{sel}", {json.dumps(props)}, {f(t)});')
    def to(self, sel, props, dur, ease, t):
        p = dict(props); p["duration"] = round(dur, 3); p["ease"] = ease
        self.add(f'tl.to("{sel}", {json.dumps(p)}, {f(t)});')
    def ft(self, sel, a, bb, dur, ease, t, extra=None):
        p = dict(bb); p["duration"] = round(dur, 3); p["ease"] = ease
        if extra: p.update(extra)
        self.add(f'tl.fromTo("{sel}", {json.dumps(a)}, {json.dumps(p)}, {f(t)});')
    def js(self):
        return "\n".join(self.lines)


def words_html(text, cls="w"):
    out = []
    for w in text.split(" "):
        acc = w.startswith("*")
        w = w.strip("*")
        out.append(f'<span class="{cls}{" accent" if acc else ""}">{w}</span>')
    return " ".join(out)

def words_in(tl, sel, t, stagger=0.06):
    tl.ft(sel, {"opacity": 0, "filter": "blur(8px)"}, {"opacity": 1, "filter": "blur(0px)"}, 0.18, "power2.out", t,
          {"stagger": stagger})


# ====================================================================== the illustrated café (SVG)

CUST = [("#3d261c", "#8fa98f"), ("#1e120c", "#7aa7f0"), ("#6b4430", "#d46a55"), ("#2a1810", "#e0a35c"),
        ("#4a2e22", "#a8968a"), ("#1e120c", "#cfe3b8"), ("#85705f", "#4f6658"), ("#3d261c", "#e1d0bf"),
        ("#2a1810", "#b9472f"), ("#6b4430", "#9ec5ff")]

def cafe_svg(p, screen_png, calm=False):
    """p is the id prefix. calm=True draws the payoff state (register on the counter, full shelf, no slips)."""
    slips = []
    for i in range(14):
        x = 102 + i * 34
        rot = [-5, 4, -3, 6, -6, 3, -4, 5, -2, 6, -5, 2, -3, 4][i]
        lines = "".join(f'<rect x="{x+10}" y="{140+k*16}" width="{[40,30,36,24][k]}" height="5" rx="2" fill="#c9b8a8"/>' for k in range(4))
        slips.append(f'<g id="{p}-slip{i}" transform="rotate({rot} {x+32} 112)"{"" if i < 3 else ' opacity="0"'}><rect x="{x}" y="112" width="64" height="96" rx="4" fill="#fffdf8" stroke="#e1d0bf" stroke-width="2"/>{lines}</g>')
    coins = "".join(f'<g id="{p}-coin{i}"><circle cx="{1300+i*24}" cy="{612 - (i%3)*6}" r="15" fill="#e0a35c" stroke="#a8661a" stroke-width="3"/></g>' for i in range(9))
    bills = "".join(f'<rect id="{p}-bill{i}" x="{1290+i*60}" y="600" width="70" height="34" rx="4" fill="#8fa98f" stroke="#4e7d55" stroke-width="3"/>' for i in range(3))
    cust = []
    for i, (hair, body) in enumerate(CUST):
        x = 1240 + i * 150
        cust.append(f'<g id="{p}-cust{i}" transform="translate({x} 0)">'
                    f'<path d="M-92,1080 L-92,880 Q-92,800 -26,790 L26,790 Q92,800 92,880 L92,1080 Z" fill="{body}"/>'
                    f'<rect x="-18" y="760" width="36" height="34" fill="#c98b62"/>'
                    f'<circle cx="0" cy="728" r="56" fill="{hair}"/></g>')
    bubbles = []
    for i, (txt, x) in enumerate([("₱?", 1200), ("Oat?!", 1420), ("…", 1640), ("Hello??", 1830)]):
        bubbles.append(f'<g id="{p}-bub{i}" opacity="0"><rect x="{x-80}" y="540" width="160" height="78" rx="26" fill="#fdf9f4" stroke="#2a1810" stroke-width="5"/>'
                       f'<path d="M{x-14},616 L{x+2},646 L{x+18},616 Z" fill="#fdf9f4" stroke="#2a1810" stroke-width="5" stroke-linejoin="round"/>'
                       f'<rect x="{x-12}" y="610" width="34" height="9" fill="#fdf9f4"/>'
                       f'<text x="{x}" y="592" text-anchor="middle" font-family="Jakarta" font-weight="800" font-size="38" fill="#2a1810">{txt}</text></g>')
    hearts = "".join(f'<g id="{p}-heart{i}" opacity="0"><rect x="{x-48}" y="560" width="96" height="70" rx="26" fill="#fdf9f4" stroke="#2a1810" stroke-width="5"/>'
                     f'<path d="M{x},{612} C{x-30},{594} {x-24},{572} {x-10},{574} C{x-4},{575} {x},{580} {x},{584} C{x},{580} {x+4},{575} {x+10},{574} C{x+24},{572} {x+30},{594} {x},{612} Z" fill="#d46a55"/></g>'
                     for i, x in enumerate([1240, 1540, 1840]))
    milk = "".join(f'<g id="{p}-milk{i}"><path d="M{1625+i*66},218 L{1650+i*66},196 L{1675+i*66},218 Z" fill="#e1d0bf"/>'
                   f'<rect x="{1625+i*66}" y="218" width="50" height="82" rx="3" fill="#fdf9f4"/>'
                   f'<rect x="{1625+i*66}" y="236" width="50" height="22" fill="#7aa7f0"/></g>' for i in range(3))
    tally = "".join(f'<path id="{p}-tally{i}" d="M{1052+i*18},{575} L{1058+i*18},{612}" stroke="#2a1810" stroke-width="5" stroke-linecap="butt" pathLength="1" stroke-dasharray="1" stroke-dashoffset="1"/>' for i in range(5))
    scrib = "".join(f'<path id="{p}-scrib{i}" d="M1040,{530+i*24} q20,-12 40,0 t40,0 t40,0" fill="none" stroke="#b9472f" stroke-width="5" stroke-linecap="butt" pathLength="1" stroke-dasharray="1" stroke-dashoffset="1"/>' for i in range(3))
    fly = "".join(f'<g id="{p}-fly{i}" opacity="0"><rect x="-32" y="-48" width="64" height="96" rx="4" fill="#fffdf8" stroke="#e1d0bf" stroke-width="2"/>'
                  f'<rect x="-22" y="-26" width="40" height="5" fill="#c9b8a8"/><rect x="-22" y="-10" width="30" height="5" fill="#c9b8a8"/></g>' for i in range(16))
    reg_y = 0 if calm else -760
    return f'''<svg id="{p}-svg" width="1920" height="1080" viewBox="0 0 1920 1080" xmlns="http://www.w3.org/2000/svg">
  <rect width="1920" height="1080" fill="#efe4d8"/>
  <rect y="520" width="1920" height="130" fill="#e1d0bf"/>
  <rect y="516" width="1920" height="8" fill="#d2bfab"/>
  <g><line x1="380" y1="0" x2="380" y2="40" stroke="#2a1810" stroke-width="4"/><path d="M340,40 L420,40 L404,84 L356,84 Z" fill="#2a1810"/>
     <line x1="1180" y1="0" x2="1180" y2="30" stroke="#2a1810" stroke-width="4"/><path d="M1140,30 L1220,30 L1204,74 L1156,74 Z" fill="#2a1810"/></g>
  <g id="{p}-board"><rect x="952" y="84" width="420" height="232" rx="14" fill="#6b4430"/><rect x="966" y="98" width="392" height="204" rx="8" fill="#2a1810"/>
     <text x="1162" y="148" text-anchor="middle" font-family="Jakarta" font-weight="800" font-size="40" fill="#fdf9f4" letter-spacing="6">MENU</text>
     <text x="996" y="198" font-family="Jakarta" font-weight="600" font-size="28" fill="#e6d7cc">Spanish Latte</text><text x="1328" y="198" text-anchor="end" font-family="Jakarta" font-weight="700" font-size="28" fill="#f7d9c4">165</text>
     <text x="996" y="238" font-family="Jakarta" font-weight="600" font-size="28" fill="#e6d7cc">Americano</text><text x="1328" y="238" text-anchor="end" font-family="Jakarta" font-weight="700" font-size="28" fill="#f7d9c4">120</text>
     <text x="996" y="278" font-family="Jakarta" font-weight="600" font-size="28" fill="#e6d7cc">Matcha Latte</text><text x="1328" y="278" text-anchor="end" font-family="Jakarta" font-weight="700" font-size="28" fill="#f7d9c4">160</text></g>
  <g id="{p}-clock"><circle cx="1520" cy="160" r="72" fill="#fdf9f4" stroke="#4a2e22" stroke-width="12"/>
     {"".join(f'<rect x="1517" y="{96}" width="6" height="14" fill="#4a2e22" transform="rotate({k*30} 1520 160)"/>' for k in range(12))}
     <rect id="{p}-hour" x="1515" y="114" width="10" height="50" rx="5" fill="#2a1810" transform="rotate({240 if calm else 237} 1520 160)"/>
     <rect id="{p}-min" x="1517" y="96" width="6" height="68" rx="3" fill="#b9472f" transform="rotate({0 if calm else -6} 1520 160)"/>
     <circle cx="1520" cy="160" r="8" fill="#2a1810"/></g>
  <g id="{p}-shelf"><rect x="1600" y="300" width="270" height="14" rx="4" fill="#6b4430"/>{milk}
     <g><rect x="1826" y="262" width="34" height="38" rx="5" fill="#fdf9f4"/><rect x="1826" y="226" width="34" height="38" rx="5" fill="#f7d9c4"/></g></g>
  <g id="{p}-rail"><line x1="80" y1="112" x2="600" y2="112" stroke="#4a2e22" stroke-width="6" stroke-linecap="round"/>{"" if calm else "".join(slips)}</g>
  <g id="{p}-barista">
     <rect x="712" y="468" width="216" height="220" rx="64" fill="#2a1810"/>
     <rect x="756" y="500" width="128" height="180" rx="18" fill="#f7d9c4"/>
     <rect x="748" y="470" width="12" height="40" fill="#f7d9c4" transform="rotate(-18 754 490)"/><rect x="880" y="470" width="12" height="40" fill="#f7d9c4" transform="rotate(18 886 490)"/>
     <rect x="802" y="420" width="36" height="56" fill="#d9976b"/>
     <g id="{p}-head">
       <circle cx="820" cy="372" r="70" fill="#e8a87c"/>
       <path d="M750,372 Q750,296 820,296 Q890,296 890,372 Q872,330 820,330 Q768,330 750,372 Z" fill="#3d261c"/>
       <circle cx="820" cy="282" r="30" fill="#3d261c"/>
       <circle cx="796" cy="382" r="7" fill="#1e120c"/><circle cx="844" cy="382" r="7" fill="#1e120c"/>
       <rect id="{p}-browl" x="780" y="356" width="30" height="7" rx="3.5" fill="#3d261c"/>
       <rect id="{p}-browr" x="830" y="356" width="30" height="7" rx="3.5" fill="#3d261c"/>
       <circle cx="782" cy="404" r="10" fill="#e08a6a" opacity="0.5"/><circle cx="858" cy="404" r="10" fill="#e08a6a" opacity="0.5"/>
       <path id="{p}-smile" d="M802,408 Q820,426 838,408" fill="none" stroke="#1e120c" stroke-width="6" stroke-linecap="round"/>
       <path id="{p}-wave" d="M798,416 q5.5,-7 11,0 t11,0 t11,0 t11,0" fill="none" stroke="#1e120c" stroke-width="6" stroke-linecap="round" opacity="0"/>
       <path id="{p}-sweat0" d="M884,330 q10,18 0,26 q-10,-8 0,-26 Z" fill="#9ec5ff" opacity="0"/>
       <path id="{p}-sweat1" d="M752,342 q9,16 0,23 q-9,-7 0,-23 Z" fill="#9ec5ff" opacity="0"/>
     </g>
     <g id="{p}-arm"><rect x="890" y="486" width="34" height="96" rx="17" fill="#2a1810" transform="rotate(-30 907 500)"/>
       <g id="{p}-cup"><rect x="928" y="420" width="44" height="52" rx="8" fill="#fdf9f4"/><rect x="928" y="436" width="44" height="14" fill="#9a5f3a"/>
       <path d="M972,432 q16,0 16,14 q0,14 -16,14" fill="none" stroke="#fdf9f4" stroke-width="7"/></g></g>
  </g>
  <g id="{p}-machine"><rect x="120" y="408" width="330" height="30" rx="8" fill="#85705f"/><rect x="134" y="436" width="300" height="206" rx="18" fill="#a8968a"/>
     <rect x="170" y="470" width="96" height="40" rx="8" fill="#4a2e22"/><rect x="300" y="470" width="96" height="40" rx="8" fill="#4a2e22"/>
     <rect x="200" y="510" width="36" height="22" fill="#2a1810"/><rect x="330" y="510" width="36" height="22" fill="#2a1810"/>
     <rect x="196" y="582" width="44" height="50" rx="6" fill="#fdf9f4"/><rect x="326" y="582" width="44" height="50" rx="6" fill="#fdf9f4"/>
     <circle id="{p}-steam0" cx="218" cy="390" r="22" fill="#fdf9f4" opacity="0"/><circle id="{p}-steam1" cx="348" cy="380" r="18" fill="#fdf9f4" opacity="0"/></g>
  <g id="{p}-book"{' opacity="0"' if calm else ""}><rect x="1010" y="498" width="170" height="146" rx="10" fill="#6e5a4e"/><rect x="1020" y="508" width="150" height="132" rx="6" fill="#fffdf8"/>
     <rect x="1066" y="490" width="58" height="22" rx="6" fill="#4a2e22"/>{tally}{scrib}
     <text id="{p}-q" x="1150" y="560" font-family="Jakarta" font-weight="800" font-size="48" fill="#b9472f" opacity="0">?</text></g>
  <g id="{p}-cash"><rect x="1270" y="566" width="250" height="78" rx="10" fill="#4a2e22"/>{bills}{coins}<rect id="{p}-drawer" x="1280" y="616" width="230" height="34" rx="6" fill="#2a1810"/></g>
  <g id="{p}-reg" transform="translate(0 {reg_y})">
     <rect x="1046" y="520" width="28" height="122" fill="#2a1810"/><rect x="996" y="630" width="128" height="16" rx="6" fill="#1e120c"/>
     <rect x="884" y="326" width="352" height="214" rx="16" fill="#1e120c"/>
     <image id="{p}-screen" href="assets/screens/{screen_png}" x="900" y="342" width="320" height="180" preserveAspectRatio="xMidYMid slice"/>
  </g>
  <rect y="640" width="1920" height="44" fill="#9a5f3a"/>
  <rect y="684" width="1920" height="396" fill="#6b4430"/>
  <rect y="684" width="1920" height="14" fill="#5c3a29"/>
  {"".join(f'<rect x="{x}" y="740" width="8" height="340" fill="#5c3a29"/>' for x in range(240, 1920, 480))}
  <g id="{p}-crowd" transform="translate({0 if calm else 1200} 0)">{"".join(cust)}</g>
  <g id="{p}-bubbles">{"".join(bubbles)}</g>
  <g id="{p}-hearts">{hearts}</g>
  <g id="{p}-flyers">{fly}</g>
</svg>'''


def cam_to(rx, ry, rw, rh):
    s = min(1920 / rw, 1080 / rh)
    return {"x": round(-rx * s + (1920 - rw * s) / 2, 1), "y": round(-ry * s + (1080 - rh * s) / 2, 1), "scale": round(s, 4)}

LAB_CSS = """
    .lab { position: absolute; padding: 18px 34px 24px; color: #fdf9f4; font-size: 92px; font-weight: 800;
      letter-spacing: -0.04em; line-height: 1.02; white-space: nowrap; }
    .lab .bg { position: absolute; inset: 0; background: #1e120c; border-radius: 18px; transform-origin: 0 50%; }
    .lab .w { position: relative; display: inline-block; }
    .lab .accent { color: #f2a65a; }"""

def label(tl, lid, t_in, t_out):
    tl.ft(f"#{lid} .bg", {"scaleX": 0}, {"scaleX": 1}, 0.3, "expo.out", t_in)
    words_in(tl, f"#{lid} .w", t_in + 0.1, 0.07)
    if t_out is not None:
        tl.to(f"#{lid}", {"opacity": 0, "filter": "blur(10px)"}, 0.18, "power3.in", t_out)


def build_cafe():
    p = "ca"
    use("02-setup-business.png", 1.0)
    tl = TL()
    labels = [  # id, text, left, top, beat in, beat out
        ("ca-l0", "7:59 *AM.*", 96, 820, 0.2, 3.8),
        ("ca-l1", "8:00. The *rush.*", 96, 820, 4.4, 7.8),
        ("ca-l2", "Who ordered *this?*", 260, 760, 8.3, 11.8),
        ("ca-l3", "Change for *₱1,000?*", 96, 140, 12.4, 15.8),
        ("ca-l4", "Today's *total?*", 96, 140, 16.3, 19.8),
        ("ca-l5", "Out of milk. *Again.*", 96, 140, 20.2, 23.85),
        ("ca-l6", "Every. Single. *Day.*", 96, 120, 24.4, 33.8),
        ("ca-l7", "There has to be a *better way.*", 960, 440, 34.5, 38.7),
    ]
    lab_html = "\n".join(f'<div id="{i}" class="lab" style="left:{l}px; top:{tp}px;{" transform: translateX(-50%);" if l == 960 else ""}"><div class="bg"></div>{words_html(t)}</div>' for i, t, l, tp, _, _ in labels)
    t0 = 0
    # ---- calm (0-4)
    tl.to("#ca-cam", {"scale": 1.06, "x": -58, "y": -20}, b(4), "sine.inOut", 0)
    tl.ft("#ca-steam0", {"opacity": 0, "y": 20, "scale": 0.5}, {"opacity": 0.85, "y": -60, "scale": 1.4}, 1.4, "sine.out", 0.2)
    tl.to("#ca-steam0", {"opacity": 0}, 0.6, "sine.in", 1.6)
    tl.ft("#ca-steam1", {"opacity": 0, "y": 20, "scale": 0.5}, {"opacity": 0.8, "y": -70, "scale": 1.5}, 1.4, "sine.out", 0.8)
    tl.to("#ca-steam1", {"opacity": 0}, 0.6, "sine.in", 2.2)
    sfx(0.25, "espresso", 0.5)
    tl.to("#ca-arm", {"rotation": -22, "svgOrigin": "907 500"}, 0.5, "power2.inOut", 0.6)
    tl.to("#ca-arm", {"rotation": 0, "svgOrigin": "907 500"}, 0.5, "power2.inOut", 1.6)
    label(tl, "ca-l0", b(0.2), b(3.8))
    # ---- 8:00, the rush (4-8)
    tl.to("#ca-min", {"rotation": 0, "svgOrigin": "1520 160"}, 0.12, "back.out(3)", b(4))
    tl.to("#ca-hour", {"rotation": 240, "svgOrigin": "1520 160"}, 0.12, "back.out(3)", b(4))
    sfx(b(4), "tick", 0.5, 1.2, at_start=True)
    tl.to("#ca-cam", {"scale": 1, "x": 0, "y": 0}, 0.5, "power3.inOut", b(4))
    tl.to("#ca-crowd", {"x": 0}, b(3), "power3.out", b(4.3))
    sfx(b(4.3), "crowd", 0.45, 11.4, at_start=True)
    sfx(b(4.3) + 11.0, "crowd", 0.45, b(34) - b(4.3) - 11.0, at_start=True)
    tl.to("#ca-smile", {"opacity": 0}, 0.1, "none", b(5))
    tl.to("#ca-wave", {"opacity": 1}, 0.1, "none", b(5))
    label(tl, "ca-l1", b(4.4), b(7.8))
    # ---- slips pile up (8-12)
    tl.to("#ca-cam", cam_to(40, 40, 760, 428), 0.55, "power3.inOut", b(8))
    whoosh(b(8))
    for k, i in enumerate(range(3, 14)):
        tl.ft(f"#ca-slip{i}", {"opacity": 1, "y": -260}, {"opacity": 1, "y": 0}, 0.32, "back.out(1.6)", b(8.6) + k * 0.15)
    sfx(b(8.7), "paper", 0.55, 2.0)
    label(tl, "ca-l2", b(8.3), b(11.8))
    # ---- coins (12-16)
    tl.to("#ca-cam", cam_to(1150, 400, 640, 360), 0.55, "power3.inOut", b(12))
    whoosh(b(12))
    tl.to("#ca-drawer", {"y": 46}, 0.25, "back.out(2)", b(12.8))
    for i in range(9):
        t = b(13) + i * 0.06
        tl.to(f"#ca-coin{i}", {"y": -90 - (i % 3) * 30, "x": (i - 4) * 18}, 0.28, "power2.out", t)
        tl.to(f"#ca-coin{i}", {"y": 520, "x": (i - 4) * 40, "rotation": 200}, 0.6, "power2.in", t + 0.28)
    for i in range(3):
        tl.to(f"#ca-bill{i}", {"y": -80 - i * 20, "rotation": [-20, 14, 30][i], "x": (i - 1) * 60}, 0.6, "power2.out", b(13) + i * 0.1)
    sfx(b(13), "coins", 0.6)
    label(tl, "ca-l3", b(12.4), b(15.8))
    # ---- the clipboard (16-20)
    tl.to("#ca-cam", cam_to(900, 440, 420, 236), 0.55, "power3.inOut", b(16))
    whoosh(b(16))
    for i in range(5):
        tl.to(f"#ca-tally{i}", {"strokeDashoffset": 0}, 0.12, "power1.out", b(16.8) + i * 0.14)
    for i in range(3):
        tl.to(f"#ca-scrib{i}", {"strokeDashoffset": 0}, 0.25, "power1.inOut", b(18) + i * 0.18)
    tl.ft("#ca-q", {"opacity": 0, "scale": 0.3, "transformOrigin": "50% 50%"}, {"opacity": 1, "scale": 1}, 0.3, "back.out(3)", b(19))
    sfx(b(18), "paper", 0.45, 1.6)
    label(tl, "ca-l4", b(16.3), b(19.8))
    # ---- out of milk (20-24)
    tl.to("#ca-cam", cam_to(1460, 150, 460, 259), 0.55, "power3.inOut", b(20))
    whoosh(b(20))
    for i in range(3):
        tl.to(f"#ca-milk{i}", {"opacity": 0, "scale": 0.2, "transformOrigin": "50% 100%"}, 0.18, "power3.in", b(21) + i * b(0.5))
        sfx(b(21) + i * b(0.5) + 0.12, "pop", 0.4)
    sfx(b(22.6), "cup", 0.7)
    label(tl, "ca-l5", b(20.2), b(23.85))
    # ---- everything at once (24-34)
    tl.to("#ca-cam", {"x": 0, "y": 0, "scale": 1}, 0.6, "power3.inOut", b(24))
    whoosh(b(24))
    tl.to("#ca-crowd", {"x": -260}, b(6), "power1.inOut", b(24.5))
    for i in range(4):
        tl.ft(f"#ca-bub{i}", {"opacity": 0, "scale": 0.4, "transformOrigin": "50% 100%"}, {"opacity": 1, "scale": 1}, 0.3, "back.out(2.6)", b(25 + i))
        sfx(b(25 + i) + 0.05, "pop", 0.35)
    tl.to("#ca-browl", {"rotation": 16, "svgOrigin": "795 360"}, 0.2, "power2.out", b(24.5))
    tl.to("#ca-browr", {"rotation": -16, "svgOrigin": "845 360"}, 0.2, "power2.out", b(24.5))
    tl.ft("#ca-sweat0", {"opacity": 0, "y": -10}, {"opacity": 1, "y": 30}, 0.9, "power1.in", b(25))
    tl.ft("#ca-sweat1", {"opacity": 0, "y": -10}, {"opacity": 1, "y": 34}, 0.9, "power1.in", b(27))
    tl.to("#ca-min", {"rotation": 1080, "svgOrigin": "1520 160"}, b(9), "power1.in", b(25))
    tl.to("#ca-hour", {"rotation": 330, "svgOrigin": "1520 160"}, b(9), "power1.in", b(25))
    # labels on the beat, one word at a time
    tl.ft("#ca-l6 .bg", {"scaleX": 0}, {"scaleX": 1}, 0.3, "expo.out", b(24.4))
    for k in range(3):
        tl.ft(f"#ca-l6 .w:nth-of-type({k+1})", {"opacity": 0, "scale": 1.5, "filter": "blur(12px)"},
              {"opacity": 1, "scale": 1, "filter": "blur(0px)"}, 0.22, "expo.out", b(25 + k * 2))
        sfx(b(25 + k * 2), "impact-bass-2", 0.32)
    # slip avalanche + shake (30-34)
    for i in range(16):
        x0, x1 = 200 + (i * 113) % 1500, 140 + (i * 197) % 1700
        tl.ft(f"#ca-fly{i}", {"opacity": 1, "x": x0, "y": -140, "rotation": (i * 37) % 90 - 45},
              {"opacity": 1, "x": x1, "y": 1240, "rotation": (i * 53) % 360 - 180}, 1.1 + (i % 4) * 0.15, "power1.in", b(30) + i * 0.09)
    sfx(b(30.2), "paper", 0.6, 2.2)
    for k in range(10):
        tl.to("#ca-shake", {"x": [10, -12, 8, -9, 12, -7, 9, -10, 6, 0][k], "y": [-6, 5, -4, 7, -5, 3, -6, 4, -2, 0][k]}, 0.05, "none", b(31) + k * 0.05)
    tl.to("#ca-head", {"y": 46, "rotation": 8, "svgOrigin": "820 420"}, 0.4, "power2.in", b(32.6))
    label_out_l6 = b(33.8)
    tl.to("#ca-l6", {"opacity": 0, "filter": "blur(10px)"}, 0.18, "power3.in", label_out_l6)
    # ---- freeze (34-40)
    sfx(b(34), "scratch", 0.7)
    tl.set("#ca-flyers > g", {"opacity": 0}, b(34))
    tl.to("#ca-cam", {"filter": "grayscale(1) brightness(0.55)"}, 0.25, "power2.out", b(34))
    tl.to("#ca-cam", {"scale": 1.05, "x": -48, "y": -27}, b(6), "sine.inOut", b(34))
    sfx(b(34.4), "tick", 0.55, b(5.4), at_start=True)
    label(tl, "ca-l7", b(34.5), b(38.7))
    sfx(b(40), "riser", 0.35)   # its peak lands on beat 40
    # ---- the register drops in on the drop (39-40)
    tl.to("#ca-reg", {"y": 0}, b(1), "bounce.out", b(39.1))
    whoosh(b(39.1), 0.4)
    sfx(b(40), "impact-bass-1", 0.75)
    tl.to("#ca-cam", {"filter": "grayscale(0) brightness(1)", "scale": 1, "x": 0, "y": 0}, 0.45, "power2.inOut", b(40))
    tl.set("#ca-cam", {"filter": "none"}, b(40) + 0.5)
    tl.set("#ca-book", {"opacity": 0}, b(39.6))
    # calm comes back
    tl.to("#ca-head", {"y": 0, "rotation": 0, "svgOrigin": "820 420"}, 0.5, "back.out(2)", b(40.2))
    tl.to("#ca-wave", {"opacity": 0}, 0.1, "none", b(40.4))
    tl.to("#ca-smile", {"opacity": 1}, 0.1, "none", b(40.4))
    tl.to("#ca-browl", {"rotation": 0, "svgOrigin": "795 360"}, 0.2, "power2.out", b(40.4))
    tl.to("#ca-browr", {"rotation": 0, "svgOrigin": "845 360"}, 0.2, "power2.out", b(40.4))
    tl.to("#ca-sweat0, #ca-sweat1", {"opacity": 0}, 0.2, "none", b(40.2))
    tl.to("#ca-bubbles > g", {"opacity": 0, "scale": 0.4}, 0.2, "power3.in", b(40.2))
    tl.to("#ca-crowd", {"x": 420}, 0.9, "power3.inOut", b(40.1))
    for i in range(3):
        tl.ft(f"#ca-heart{i}", {"opacity": 0, "scale": 0.3, "transformOrigin": "50% 100%"}, {"opacity": 1, "scale": 1}, 0.35, "back.out(2.6)", b(41.2) + i * 0.15)
    tl.to("#ca-hearts > g", {"opacity": 0}, 0.15, "none", b(45))
    for i in range(14):
        tl.to(f"#ca-slip{i}", {"x": -700, "y": -300, "rotation": -90, "opacity": 0}, 0.5, "power3.in", b(40) + i * 0.02)
    # the title on the reveal
    tl.ft("#ca-meet", {"opacity": 0, "scale": 1.4, "filter": "blur(14px)"}, {"opacity": 1, "scale": 1, "filter": "blur(0px)"}, 0.4, "expo.out", b(40.4))
    tl.ft("#ca-meet-sub", {"opacity": 0, "filter": "blur(8px)"}, {"opacity": 1, "filter": "blur(0px)"}, 0.25, "power2.out", b(41))
    tl.to("#ca-meetbox", {"opacity": 0, "filter": "blur(12px)"}, 0.22, "power3.in", b(45.2))
    # ---- zoom through the register's screen (45.5-48)
    tl.to("#ca-cam", cam_to(900, 342, 320, 180), b(2.3), "power3.in", b(45.6))
    sfx(b(47.9), "whoosh-cinematic", 0.4)
    tl.ft("#ca-full", {"opacity": 0}, {"opacity": 1}, 0.04, "none", b(47.9) - 0.04)
    html = f'''<template>
  <style>{FONTS}
    #root {{ position: absolute; inset: 0; overflow: hidden; font-family: "Jakarta", sans-serif; background: #efe4d8; }}
    #ca-shake {{ position: absolute; inset: 0; }}
    #ca-cam {{ position: absolute; left: 0; top: 0; width: 1920px; height: 1080px; transform-origin: 0 0; }}
    #ca-full {{ position: absolute; left: 0; top: 0; width: 1920px; height: 1080px; opacity: 0; }}
    #ca-meetbox {{ position: absolute; left: 96px; top: 740px; display: flex; align-items: center; gap: 30px; }}
    #ca-meet {{ display: flex; align-items: center; gap: 28px; padding: 22px 40px 22px 22px; background: #1e120c; border-radius: 120px;
      color: #fdf9f4; font-size: 96px; font-weight: 800; letter-spacing: -0.045em; transform-origin: 0 50%; }}
    #ca-meet img {{ width: 120px; height: 120px; border-radius: 50%; background: #fff; }}
    #ca-meet-sub {{ position: absolute; left: 10px; top: 182px; white-space: nowrap; font-size: 46px; font-weight: 700; color: #fdf9f4;
      letter-spacing: -0.02em; }}
    {LAB_CSS}
  </style>
  <div id="root" data-composition-id="cafe" data-width="1920" data-height="1080">
    <div id="ca-shake" data-layout-allow-overflow>
      <div id="ca-cam">{cafe_svg(p, "02-setup-business.png")}</div>
    </div>
    <div id="ca-labels" data-layout-allow-overlap>{lab_html}</div>
    <div id="ca-meetbox" data-layout-allow-overlap>
      <div id="ca-meet"><img src="assets/logo.png" alt="" />Meet CaPera POS</div>
      <div id="ca-meet-sub">The register made for cafés.</div>
    </div>
    <img id="ca-full" src="assets/screens/02-setup-business.png" alt="" />
  </div>
  <script>
    const tl = gsap.timeline({{ paused: true }});
{tl.js()}
    window.__timelines["cafe"] = tl;
  </script>
</template>'''
    return html


# ====================================================================== product sections

FULL = (0, 0, 1920, 1080)

def placement(region, side, box=None):
    rx, ry, rw, rh = region
    if box is None and rw / rh > 3.2:
        box = (90, 590, 1740, 400)      # a strip reads better full width under the caption than squeezed beside it
    ax, ay, aw, ah = box or ((700, 100, 1130, 880) if side == "left" else (90, 100, 1130, 880))
    s = min(aw / rw, ah / rh, 2.0)
    w, h = rw * s, rh * s
    x = ax + (aw - w) / 2
    y = ay + (ah - h) / 2
    return s, x - rx * s, y - ry * s

def win_props(region, s, X, Y, cw, ch, blur=0):
    rx, ry, rw, rh = region
    r = 22 / s
    return {"x": round(X, 1), "y": round(Y, 1), "scale": round(s, 4),
            "filter": f"drop-shadow(0px {f(28/s)}px {f(40/s)}px rgba(30,18,12,0.38)) blur({f(blur/s)}px)"}, \
           {"clipPath": f"inset({f(ry)}px {f(cw-rx-rw)}px {f(ch-ry-rh)}px {f(rx)}px round {f(r)}px)"}

def to_canvas(pt, s, X, Y):
    return pt[0] * s + X, pt[1] * s + Y


def build_section(sec, index):
    sid = sec["id"]
    side = sec.get("side", "left")
    tl = TL()
    shots = sec["shots"]
    sizes = {k: logical(v) for k, v in shots.items()}
    cw = max(w for w, h in sizes.values())
    ch = max(h for w, h in sizes.values())
    capx = 96 if side == "left" else 1290
    dark = sec.get("dark", False)
    ink, muted, faint = (CREAM, "#e6d7cc", "rgba(253,249,244,0.06)") if dark else (INK, MUTED, "rgba(42,26,18,0.07)")
    chip_bg, chip_fg, accent = (CREAM, INK, HL) if dark else (INK, CREAM, ACCENT)
    steps = sec["steps"]
    dur = b(sec["beats"])
    entry = sec.get("entry", "slam")
    # ---------- chapter word, then it becomes the background word
    wordx = 70 if side == "left" else 760
    if entry == "slam":
        tl.ft(f"#{sid}-word", {"opacity": 0, "scale": 1.5, "filter": "blur(16px)", "x": 0, "y": 0, "color": ink},
              {"opacity": 1, "scale": 1, "filter": "blur(0px)"}, 0.38, "expo.out", 0.02)
        sfx(0.04, "impact-bass-2", 0.32)
        tl.to(f"#{sid}-word", {"scale": 360 / 250, "x": wordx - 200, "y": 330, "color": faint}, 0.6, "power3.inOut", b(1.3))
        tl.ft(f"#{sid}-eyebrow", {"opacity": 0, "scale": 0.6}, {"opacity": 1, "scale": 1}, 0.3, "back.out(2.2)", 0.15)
    else:
        bg = {"scale": 360 / 250, "x": wordx - 200, "y": 330, "color": faint}
        tl.ft(f"#{sid}-word", dict(bg, opacity=0), dict(bg, opacity=1), 0.5, "power2.out", b(1))
        tl.ft(f"#{sid}-eyebrow", {"opacity": 0, "scale": 0.6}, {"opacity": 1, "scale": 1}, 0.3, "back.out(2.2)", b(1.2))
    # ---------- window steps
    prev_shot = None
    prev_title = None
    for i, st in enumerate(steps):
        t = b(st["at"])
        s, X, Y = placement(st["region"], side, st.get("box"))
        st["_place"] = (s, X, Y)
        use(shots[st["shot"]], s)
        wp, cp = win_props(st["region"], s, X, Y, cw, ch)
        if i == 0:
            if entry == "slam":
                t_in = b(1.3)
                wp0 = dict(wp); wp0["x"] = wp["x"] + (1500 if side == "left" else -1500)
                wp0["filter"] = win_props(st["region"], s, X, Y, cw, ch, 22)[0]["filter"]
                tl.set(f"#{sid}-clip", cp, 0)
                tl.ft(f"#{sid}-win", wp0, wp, 0.55, "expo.out", t_in)
                whoosh(t_in + 0.05)
            else:   # from the café zoom-through: the window starts as the whole frame
                wp0, cp0 = win_props(FULL, 1, 0, 0, cw, ch)
                tl.set(f"#{sid}-clip", cp0, 0)
                tl.set(f"#{sid}-win", wp0, 0)
                tl.to(f"#{sid}-win", wp, 0.9, "expo.out", b(0.4))
                tl.to(f"#{sid}-clip", cp, 0.9, "expo.out", b(0.4))
        else:
            tl.to(f"#{sid}-win", wp, 0.62, "power3.inOut", t)
            tl.to(f"#{sid}-clip", cp, 0.62, "power3.inOut", t)
            if st.get("sound", True):
                sfx(t + 0.25, "whoosh-short", 0.18)
        if st["shot"] != prev_shot:
            if prev_shot is not None:
                tl.ft(f"#{sid}-{st['shot']}", {"opacity": 0}, {"opacity": 1}, 0.16, "power2.out", t + st.get("swap", 0.0), {"immediateRender": False})
                tl.to(f"#{sid}-{prev_shot}", {"opacity": 0}, 0.1, "none", t + st.get("swap", 0.0) + 0.16)
            prev_shot = st["shot"]
        # caption
        if st.get("title"):
            tid = f"{sid}-t{i}"
            t_cap = t + 0.08
            if prev_title:
                tl.to(f"#{prev_title}", {"opacity": 0, "filter": "blur(8px)"}, 0.15, "power3.in", t)
            words_in(tl, f"#{tid} .title .w", t_cap, 0.06)
            if st.get("sub"):
                tl.ft(f"#{tid} .sub", {"opacity": 0, "filter": "blur(6px)"}, {"opacity": 1, "filter": "blur(0px)"}, 0.2, "power2.out", t_cap + 0.35)
            prev_title = tid
        # annotations on this step
        nxt = b(steps[i + 1]["at"]) if i + 1 < len(steps) else b(sec["exit"]["at"])
        for k, (hx, hy, hw, hh, hb) in enumerate(st.get("hl", [])):
            hid = f"{sid}-h{i}-{k}"
            tl.ft(f"#{hid}", {"opacity": 1, "scaleX": 0}, {"opacity": 1, "scaleX": 1}, 0.3, "expo.out", t + b(hb))
            tl.to(f"#{hid}", {"opacity": 0}, 0.12, "none", nxt - 0.05)
        for k, (px, py, text, pb) in enumerate(st.get("pins", [])):
            pid = f"{sid}-p{i}-{k}"
            tl.ft(f"#{pid}", {"opacity": 0, "scale": 0.3, "rotation": -8}, {"opacity": 1, "scale": 1, "rotation": -3}, 0.4, "back.out(2.6)", t + b(pb))
            sfx(t + b(pb) + 0.04, "pop", 0.32)
            tl.to(f"#{pid}", {"opacity": 0, "scale": 0.8}, 0.14, "power3.in", nxt - 0.05)
        for (name, sb, vol) in st.get("sfx", []):
            sfx(t + b(sb), name, vol)
    # ---------- cursor (clicks in screen coords, mapped through the step that is on screen)
    clicks = list(sec.get("clicks", []))
    ex = sec["exit"]
    s_e, X_e, Y_e = placement(ex["region"], side, ex.get("box"))
    use(shots[ex.get("shot", steps[-1]["shot"])], s_e)
    if entry != "slam":
        use(shots[steps[0]["shot"]], 1.0)
    for v in shots.values():          # shots shown only through a swap (the Latte capture) take the section's largest scale
        if v not in USED:
            use(v, max(st["_place"][0] for st in steps))
    if ex.get("region") != steps[-1]["region"] or ex.get("shot", steps[-1]["shot"]) != steps[-1]["shot"]:
        wp, cp = win_props(ex["region"], s_e, X_e, Y_e, cw, ch)
        te = b(ex["at"])
        tl.to(f"#{sid}-win", wp, 0.55, "power3.inOut", te)
        tl.to(f"#{sid}-clip", cp, 0.55, "power3.inOut", te)
        if ex.get("shot") and ex["shot"] != prev_shot:
            tl.ft(f"#{sid}-{ex['shot']}", {"opacity": 0}, {"opacity": 1}, 0.14, "none", te, {"immediateRender": False})
            tl.to(f"#{sid}-{prev_shot}", {"opacity": 0}, 0.1, "none", te + 0.14)
        pass
    clicks.append((ex["at"] + 1.3, ex["click"], "exit"))
    cur_on = None
    for k, (cb, pt, which) in enumerate(clicks):
        # which step is on screen at that beat
        if which == "exit":
            s, X, Y = s_e, X_e, Y_e
        else:
            on = [st for st in steps if st["at"] <= cb][-1]
            s, X, Y = on["_place"]
        cx, cy = to_canvas(pt, s, X, Y)
        tc = b(cb)
        tl.set(f"#{sid}-cursor", {"x": cx + 200, "y": cy + 170, "opacity": 0}, tc - 0.75)
        tl.to(f"#{sid}-cursor", {"opacity": 1}, 0.15, "none", tc - 0.75)
        tl.to(f"#{sid}-cursor", {"x": cx, "y": cy}, 0.45, "power3.inOut", tc - 0.5)
        if which != "exit":
            tl.to(f"#{sid}-cursor", {"opacity": 0}, 0.2, "none", tc + 0.45)
        tl.to(f"#{sid}-cursor-art", {"scale": 0.78}, 0.05, "power2.in", tc - 0.05)
        tl.to(f"#{sid}-cursor-art", {"scale": 1}, 0.14, "back.out(3)", tc)
        sfx(tc, "click", 0.55)
        if which == "exit":
            ex["_click"] = (cx, cy, tc)
    # ---------- exit: iris from the click into the next section's ground
    cx, cy, tc = ex["_click"]
    if prev_title:
        tl.to(f"#{prev_title}", {"opacity": 0, "filter": "blur(8px)"}, 0.15, "power3.in", tc)
    nxt = ex["next"]
    ex["_iris"] = f"clip-path: circle(0px at {f(cx)}px {f(cy)}px); background: {nxt};"
    tl.to(f"#{sid}-iris", {"clipPath": f"circle(2300px at {f(cx)}px {f(cy)}px)"}, min(0.5, dur - tc - 0.02), "power3.in", tc + 0.04)
    if ex.get("sound", "whoosh") == "whoosh":
        whoosh(tc + 0.2, 0.3)
    # ---------- markup
    first = steps[0]["shot"]
    imgs = "\n".join(f'<img id="{sid}-{k}" class="shot" src="assets/screens/{v}" alt="" style="width:{sizes[k][0]}px; height:{sizes[k][1]}px;{" opacity:1;" if k == first else ""}" />'
                     for k, v in shots.items())
    caps = []
    for i, st in enumerate(steps):
        if st.get("title"):
            sub = f'<div class="sub">{st["sub"]}</div>' if st.get("sub") else ""
            caps.append(f'<div id="{sid}-t{i}" class="t"><div class="title">{words_html(st["title"])}</div>{sub}</div>')
    marks = []
    for i, st in enumerate(steps):
        s, X, Y = st["_place"]
        for k, (hx, hy, hw, hh, hb) in enumerate(st.get("hl", [])):
            x0, y0 = to_canvas((hx, hy), s, X, Y)
            marks.append(f'<div id="{sid}-h{i}-{k}" class="hl" style="left:{f(x0-6)}px; top:{f(y0-6)}px; width:{f(hw*s+12)}px; height:{f(hh*s+12)}px;"></div>')
        for k, (px, py, text, pb) in enumerate(st.get("pins", [])):
            x0, y0 = to_canvas((px, py), s, X, Y)
            marks.append(f'<div id="{sid}-p{i}-{k}" class="pin" style="left:{f(x0)}px; top:{f(y0)}px;">{text}</div>')
    ground = sec["ground"]
    html = f'''<template>
  <style>{FONTS}
    #root {{ position: absolute; inset: 0; overflow: hidden; font-family: "Jakarta", sans-serif; }}
    #{sid}-ground {{ position: absolute; inset: 0; background: {ground}; }}
    #{sid}-word {{ position: absolute; left: 200px; top: 300px; font-size: 250px; font-weight: 800; letter-spacing: -0.05em;
      line-height: 1; color: {ink}; white-space: nowrap; transform-origin: 0 50%; }}
    #{sid}-cap {{ position: absolute; left: {capx}px; top: 300px; width: 540px; color: {ink}; }}
    #{sid}-eyebrow {{ display: inline-block; padding: 10px 20px; border-radius: 999px; background: {chip_bg}; color: {chip_fg};
      font-size: 28px; font-weight: 700; letter-spacing: 0.05em; transform-origin: 0 50%; }}
    #{sid}-cap .t {{ position: absolute; left: 0; top: 80px; width: 540px; }}
    #{sid}-cap .title {{ font-size: 76px; font-weight: 800; letter-spacing: -0.035em; line-height: 1.0; }}
    #{sid}-cap .title .w {{ display: inline-block; opacity: 0; }}
    #{sid}-cap .accent {{ color: {accent}; }}
    #{sid}-cap .sub {{ margin-top: 26px; font-size: 34px; font-weight: 600; line-height: 1.22; color: {muted}; opacity: 0; }}
    #{sid}-win {{ position: absolute; left: 0; top: 0; transform-origin: 0 0; }}
    #{sid}-clip {{ position: relative; width: {cw}px; height: {ch}px; background: #1e120c; }}
    #{sid}-clip .shot {{ position: absolute; left: 0; top: 0; opacity: 0; }}
    .hl {{ position: absolute; border: 5px solid {HL}; border-radius: 14px; transform-origin: 0 50%; opacity: 0; }}
    .pin {{ position: absolute; padding: 12px 22px; border-radius: 16px; background: {CREAM}; color: #1e120c; font-size: 30px;
      font-weight: 800; letter-spacing: -0.01em; white-space: nowrap; border: 3px solid #1e120c;
      box-shadow: 0 12px 26px rgba(20,12,8,0.3); opacity: 0; transform-origin: 0 50%; }}
    .cursor {{ position: absolute; left: 0; top: 0; opacity: 0; }}
    .cursor svg {{ display: block; filter: drop-shadow(0 4px 6px rgba(0,0,0,0.4)); }}
    #{sid}-cursor-art {{ transform-origin: 3px 2px; }}
    #{sid}-iris {{ position: absolute; inset: 0; }}
  </style>
  <div id="root" data-composition-id="{sid}" data-width="1920" data-height="1080">
    <div id="{sid}-ground"></div>
    <div id="{sid}-word" data-layout-ignore>{sec["word"]}</div>
    <div id="{sid}-cap" data-layout-allow-overlap>
      <div id="{sid}-eyebrow">{sec["eyebrow"]}</div>
      {"".join(caps)}
    </div>
    <div id="{sid}-win" data-layout-allow-overflow><div id="{sid}-clip">
{imgs}
    </div></div>
    <div id="{sid}-marks" data-layout-allow-overlap>{"".join(marks)}</div>
    <div id="{sid}-cursor" class="cursor"><div id="{sid}-cursor-art">{CURSOR_SVG}</div></div>
    <div id="{sid}-iris" data-layout-ignore style="{ex['_iris']}"></div>
  </div>
  <script>
    const tl = gsap.timeline({{ paused: true }});
{tl.js()}
    window.__timelines["{sid}"] = tl;
  </script>
</template>'''
    return html


G = dict(latte="#f4ece3", peach="#f7d9c4", cream="#fbf6f0", oat="#efe4d8", tan="#e8b996")
NAV_STAFF = {"POS": (791, 1020), "Sales": (960, 1020), "More": (1128, 1020)}
NAV_ADMIN = {"Reports": (550, 1020), "History": (737, 1020), "Inventory": (946, 1020), "Accounts": (1158, 1020), "Settings": (1380, 1020)}

SECTIONS = [
    # Step 0 is the whole screen under the chapter word (no caption); each later step is one feature, one short title.
    dict(id="s1", beats=14, ground=G["latte"], word="SETUP", eyebrow="FIRST RUN", side="left", entry="zoom",
         shots={"a": "02-setup-business.png", "b": "02-setup-theme.png", "c": "02-setup-accounts.png"},
         steps=[
             dict(at=0, shot="a", region=FULL),
             dict(at=3.5, shot="a", region=(470, 60, 1400, 470), title="Name and *logo*", hl=[(490, 380, 110, 110, 0.9)]),
             dict(at=6.5, shot="b", region=(470, 60, 1400, 450), title="Pick a *look*"),
             dict(at=9.5, shot="c", region=(470, 60, 1400, 640), title="Staff and *admins*",
                  pins=[(520, 290, "Admin", 1.0), (520, 440, "Staff", 1.4)]),
         ],
         clicks=[(8.2, (1020, 395), "click")],
         exit=dict(at=12.0, region=(1260, 880, 640, 160), click=(1773, 963), next=G["peach"])),
    dict(id="s2", beats=11, ground=G["peach"], word="SIGN IN", eyebrow="EVERY SHIFT", side="right",
         shots={"a": "01-login.png", "b": "06-forgot.png", "c": "06-forgot-sent.png"},
         steps=[
             dict(at=0, shot="a", region=FULL),
             dict(at=3.3, shot="b", region=(630, 215, 660, 650), title="Forgot your *password?*"),
             dict(at=6.2, shot="c", region=(645, 340, 630, 400), title="Sent to the *admin*"),
         ],
         clicks=[(5.5, (1088, 787), "click")],
         exit=dict(at=8.7, shot="a", region=(650, 440, 620, 440), click=(960, 729), next=G["cream"])),
    dict(id="s3", beats=18, ground=G["cream"], word="POS", eyebrow="STAFF · POS", side="left",
         shots={"a": "03-pos-menu.png", "b": "03-pos-options.png", "c": "03-pos-order.png"},
         steps=[
             dict(at=0, shot="a", region=FULL),
             dict(at=3.3, shot="a", region=(30, 125, 1265, 165), title="Search or *scan*"),
             dict(at=6.1, shot="a", region=(345, 690, 300, 290), title="Low stock, *flagged*", hl=[(375, 725, 85, 40, 0.8)]),
             dict(at=9.0, shot="b", region=(556, 150, 808, 780), title="Drinks *your way*",
                  hl=[(742, 400, 210, 52, 0.9), (703, 514, 193, 52, 1.3), (865, 628, 233, 52, 1.7)]),
             dict(at=13.0, shot="c", region=(1316, 140, 568, 800), title="It adds *itself up*"),
         ],
         clicks=[],
         exit=dict(at=15.8, region=(1316, 690, 568, 250), click=(1598, 880), next=G["oat"])),
    dict(id="s4", beats=17, ground=G["oat"], word="PAY", eyebrow="STAFF · CHECKOUT", side="right",
         shots={"a": "04-payment.png", "b": "04-payment-done.png", "c": "04-receipt.png"},
         steps=[
             dict(at=0, shot="a", region=FULL),
             dict(at=3.3, shot="a", region=(36, 150, 1220, 450), title="Quick *cash* buttons", hl=[(455, 527, 148, 52, 1.0)]),
             dict(at=6.1, shot="a", region=(60, 630, 1170, 390), title="Change, *worked out*"),
             dict(at=9.0, shot="b", region=(616, 145, 690, 795), title="Payment *complete*", sfx=[("register", 0.15, 0.55)]),
             dict(at=12.0, shot="c", region=(742, 244, 422, 622), title="A real *receipt*", sfx=[("drawer-receipt", 0.2, 0.45)]),
         ],
         clicks=[],
         exit=dict(at=14.9, shot="c", region=(640, 600, 640, 400), click=(797, 926), next=G["peach"])),
    dict(id="s5", beats=19, ground=G["peach"], word="SALES", eyebrow="STAFF · SALES", side="left",
         shots={"a": "08-sales-tall.png", "b": "08-close-shift.png", "c": "08-shift-report.png"},
         steps=[
             dict(at=0, shot="a", region=FULL),
             dict(at=3.2, shot="a", region=(30, 300, 1840, 240), title="Today's *numbers*"),
             dict(at=5.9, shot="a", region=(36, 565, 1222, 560), title="Every *order*"),
             dict(at=8.6, shot="a", region=(1290, 1300, 570, 460), title="Cash *drawer*"),
             dict(at=11.2, shot="b", region=(600, 118, 720, 845), title="Close *shift*", hl=[(1140, 740, 140, 44, 1.0)]),
             dict(at=13.8, shot="c", region=(742, 244, 422, 606), title="Shift *report*"),
         ],
         clicks=[(10.6, (1570, 1697), "click")],
         exit=dict(at=16.6, shot="a", region=(690, 1820, 540, 110), click=(1133, 1874), next=G["cream"])),
    dict(id="s6", beats=13, ground=G["cream"], word="MORE", eyebrow="STAFF · MORE", side="right",
         shots={"a": "07-more-tall.png", "b": "07-picture-set.png", "c": "07-more-latte-tall.png"},
         steps=[
             dict(at=0, shot="a", region=FULL),
             dict(at=3.5, shot="b", region=(646, 192, 628, 696), title="Your *photo*", sfx=[("shutter", 0.9, 0.5)]),
             dict(at=6.0, shot="a", region=(36, 826, 1275, 450), title="Pick a *theme*"),
             dict(at=8.8, shot="a", region=(1342, 305, 540, 370), title="Printer *status*"),
         ],
         clicks=[(7.3, (520, 1095), "click")],
         exit=dict(at=10.8, region=(1440, 0, 480, 120), click=(1795, 54), next="#2a1810"),
         theme_switch=(7.3, "c", G["latte"])),
    dict(id="s7", beats=16, ground="#2a1810", word="REPORTS", eyebrow="OWNER · ADMIN APP", side="left", dark=True,
         shots={"a": "09-reports-tall.png"},
         steps=[
             dict(at=0, shot="a", region=FULL),
             dict(at=3.2, shot="a", region=(30, 300, 1850, 340), title="Any *date range*", hl=[(165, 305, 165, 56, 0.9)]),
             dict(at=5.9, shot="a", region=(36, 663, 1188, 560), title="Best *sellers*", hl=[(60, 790, 1150, 50, 0.9)]),
             dict(at=8.6, shot="a", region=(1253, 1040, 627, 800), title="Busiest *hours*", hl=[(1270, 1255, 600, 46, 1.0)]),
             dict(at=11.3, shot="a", region=(1253, 663, 627, 345), title="Sales by *category*"),
         ],
         clicks=[],
         exit=dict(at=13.9, region=(440, 2440, 1040, 100), click=(757, 2483), next=G["oat"])),
    dict(id="s8", beats=11, ground=G["oat"], word="HISTORY", eyebrow="ADMIN · HISTORY", side="right",
         shots={"a": "11-history-tall.png", "b": "11-void.png"},
         steps=[
             dict(at=0, shot="a", region=FULL),
             dict(at=3.5, shot="a", region=(1300, 570, 565, 795), title="Every *detail*"),
             dict(at=6.0, shot="b", region=(600, 150, 720, 780), title="Void it. *Restock* it.", hl=[(645, 731, 630, 64, 0.9)]),
         ],
         clicks=[(5.5, (1580, 1301), "click")],
         exit=dict(at=8.9, shot="a", region=(440, 1990, 1040, 100), click=(941, 2036), next=G["peach"])),
    dict(id="s9", beats=16, ground=G["peach"], word="INVENTORY", eyebrow="ADMIN · INVENTORY", side="left",
         shots={"a": "05-inventory-tall.png", "b": "05-product-add.png", "c": "05-inventory-added.png"},
         steps=[
             dict(at=0, shot="a", region=FULL),
             dict(at=3.5, shot="a", region=(36, 305, 1856, 230), title="Stock *counts*"),
             dict(at=6.3, shot="a", region=(1120, 650, 770, 960), title="Stock *levels*"),
             dict(at=8.8, shot="a", region=(36, 1199, 1856, 110), title="Low-stock *alerts*"),
             dict(at=11.2, shot="b", region=(480, 10, 960, 1065), title="New drink, *own photo*", hl=[(548, 586, 100, 62, 1.0)]),
         ],
         clicks=[],
         exit=dict(at=13.9, shot="c", region=(440, 975, 1040, 95), click=(1158, 1020), next=G["oat"])),
    dict(id="s10", beats=13, ground=G["oat"], word="PEOPLE", eyebrow="ADMIN · ACCOUNTS", side="right",
         shots={"a": "06-accounts-ticket.png", "b": "06-reset.png", "c": "06-accounts-tall.png", "d": "06-accounts-done.png"},
         steps=[
             dict(at=0, shot="a", region=FULL),
             dict(at=3.5, shot="a", region=(36, 305, 1835, 290), title="Password *help*", pins=[(1300, 330, "Via sign-in", 0.35)]),
             dict(at=6.3, shot="b", region=(646, 278, 628, 523), title="New *PIN*"),
             dict(at=9.0, shot="c", region=(36, 305, 1278, 640), title="Reset or *remove*"),
         ],
         clicks=[(5.6, (1709, 505), "click")],
         exit=dict(at=10.9, shot="d", region=(440, 975, 1040, 95), click=(1380, 1020), next=G["latte"])),
    dict(id="s11", beats=13, ground=G["latte"], word="SETTINGS", eyebrow="ADMIN · SETTINGS", side="left",
         shots={"a": "12-settings-tall.png"},
         steps=[
             dict(at=0, shot="a", region=FULL),
             dict(at=3.5, shot="a", region=(1342, 307, 538, 671), title="Back up *everything*"),
             dict(at=6.3, shot="a", region=(37, 1319, 1275, 361), title="System *info*"),
             dict(at=9.0, shot="a", region=(37, 843, 1275, 445), title="Four *themes*"),
         ],
         clicks=[],
         exit=dict(at=10.4, region=(37, 843, 1275, 445), click=(520, 1111), next=G["latte"], sound="flood")),
]


def build_more_theme_switch(sec):
    """s6: the click on Latte swaps the More screen to its Latte capture and floods the ground."""
    return None


# ====================================================================== themes, calm, end

THEMES = [("Latte", "10-theme-pos-latte.png", "#f4ece3", "#9a5f3a", "#2a1a12"),
          ("Matcha", "10-theme-pos-matcha.png", "#16241c", "#a8c98a", "#f3f7ef"),
          ("Midnight", "10-theme-pos-midnight.png", "#181b22", "#9ec5ff", "#f2f4f8"),
          ("Espresso", "10-theme-pos-espresso.png", "#2a1810", "#f7d9c4", "#fdf9f4")]

def build_themes(beats):
    tl = TL()
    for t_ in THEMES:
        use(t_[1], 1.0)
    s = 0.62
    w, h = 1920 * s, 1080 * s
    X, Y = (1920 - w) / 2, 1080 - h - 70
    tl.ft("#th-win", {"x": X, "y": Y + 900, "scale": s}, {"x": X, "y": Y, "scale": s}, 0.6, "expo.out", 0)
    whoosh(0.08)
    tl.ft("#th-title .w", {"opacity": 0, "filter": "blur(8px)"}, {"opacity": 1, "filter": "blur(0px)"}, 0.18, "power2.out", 0.3, {"stagger": 0.07})
    for i, (name, png, ground, accent, ink) in enumerate(THEMES):
        t = b(i * 2)
        if i:
            tl.to("#th-ground", {"backgroundColor": ground}, 0.4, "power2.inOut", t)
            tl.to("#th-title", {"color": ink}, 0.4, "power2.inOut", t)
            tl.ft(f"#th-s{i}", {"opacity": 0}, {"opacity": 1}, 0.4, "power2.inOut", t)
            sfx(t, "whoosh-short", 0.25)
        tl.ft(f"#th-n{i}", {"opacity": 0, "y": 60, "filter": "blur(8px)"}, {"opacity": 1, "y": 0, "filter": "blur(0px)"}, 0.25, "expo.out", t + 0.05)
        sfx(t + 0.08, "pop", 0.3)
        if i < 3:
            tl.to(f"#th-n{i}", {"opacity": 0, "y": -60, "filter": "blur(8px)"}, 0.18, "power3.in", b(i * 2 + 2) - 0.12)
    # the last theme's screen grows to the whole frame (it becomes the café register's screen)
    t_end = b(beats - 1.6)
    tl.to("#th-title, #th-n3", {"opacity": 0, "filter": "blur(10px)"}, 0.2, "power3.in", t_end - 0.1)
    tl.to("#th-win", {"x": 0, "y": 0, "scale": 1}, b(1.5), "power3.inOut", t_end)
    tl.to("#th-win", {"borderRadius": 0}, b(1.5), "power3.inOut", t_end)
    imgs = "".join(f'<img id="th-s{i}" src="assets/screens/{png}" alt="" style="position:absolute; left:0; top:0; width:1920px; height:1080px; opacity:{1 if i == 0 else 0};" />' for i, (_, png, *_r) in enumerate(THEMES))
    names = "".join(f'<div id="th-n{i}" class="nm" style="color:{acc};">{n}</div>' for i, (n, _, _, acc, _) in enumerate(THEMES))
    html = f'''<template>
  <style>{FONTS}
    #root {{ position: absolute; inset: 0; overflow: hidden; font-family: "Jakarta", sans-serif; }}
    #th-ground {{ position: absolute; inset: 0; background: {THEMES[0][2]}; }}
    #th-title {{ position: absolute; left: 96px; top: 70px; font-size: 76px; font-weight: 800; letter-spacing: -0.035em; color: {THEMES[0][4]}; }}
    #th-title .w {{ display: inline-block; opacity: 0; }}
    .nm {{ position: absolute; right: 96px; top: 58px; font-size: 96px; font-weight: 800; letter-spacing: -0.045em; opacity: 0; }}
    #th-win {{ position: absolute; left: 0; top: 0; width: 1920px; height: 1080px; transform-origin: 0 0; border-radius: 36px; overflow: hidden;
      box-shadow: 0 50px 90px rgba(0,0,0,0.35); }}
  </style>
  <div id="root" data-composition-id="themes" data-width="1920" data-height="1080">
    <div id="th-ground"></div>
    <div id="th-title">{words_html("Four themes. One tap.")}</div>
    <div id="th-names" data-layout-allow-overlap>{names}</div>
    <div id="th-win" data-layout-allow-overflow>{imgs}</div>
  </div>
  <script>
    const tl = gsap.timeline({{ paused: true }});
{tl.js()}
    window.__timelines["themes"] = tl;
  </script>
</template>'''
    return html


def build_calm(beats):
    p = "cl"
    use("10-theme-pos-espresso.png", 1.0)
    tl = TL()
    start = cam_to(900, 342, 320, 180)
    tl.ft("#cl-cam", start, {"x": 0, "y": 0, "scale": 1}, 1.3, "power3.inOut", 0)
    sfx(0.1, "whoosh-cinematic", 0.35)
    tl.to("#cl-cam", {"scale": 1.04, "x": -38, "y": -10}, b(beats - 1.15) - 1.35, "sine.inOut", 1.3)
    tl.to("#cl-arm", {"rotation": -22, "svgOrigin": "907 500"}, 0.5, "power2.inOut", 1.3)
    sfx(1.4, "cup", 0.45)
    for i in range(3):
        tl.ft(f"#cl-heart{i}", {"opacity": 0, "scale": 0.3, "transformOrigin": "50% 100%"}, {"opacity": 1, "scale": 1}, 0.35, "back.out(2.6)", 1.6 + i * 0.2)
        sfx(1.62 + i * 0.2, "pop", 0.28)
    tl.ft("#cl-crowd", {"x": 0}, {"x": -120}, b(beats), "none", 0)
    label(tl, "cl-l0", b(2.2), None)
    label(tl, "cl-l1", b(3.6), None)
    tl.to("#cl-labels", {"opacity": 0, "filter": "blur(12px)"}, 0.22, "power3.in", b(beats - 1.2))
    # into the register's screen again, now showing the brand colour
    tl.to("#cl-cam", start, b(1.15), "power3.in", b(beats - 1.15))
    tl.ft("#cl-peach", {"opacity": 0}, {"opacity": 1}, 0.12, "none", b(beats) - 0.14)
    html = f'''<template>
  <style>{FONTS}
    #root {{ position: absolute; inset: 0; overflow: hidden; font-family: "Jakarta", sans-serif; background: #efe4d8; }}
    #cl-cam {{ position: absolute; left: 0; top: 0; width: 1920px; height: 1080px; transform-origin: 0 0; }}
    #cl-peach {{ position: absolute; inset: 0; background: #f7d9c4; opacity: 0; }}
    {LAB_CSS}
  </style>
  <div id="root" data-composition-id="calm" data-width="1920" data-height="1080">
    <div id="cl-cam" data-layout-allow-overflow>{cafe_svg(p, "10-theme-pos-espresso.png", calm=True)}</div>
    <div id="cl-labels" data-layout-allow-overlap>
      <div id="cl-l0" class="lab" style="left:96px; top:720px;"><div class="bg"></div>{words_html("Same café. Same rush.")}</div>
      <div id="cl-l1" class="lab" style="left:96px; top:870px;"><div class="bg"></div>{words_html("*None* of the chaos.")}</div>
    </div>
    <div id="cl-peach"></div>
  </div>
  <script>
    const tl = gsap.timeline({{ paused: true }});
{tl.js()}
    window.__timelines["calm"] = tl;
  </script>
</template>'''
    return html


def build_end(beats):
    tl = TL()
    tl.ft("#en-logo", {"scale": 0, "rotation": -120}, {"scale": 1, "rotation": 0}, 0.7, "back.out(1.7)", b(0.5))
    sfx(b(1.0), "impact-bass-1", 0.7)
    tl.ft("#en-name .l", {"opacity": 0, "y": 40, "filter": "blur(6px)"}, {"opacity": 1, "y": 0, "filter": "blur(0px)"}, 0.2, "expo.out", b(1.4), {"stagger": 0.05})
    tl.ft("#en-tag .w", {"opacity": 0, "filter": "blur(8px)"}, {"opacity": 1, "filter": "blur(0px)"}, 0.18, "power2.out", b(3.2), {"stagger": 0.07})
    tl.ft("#en-roles", {"opacity": 0}, {"opacity": 1}, 0.3, "power2.out", b(5))
    tl.ft("#en-credits", {"opacity": 0}, {"opacity": 1}, 0.4, "power2.out", b(6))
    letters = "".join(f'<span class="l">{c if c != " " else "&nbsp;"}</span>' for c in "CaPera POS")
    html = f'''<template>
  <style>{FONTS}
    #root {{ position: absolute; inset: 0; overflow: hidden; font-family: "Jakarta", sans-serif; background: #f7d9c4; color: {INK}; }}
    #en-lock {{ position: absolute; left: 0; right: 0; top: 330px; display: flex; justify-content: center; align-items: center; gap: 44px; }}
    #en-logo {{ width: 230px; height: 230px; border-radius: 50%; background: #fff; box-shadow: 0 24px 50px rgba(42,26,18,0.25); }}
    #en-name {{ font-size: 150px; font-weight: 800; letter-spacing: -0.05em; line-height: 1; }}
    #en-name .l {{ display: inline-block; }}
    #en-tag {{ position: absolute; left: 0; right: 0; top: 620px; text-align: center; font-size: 54px; font-weight: 700; letter-spacing: -0.02em; }}
    #en-tag .w {{ display: inline-block; }}
    #en-tag .accent {{ color: {ACCENT}; }}
    #en-roles {{ position: absolute; left: 0; right: 0; top: 712px; text-align: center; font-size: 34px; font-weight: 600; color: {MUTED}; }}
    #en-credits {{ position: absolute; left: 0; right: 0; bottom: 48px; text-align: center; font-size: 24px; font-weight: 600; color: {MUTED}; }}
  </style>
  <div id="root" data-composition-id="end" data-width="1920" data-height="1080">
    <div id="en-lock"><img id="en-logo" src="assets/logo.png" alt="CaPera logo" /><div id="en-name">{letters}</div></div>
    <div id="en-tag">{words_html("The café register that works *offline.*")}</div>
    <div id="en-roles">Staff sell. Admins manage. Everything saved on your own computer.</div>
    <div id="en-credits" data-layout-ignore>Music: "Red Moonlight (Radio Edit)" by Pokki DJ, CC BY 3.0 · "Cash Register, Sale Sound" by Dan_AudioFile, CC BY 4.0 · other sounds CC0 (Freesound)</div>
  </div>
  <script>
    const tl = gsap.timeline({{ paused: true }});
{tl.js()}
    window.__timelines["end"] = tl;
  </script>
</template>'''
    return html


# ====================================================================== assemble

def main():
    comp = HERE / "compositions"
    comp.mkdir(exist_ok=True)
    for old in comp.glob("*.html"):
        old.unlink()
    hosts = []
    t = 0.0
    beat = 0

    def host(cid, beats, html):
        nonlocal beat
        start = b(beat)
        dur = round(b(beat + beats) - start, 3)
        (comp / f"{cid}.html").write_text(re.sub(r'(assets/screens/[^"]+)\.png', r'\1.jpg', html))
        hosts.append((cid, start, dur))
        # shift this composition's sfx (collected with local times) to film time
        for k in range(SFX_MARK[0], len(SFX)):
            tt, n, v, ln, a = SFX[k]
            SFX[k] = (tt + start, n, v, ln, a)
        SFX_MARK[0] = len(SFX)
        beat += beats

    SFX_MARK[0] = 0
    host("cafe", 48, build_cafe())
    for sec in SECTIONS:
        html = build_section(sec, 0)
        if sec.get("theme_switch"):
            html = add_theme_switch(sec, html)
        host(sec["id"], sec["beats"], html)
    host("themes", 10, build_themes(10))
    host("calm", 8, build_calm(8))
    host("end", 12, build_end(12))
    total = b(beat)
    assert beat == TOTAL_BEATS, beat
    out = HERE / "assets" / "screens"
    out.mkdir(exist_ok=True)
    for old in out.glob("*"):
        old.unlink()
    for png, sc in sorted(USED.items()):
        # pixels per logical px: the largest scale it is shown at (min 1, max 2), so no image is decoded bigger than it is drawn
        k = min(2.0, max(1.0, -(-sc * 1.05 // 0.25) * 0.25))
        w, h = logical(png)
        im = Image.open(SCREENS / png).convert("RGB")
        im.resize((round(w * k), round(h * k)), Image.LANCZOS).save(out / png.replace(".png", ".jpg"), quality=90)
        print(f"  {png:34s} shown up to {sc:.2f}x -> {k}x")

    # music: muffled until beat 34, silent 34-40, the full track from the drop; fade out under the end card
    pre, gap = b(34), b(40) - b(34)
    post_len = total - b(40)
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-ss", str(MUSIC_IN), "-t", str(total + 1), "-i", str(HERE.parent / "film/assets/music.mp3"),
                    "-filter_complex",
                    f"[0:a]asplit=2[a][b];[a]atrim=0:{pre},lowpass=f=700,lowpass=f=700,volume=0.8,afade=t=out:st={pre-0.25}:d=0.25,asetpts=PTS-STARTPTS[p];"
                    f"[b]atrim={b(40)}:{b(40)+post_len},asetpts=PTS-STARTPTS,afade=t=out:st={post_len-3.0}:d=3.0[q];"
                    f"anullsrc=r=44100:cl=stereo,atrim=0:{gap}[g];[p][g][q]concat=n=3:v=0:a=1[o]",
                    "-map", "[o]", "-b:a", "192k", str(HERE / "assets/music.mp3")], check=True)

    lanes = []
    audio = [f'      <audio id="music" class="clip" src="assets/music.mp3" data-start="0" data-duration="{total}" data-volume="0.6" data-track-index="2"></audio>']
    for k, (tt, n, v, ln, at_start) in enumerate(sorted(SFX)):
        start = tt if at_start else tt - SFX_PEAK[n] + FRAME
        ms = SFX_MEDIA_START.get(n, 0)
        if start < 0:
            ms += -start; start = 0
        length = ln or (SFX_LEN[n] - ms)
        length = min(length, total - start)
        if length <= 0.05:
            continue
        extra = f' data-media-start="{round(ms, 3)}"' if ms else ""
        lane = next((i for i, end in enumerate(lanes) if end <= start), None)
        if lane is None:
            lanes.append(0); lane = len(lanes) - 1
        lanes[lane] = start + length
        audio.append(f'      <audio id="sfx{k}" class="clip" src="assets/sfx/{n}.mp3" data-start="{round(start, 3)}" data-duration="{round(length, 3)}"{extra} data-volume="{v}" data-track-index="{3 + lane}"></audio>')
    host_html = "\n".join(
        f'      <div id="{cid}" data-composition-id="{cid}" data-composition-src="compositions/{cid}.html" data-start="{s}" data-duration="{d}" data-track-index="1" data-track-kind="graphics" data-width="1920" data-height="1080"></div>'
        for cid, s, d in hosts)
    index = f'''<!doctype html>
<html lang="en">
  <head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=1920, height=1080" />
    <script src="https://cdn.jsdelivr.net/npm/gsap@3.15.0/dist/gsap.min.js"></script>
    <style>
      * {{ margin: 0; padding: 0; box-sizing: border-box; }}
      html, body {{ margin: 0; width: 1920px; height: 1080px; overflow: hidden; background: #efe4d8; }}
      #root {{ position: relative; width: 100%; height: 100%; }}
    </style>
  </head>
  <body>
    <div id="root" data-composition-id="main" data-start="0" data-duration="{total}" data-width="1920" data-height="1080">
{host_html}
{chr(10).join(audio)}
    </div>
    <script>
      window.__timelines = window.__timelines || {{}};
      window.__timelines["main"] = gsap.timeline({{ paused: true }});
    </script>
  </body>
</html>
'''
    (HERE / "index.html").write_text(index)
    print(f"{len(hosts)} scenes, {len(audio)} audio clips, {total} s")
    for cid, s, d in hosts:
        print(f"  {cid:7s} {s:7.3f} +{d:.3f}")

SFX_MARK = [0]


def add_theme_switch(sec, html):
    """More: the Latte click swaps to the Latte capture and floods the ground to Latte."""
    cb, shot, colour = sec["theme_switch"]
    sid = sec["id"]
    t = b(cb)
    js = (f'    tl.fromTo("#{sid}-{shot}", {{"opacity": 0}}, {{"opacity": 1, "duration": 0.3, "ease": "power2.inOut", "immediateRender": false}}, {f(t + 0.05)});\n'
          f'    tl.to("#{sid}-a", {{"opacity": 0, "duration": 0.1}}, {f(t + 0.35)});\n'
          f'    tl.to("#{sid}-ground", {{"backgroundColor": "{colour}", "duration": 0.4, "ease": "power2.inOut"}}, {f(t + 0.05)});\n'
          )
    return html.replace(f'    window.__timelines["{sid}"] = tl;', js + f'    window.__timelines["{sid}"] = tl;')


if __name__ == "__main__":
    main()
