"""CaPera POS demo v2 (hyped): writes index.html and compositions/*.html from the scene table below.

Everything is timed in beats of the music (124 BPM, the track starts 25.175 s in so beat 12 is its drop).
Screen coordinates are the captured screens' own pixels (1920 x 1080).
Run:  python3 build.py && ./grade.sh   (grade.sh applies the café photo grades with hyperframes media-treatment)
"""
import json, struct
from pathlib import Path

HERE = Path(__file__).parent
SCREENS = HERE / "assets" / "screens"
B = 60 / 124                       # one beat in seconds
MUSIC_START = 25.175               # offset into the track: film beat 12 = the drop
FW, FH = 1180, 664                 # app frame on the canvas
S0 = FW / 1920
FTOP = 208
FX = {"right": 680, "left": 60}
CX = {"right": 96, "left": 1300}
SFX_PEAK = {"click": 0.073, "click-soft": 0.073, "pop": 0.12, "whoosh": 0.162, "whoosh-short": 0.162, "key-press": 0.02,
            "impact-bass-1": 0.073, "impact-bass-2": 0.022, "whoosh-cinematic": 2.503, "riser": 3.472}
SFX_LEN = {"click": 0.37, "click-soft": 0.37, "pop": 0.72, "whoosh": 0.57, "whoosh-short": 0.57, "key-press": 0.4,
           "impact-bass-1": 2.1, "impact-bass-2": 2.5, "whoosh-cinematic": 5.5, "riser": 10.0}

def b(n):
    return round(n * B, 3)

def size(png):
    d = (SCREENS / png).read_bytes()[:24]
    return struct.unpack(">II", d[16:24])

LIGHT = dict(ink="#2a1a12", accent="#9a5f3a", soft="rgba(42,26,18,0.07)", chip="#2a1a12", chipText="#fdf9f4")
AFTER = dict(ink="#2a1a12", accent="#5a3422", soft="rgba(42,26,18,0.08)", chip="#2a1a12", chipText="#fdf9f4")
NIGHT = dict(ink="#fdf9f4", accent="#f7d9c4", soft="rgba(253,249,244,0.06)", chip="#f7d9c4", chipText="#1e120c")
G = dict(dawn="#efe4d8", morning="#f7d9c4", afternoon="#e8b996", latte="#fbf6f0", night="#1e120c")

# Café grades (applied by grade.sh through hyperframes media-treatment).
GRADES = {
    "c1": {"adjust": {"exposure": -0.05, "contrast": 0.08, "temperature": 0.06}, "effects": {"blur": 0.32}},
    "c2": {"adjust": {"exposure": 0.05, "contrast": 0.06, "temperature": 0.22, "vibrance": 0.1}, "effects": {"blur": 0.32}},
    "c3": {"adjust": {"exposure": -0.95, "contrast": 0.18, "temperature": -0.3, "saturation": -0.25}, "effects": {"blur": 0.32}, "details": {"vignette": 0.35}},
}

# ------------------------------------------------------------------ the film, in beats
# kind "cafe": the café with the register on the counter; ends by zooming through its screen.
# kind "app":  the real app in a tilted frame; whips in and out; camera punches in on the beat.
SCENES = [
    dict(kind="cafe", id="c1", beats=12, clock="6:30 AM", screen="01-login.png",
         words=[(2, "A"), (2.5, "café"), (3, "wakes"), (3.5, "up.")], line=(6, "Meet its register."), first=True),
    dict(kind="app", id="a1", beats=16, ground=G["dawn"], tone=LIGHT, side="right", eyebrow="6:30 AM · FIRST RUN",
         kicker="SET UP", lines=[(2, "Name, logo, *theme*."), (9, "Staff sell. Admins manage.")], bigword="SETUP",
         shots=[(0, "01-login.png"), (0.75, "02-setup-business.png"), (4, "02-setup-theme.png"), (8, "02-setup-accounts.png")],
         cams=[(0, 0, 960, 540, 1.0), (1.25, 1, 1500, 690, 1.45), (3, 0.75, 960, 540, 1.0), (4.25, 1, 1162, 380, 1.6),
               (7, 0.75, 960, 540, 1.0), (8.25, 1, 1164, 520, 1.5), (13, 1.5, 960, 540, 1.05)],
         cursor=[(1.5, 0, 1400, 900, False), (3.5, 1, 1772, 962, True), (7.5, 1.5, 1772, 962, True)],
         pops=[(5, "4 themes", 1500, 260), (10, "Staff + Admin", 1500, 420)],
         sfx=[(3.5, "click"), (7.5, "click"), (5, "pop"), (10, "pop")]),
    dict(kind="app", id="a2", beats=20, ground=G["morning"], tone=LIGHT, side="left", eyebrow="8:00 AM",
         kicker="RUSH HOUR", lines=[(2, "Large. Iced. *Oat milk*."), (10, "Tap, pick, add a note.")], bigword="ORDER",
         shots=[(0, "03-pos-menu.png"), (13, "03-pos-order.png")],
         dialogs=[(4, 13, "03-pos-options-dialog.png")],
         cams=[(0, 0, 960, 540, 1.0), (1, 1, 600, 520, 1.35), (4.25, 1, 900, 600, 1.6), (13.25, 1, 1600, 520, 1.55)],
         cursor=[(1, 0, 900, 900, False), (3.5, 1.25, 180, 470, True), (6, 1, 846, 408, True), (7, 0.75, 798, 522, True),
                 (8, 0.75, 980, 636, True), (9.5, 0.75, 900, 752, True), (12.5, 1.25, 960, 838, True)],
         pops=[(6, "+₱30 Large", 800, 330), (7, "+₱10 Iced", 800, 470), (8, "+₱35 Oat milk", 800, 610), (13.75, "₱240 to the order", 800, 300)],
         sfx=[(3.5, "click"), (6, "click-soft"), (7, "click-soft"), (8, "click-soft"), (9.75, "key-press"), (10.25, "key-press"),
              (10.75, "key-press"), (12.5, "click"), (6, "pop"), (7, "pop"), (8, "pop"), (13.75, "pop")]),
    dict(kind="app", id="a3", beats=16, ground=G["morning"], tone=LIGHT, side="left", eyebrow="8:01 AM",
         kicker="CASH IN", lines=[(2, "Change and receipt, *done* for you.")], bigword="PAID",
         shots=[(0, "04-payment.png")],
         dialogs=[(6, 10, "04-payment-done-dialog.png"), (10, 16, "04-receipt-dialog.png")],
         cams=[(0, 0, 960, 540, 1.0), (0.75, 1, 480, 380, 1.6), (4, 1, 1100, 700, 1.15), (6.25, 1, 960, 540, 1.4), (10.25, 1, 952, 520, 1.75)],
         cursor=[(1, 0, 700, 600, False), (2, 0.75, 200, 464, True), (5.5, 1.25, 1584, 974, True)],
         pops=[(6.75, "Change ₱165", 800, 640), (11, "Receipt ready", 800, 300)],
         sfx=[(2.25, "key-press"), (2.75, "key-press"), (3.25, "key-press"), (5.5, "click"), (6.75, "pop"), (11, "pop")]),
    dict(kind="app", id="a4", beats=16, ground=G["morning"], tone=LIGHT, side="left", eyebrow="ADMIN · 10:00 AM",
         kicker="NEW ITEM", lines=[(2, "Add it with its own *photo*.")], bigword="MENU",
         shots=[(0, "05-inventory.png"), (12, "05-inventory-added.png")],
         dialogs=[(3, 12, "05-product-add-dialog.png")],
         cams=[(0, 0, 960, 540, 1.0), (0.5, 1, 1500, 300, 1.4), (3.25, 1, 960, 560, 1.55), (8, 1, 1100, 800, 1.3), (12.25, 1, 960, 540, 1.0)],
         cursor=[(0.75, 0, 1200, 700, False), (2.5, 1.25, 1740, 206, True), (6, 1.5, 1304, 618, True), (11.5, 1.5, 1274, 1002, True)],
         pops=[(6.5, "Photo uploaded", 800, 520), (12.5, "Ube Latte is live", 800, 360)],
         sfx=[(2.5, "click"), (6, "click"), (6.5, "pop"), (11.5, "click"), (12.5, "pop")]),
    dict(kind="cafe", id="c2", beats=8, clock="2:00 PM", screen="06-forgot.png",
         words=[(1.5, "Uh"), (2, "oh.")], line=(3.5, "Forgot a password?")),
    dict(kind="app", id="a5", beats=16, ground=G["afternoon"], tone=AFTER, side="right", eyebrow="2:00 PM",
         kicker="NO PANIC", lines=[(2, "Staff send the admin a *ticket*."), (7, "The admin resets it.")], bigword="RESET",
         shots=[(0, "06-forgot.png"), (2, "06-forgot-sent.png"), (5, "06-accounts-ticket.png"), (9, "06-reset.png"), (13, "06-accounts-done.png")],
         cams=[(0, 0, 960, 540, 1.0), (0.5, 1, 960, 540, 1.45), (5, 0.75, 960, 540, 1.0), (6, 1, 1300, 470, 1.6),
               (9.25, 1, 960, 600, 1.4), (13.25, 1, 960, 500, 1.15)],
         cursor=[(0.5, 0, 1300, 1000, False), (1.5, 1, 1090, 786, True), (8.5, 1.5, 1708, 504, True), (12.5, 1.5, 1096, 726, True)],
         pops=[(2.5, "Ticket sent", 1420, 290), (6.5, "Accounts (1)", 1500, 640), (13.5, "PIN reset", 1450, 300)],
         sfx=[(1.5, "click"), (2.5, "pop"), (5, "whoosh-short"), (6.5, "pop"), (8.5, "click"), (10, "key-press"), (10.5, "key-press"),
              (11, "key-press"), (12.5, "click"), (13.5, "pop")]),
    dict(kind="app", id="a6", beats=16, ground=G["afternoon"], tone=AFTER, side="right", eyebrow="STAFF · MORE",
         kicker="YOUR SPACE", lines=[(2, "Picture. Password. *Theme*.")], bigword="MORE",
         shots=[(0, "07-more.png"), (3, "07-more-hover.png"), (5, "07-picture-dialog.png"), (6.5, "07-picture-set.png"),
                (9, "07-more-avatar.png"), (12, "07-more-latte.png")],
         cams=[(0, 0, 960, 540, 1.0), (0.5, 1, 560, 470, 1.55), (5.25, 1, 960, 540, 1.3), (9.25, 1, 640, 460, 1.4), (12, 0.75, 960, 540, 1.0)],
         cursor=[(0.75, 0, 700, 800, False), (2.75, 1.25, 124, 532, False), (4.5, 0.5, 128, 536, True), (8.5, 1.25, 960, 812, True)],
         floods=[(12, G["latte"])],
         pops=[(3.25, "Hover to edit", 860, 470), (6.75, "New picture", 1350, 300), (12.5, "Latte theme", 1500, 640)],
         sfx=[(4.5, "click"), (6.75, "pop"), (8.5, "click"), (12, "whoosh"), (3.25, "pop"), (12.5, "pop")]),
    dict(kind="cafe", id="c3", beats=8, clock="9:00 PM", screen="08-sales.png",
         words=[(1.5, "Last"), (2, "order"), (2.5, "out.")], line=(3, "Time to close.")),
    dict(kind="app", id="a7", beats=16, ground=G["night"], tone=NIGHT, side="left", eyebrow="9:00 PM",
         kicker="CLOSE SHIFT", lines=[(2, "Count the drawer."), (6, "Over or short, it's on the *report*.")], bigword="CLOSE",
         shots=[(0, "08-sales.png"), (3, "08-close-shift.png"), (9, "08-shift-report.png")],
         cams=[(0, 0, 960, 540, 1.0), (3.25, 1, 960, 660, 1.55), (6, 1, 1100, 760, 1.7), (9.25, 1, 960, 560, 1.6)],
         cursor=[(2, 0, 1500, 980, False), (8.5, 2, 1102, 886, True)],
         pops=[(6.5, "Over ₱20", 800, 700), (10, "Shift report", 800, 300)],
         sfx=[(3, "whoosh-short"), (4, "key-press"), (4.5, "key-press"), (5, "key-press"), (5.5, "key-press"), (6.5, "pop"), (8.5, "click"), (10, "pop")]),
    dict(kind="app", id="a8", beats=14, ground=G["night"], tone=NIGHT, side="left", eyebrow="THE NUMBERS",
         kicker="BEST SELLER", lines=[(3, "The *Spanish Latte* leads the week.")], bigword="SOLD",
         shots=[(0, "09-reports.png")],
         cams=[(0, 0, 960, 540, 1.0), (1, 1, 622, 820, 1.6), (8, 1.5, 1554, 800, 1.6)],
         highlight=(3, 46, 800, 1150, 40),
         pops=[(3.5, "107 sold", 800, 640), (9, "₱71,480 this week", 800, 300)],
         sfx=[(3, "pop"), (3.5, "pop"), (9, "pop")]),
    dict(kind="end", id="e1", beats=16),
]

# ------------------------------------------------------------------ shared helpers
def cam_state(cx, cy, z, fw=FW, fh=FH):
    s = (fw / 1920) * z
    x = min(0, max(fw - 1920 * s, fw / 2 - cx * s))
    y = min(0, max(fh - 1080 * s, fh / 2 - cy * s))
    return dict(x=round(x, 2), y=round(y, 2), scale=round(s, 5))

def cam_at(cams, beat):
    state = cam_state(*cams[0][2:])
    for start, dur, cx, cy, z in cams:
        if start <= beat:
            state = cam_state(cx, cy, z)
    return state

def words(text, cls="w"):
    out = []
    for w in text.split(" "):
        accent = "*" in w
        out.append(f'<span class="{cls}{" accent" if accent else ""}">{w.replace("*", "")}</span>')
    return " ".join(out)

def j(o):
    return json.dumps(o)

FONTS = '''@font-face { font-family: "Jakarta"; src: url("assets/fonts/PlusJakartaSans-ExtraBold.ttf"); font-weight: 800; }
    @font-face { font-family: "Jakarta"; src: url("assets/fonts/PlusJakartaSans-Bold.ttf"); font-weight: 700; }
    @font-face { font-family: "Jakarta"; src: url("assets/fonts/PlusJakartaSans-SemiBold.ttf"); font-weight: 600; }'''

def wrap(sid, css, body, tl):
    lines = "\n    ".join(tl)
    return f'''<template>
  <style>
    {FONTS}
    #root {{ position: absolute; inset: 0; overflow: hidden; font-family: "Jakarta", sans-serif; }}
{css}
  </style>
  <div id="root" data-composition-id="{sid}" data-width="1920" data-height="1080">
{body}
  </div>
  <script>
    const tl = gsap.timeline({{ paused: true }});
    {lines}
    window.__timelines["{sid}"] = tl;
  </script>
</template>
'''

# ------------------------------------------------------------------ café scene
TERM = dict(left=900, top=118, sw=856, sh=482, bezel=22)   # register on the counter, in canvas px

def cafe_html(sc, prev):
    sid, dur = sc["id"], b(sc["beats"])
    t = TERM
    scx, scy = t["left"] + t["bezel"] + t["sw"] / 2, t["top"] + t["bezel"] + t["sh"] / 2
    s_full = 1920 / t["sw"]
    through = dict(x=round(960 - scx * s_full, 2), y=round(540 - scy * s_full, 2), scale=round(s_full, 4))
    close = dict(x=round(960 - scx * 1.35, 2), y=round(540 - scy * 1.35, 2), scale=1.35)
    tl = []
    add = tl.append
    if sc.get("first"):
        add(f'tl.fromTo("#{sid}-cam", {{x: 0, y: 0, scale: 1.0}}, {{x: -60, y: -20, scale: 1.06, duration: {b(9)}, ease: "power1.inOut"}}, 0);')
        add(f'tl.fromTo("#{sid}-clock", {{scale: 1}}, {{scale: 1.06, duration: 0.12, ease: "power2.out", yoyo: true, repeat: 1}}, {b(1)});')  # frame 0 is the thumbnail: the clock is already sharp
    else:
        # arrive from the app: start close on the register, pull back on the beat
        add(f'tl.fromTo("#{sid}-cam", {close}, {{x: -40, y: -10, scale: 1.04, duration: 0.8, ease: "expo.out"}}, 0);'.replace("'", '"'))
        add(f'tl.fromTo("#{sid}-clock", {{y: 90, opacity: 0, filter: "blur(10px)"}}, {{y: 0, opacity: 1, filter: "blur(0px)", duration: 0.45, ease: "expo.out"}}, {b(0.5)});')
    for beat, _ in sc["words"]:
        pass
    add(f'tl.fromTo("#{sid}-words .w", {{opacity: 0, scale: 1.35, filter: "blur(10px)"}}, {{opacity: 1, scale: 1, filter: "blur(0px)", duration: 0.22, ease: "expo.out", stagger: {{each: {b(0.5)}}}}}, {b(sc["words"][0][0])});')
    add(f'tl.fromTo("#{sid}-line .w", {{opacity: 0, filter: "blur(6px)"}}, {{opacity: 1, filter: "blur(0px)", duration: 0.13, stagger: 0.067, ease: "power2.out"}}, {b(sc["line"][0])});')
    # zoom through the register's screen
    zt = b(sc["beats"] - 2.25)
    add(f'tl.to("#{sid}-type", {{opacity: 0, x: -80, filter: "blur(10px)", duration: 0.3, ease: "power3.in"}}, {zt - 0.1});')
    add(f'tl.to("#{sid}-term", {{rotationY: 0, rotationX: 0, duration: {b(2.25)}, ease: "power3.in"}}, {zt});')
    add(f'tl.to("#{sid}-cam", {{...{j(through)}, duration: {b(2.25)}, ease: "power3.in"}}, {zt});')
    add(f'tl.to("#{sid}-glare", {{opacity: 0, duration: 0.3}}, {zt});')
    add(f'tl.set("#{sid}-term", {{rotationY: -16, rotationX: 3, transformPerspective: 1800}}, 0);')
    css = f'''    #{sid}-cam {{ position: absolute; left: 0; top: 0; width: 1920px; height: 1080px; transform-origin: 0 0; }}
    #{sid}-photo {{ position: absolute; left: -40px; top: -20px; width: 2000px; height: 1125px; object-fit: cover; }}
    #{sid}-scrim {{ position: absolute; left: 0; top: 0; width: 1150px; height: 1080px; background: linear-gradient(90deg, rgba(20,12,8,0.82) 0%, rgba(20,12,8,0.55) 55%, rgba(20,12,8,0) 100%); }}
    #{sid}-term {{ position: absolute; left: {t["left"]}px; top: {t["top"]}px; width: {t["sw"] + 2 * t["bezel"]}px; transform-origin: 50% 100%; }}
    #{sid}-screen {{ position: relative; width: {t["sw"] + 2 * t["bezel"]}px; height: {t["sh"] + 2 * t["bezel"]}px; background: #121010; border-radius: 28px;
      box-shadow: 0 0 0 2px #2a2422, 0 40px 80px rgba(0,0,0,0.55); padding: {t["bezel"]}px; }}
    #{sid}-screen img {{ display: block; width: {t["sw"]}px; height: {t["sh"]}px; border-radius: 8px; }}
    #{sid}-glare {{ position: absolute; left: {t["bezel"]}px; top: {t["bezel"]}px; width: {t["sw"]}px; height: {t["sh"]}px; border-radius: 8px;
      background: linear-gradient(115deg, rgba(255,255,255,0.10) 0%, rgba(255,255,255,0.03) 38%, rgba(255,255,255,0) 60%); }}
    #{sid}-neck {{ width: 120px; height: 230px; margin: -2px auto 0; background: linear-gradient(90deg, #1b1716, #34302e 50%, #1b1716); }}
    #{sid}-base {{ width: 440px; height: 44px; margin: -6px auto 0; border-radius: 50%; background: radial-gradient(ellipse at 50% 40%, #3a3532, #141110 70%);
      box-shadow: 0 18px 30px rgba(0,0,0,0.6); }}
    #{sid}-type {{ position: absolute; left: 96px; top: 270px; width: 760px; color: #fdf9f4; }}
    #{sid}-clock {{ font-size: 190px; font-weight: 800; letter-spacing: -0.035em; line-height: 1; transform-origin: 0 50%; white-space: nowrap; }}
    #{sid}-words {{ margin-top: 26px; font-size: 92px; font-weight: 800; letter-spacing: -0.03em; line-height: 1.02; }}
    #{sid}-line {{ margin-top: 22px; font-size: 52px; font-weight: 700; color: #f7d9c4; }}
    #{sid}-type .w {{ display: inline-block; }}'''
    word_html = " ".join(f'<span class="w">{w}</span>' for _, w in sc["words"])
    body = f'''    <div id="{sid}-cam" data-layout-allow-overflow>
      <img id="{sid}-photo" src="assets/photos/cafe.jpg" alt="" />
      <div id="{sid}-scrim" data-layout-ignore></div>
      <div id="{sid}-term">
        <div id="{sid}-screen"><img src="assets/screens/{sc["screen"]}" alt="" /><div id="{sid}-glare"></div></div>
        <div id="{sid}-neck"></div><div id="{sid}-base"></div>
      </div>
    </div>
    <div id="{sid}-type">
      <div id="{sid}-clock">{sc["clock"]}</div>
      <div id="{sid}-words">{word_html}</div>
      <div id="{sid}-line">{words(sc["line"][1])}</div>
    </div>'''
    return wrap(sid, css, body, tl), []

# ------------------------------------------------------------------ app scene
def app_html(sc, prev, nxt):
    sid, tone, side = sc["id"], sc["tone"], sc["side"]
    dur = b(sc["beats"])
    fx = FX[side]
    tl, sfx = [], []
    add = tl.append
    prev_ground = prev.get("floods", [[0, prev.get("ground", G["dawn"])]])[-1][1] if prev.get("kind") == "app" else sc["ground"]
    add(f'tl.fromTo("#{sid}-ground", {{backgroundColor: "{prev_ground}"}}, {{backgroundColor: "{sc["ground"]}", duration: 0.4, ease: "power2.inOut"}}, 0);')
    tilt = -7 if side == "right" else 7
    add(f'tl.set("#{sid}-frame", {{transformPerspective: 2000, transformOrigin: "0 0"}}, 0);')
    if prev.get("kind") == "cafe":
        # the register's screen filled the frame: settle it into place
        full = 1920 / FW
        add(f'tl.fromTo("#{sid}-frame", {{x: {-fx}, y: {-FTOP}, scale: {round(full, 4)}, rotationY: 0, borderRadius: 0}}, {{x: 0, y: 0, scale: 1, rotationY: {tilt}, borderRadius: 22, duration: 0.7, ease: "expo.out"}}, 0);')
        add(f'tl.fromTo("#{sid}-shadow", {{opacity: 0}}, {{opacity: 1, duration: 0.5}}, 0.3);')
    else:
        add(f'tl.fromTo("#{sid}-frame", {{x: 1700, rotationY: {tilt * 2}, filter: "blur(18px)"}}, {{x: 0, rotationY: {tilt}, filter: "blur(0px)", duration: 0.5, ease: "expo.out"}}, 0);')
        sfx.append((0.02, "whoosh"))
    add(f'tl.to("#{sid}-frame", {{rotationY: {tilt * 0.35}, duration: {round(dur - 1.06, 3)}, ease: "sine.inOut"}}, 0.72);')
    # big background word, parallax with the frame
    add(f'tl.fromTo("#{sid}-big", {{x: 700, opacity: 0}}, {{x: 0, opacity: 1, duration: 0.7, ease: "expo.out"}}, 0.05);')
    # eyebrow chip, kicker slam, sentence lines
    add(f'tl.fromTo("#{sid}-eyebrow", {{opacity: 0, scale: 0.6}}, {{opacity: 1, scale: 1, duration: 0.35, ease: "back.out(2.2)"}}, {b(0.25)});')
    add(f'tl.fromTo("#{sid}-kicker .w", {{opacity: 0, scale: 1.5, filter: "blur(12px)"}}, {{opacity: 1, scale: 1, filter: "blur(0px)", duration: 0.24, ease: "expo.out", stagger: {b(0.5)}}}, {b(0.5)});')
    sfx.append((b(0.5) + 0.02, "impact-bass-1" if sc["id"] in ("a2", "a7") else None))
    for n, (beat, _) in enumerate(sc["lines"]):
        add(f'tl.fromTo("#{sid}-l{n} .w", {{opacity: 0, y: 26, filter: "blur(6px)"}}, {{opacity: 1, y: 0, filter: "blur(0px)", duration: 0.2, stagger: 0.06, ease: "expo.out"}}, {b(beat)});')
    # leave: whip out to the left (or hold for the end card / café cut)
    out = dur - 0.32
    add(f'tl.to("#{sid}-frame", {{x: -1900, rotationY: {-tilt * 2}, filter: "blur(18px)", duration: 0.32, ease: "power3.in"}}, {out});')
    add(f'tl.to("#{sid}-cap", {{x: -500, opacity: 0, filter: "blur(10px)", duration: 0.3, ease: "power3.in"}}, {out});')
    add(f'tl.to("#{sid}-big", {{x: -900, opacity: 0, duration: 0.32, ease: "power3.in"}}, {out});')
    add(f'tl.to("#{sid}-pops", {{opacity: 0, duration: 0.2}}, {out});')
    # screens: quick blur swaps on the beat
    for n, (beat, _) in enumerate(sc["shots"]):
        if n == 0:
            add(f'tl.set("#{sid}-shot0", {{opacity: 1}}, 0);')
        else:
            add(f'tl.fromTo("#{sid}-shot{n}", {{opacity: 0}}, {{opacity: 1, duration: 0.14, ease: "power2.out"}}, {b(beat)});')
            add(f'tl.to("#{sid}-shot{n-1}", {{opacity: 0, duration: 0.14}}, {b(beat) + 0.04});')
    # dialogs over the app's own dim layer
    dialogs = sc.get("dialogs", [])
    runs = []
    for d_in, d_out, _ in dialogs:
        if runs and runs[-1][1] == d_in:
            runs[-1][1] = d_out
        else:
            runs.append([d_in, d_out])
    for k, (d_in, d_out) in enumerate(runs):
        add(f'tl.fromTo("#{sid}-dim", {{opacity: 0}}, {{opacity: 1, duration: 0.16}}, {b(d_in)});' if k == 0 else f'tl.to("#{sid}-dim", {{opacity: 1, duration: 0.16}}, {b(d_in)});')
        if d_out < sc["beats"]:
            add(f'tl.to("#{sid}-dim", {{opacity: 0, duration: 0.14}}, {b(d_out)});')
    for n, (d_in, d_out, _) in enumerate(dialogs):
        chained = n > 0 and dialogs[n - 1][1] == d_in
        if chained:
            add(f'tl.fromTo("#{sid}-dlg{n}", {{opacity: 0, scale: 1.04}}, {{opacity: 1, scale: 1, duration: 0.2, ease: "expo.out"}}, {b(d_in)});')
        else:
            add(f'tl.fromTo("#{sid}-dlg{n}", {{opacity: 0, scale: 0.86, y: 40}}, {{opacity: 1, scale: 1, y: 0, duration: 0.4, ease: "back.out(1.6)"}}, {b(d_in)});')
            sfx.append((b(d_in), "whoosh-short"))
        if d_out < sc["beats"]:
            add(f'tl.to("#{sid}-dlg{n}", {{opacity: 0, scale: 0.94, duration: 0.14, ease: "power3.in"}}, {b(d_out)});')
    # camera punches
    add(f'tl.set("#{sid}-cam", {j(cam_state(*sc["cams"][0][2:]))}, 0);')
    for start, dur_b, cx, cy, z in sc["cams"][1:]:
        add(f'tl.to("#{sid}-cam", {{...{j(cam_state(cx, cy, z))}, duration: {b(dur_b)}, ease: "power3.inOut"}}, {b(start)});')
    if sc.get("highlight"):
        beat, hx, hy, hw, hh = sc["highlight"]
        add(f'tl.fromTo("#{sid}-hl", {{scaleX: 0, opacity: 1}}, {{scaleX: 1, duration: 0.4, ease: "expo.out"}}, {b(beat)});')
    for t_f, col in sc.get("floods", []):
        add(f'tl.to("#{sid}-ground", {{backgroundColor: "{col}", duration: 0.35, ease: "power2.inOut"}}, {b(t_f)});')
    # cursor
    for n, (beat, dur_b, sx, sy, click) in enumerate(sc.get("cursor", [])):
        st = cam_at(sc["cams"], beat)
        px, py = round(sx * st["scale"] + st["x"], 1), round(sy * st["scale"] + st["y"], 1)
        if n == 0:
            add(f'tl.set("#{sid}-cursor", {{x: {px}, y: {py}}}, 0);')
            add(f'tl.fromTo("#{sid}-cursor", {{opacity: 0}}, {{opacity: 1, duration: 0.2}}, {b(beat)});')
        else:
            add(f'tl.to("#{sid}-cursor", {{x: {px}, y: {py}, duration: {b(dur_b)}, ease: "power3.inOut"}}, {round(b(beat) - b(dur_b), 3)});')
        if click:
            add(f'tl.to("#{sid}-cursor-art", {{scale: 0.78, duration: 0.05, ease: "power2.in"}}, {b(beat)});')
            add(f'tl.to("#{sid}-cursor-art", {{scale: 1, duration: 0.14, ease: "back.out(3)"}}, {b(beat) + 0.05});')
    if sc.get("cursor"):
        add(f'tl.to("#{sid}-cursor", {{opacity: 0, duration: 0.15}}, {out - 0.1});')
    # pop badges
    for n, (beat, text, px, py) in enumerate(sc.get("pops", [])):
        add(f'tl.fromTo("#{sid}-pop{n}", {{opacity: 0, scale: 0.3, rotation: -8}}, {{opacity: 1, scale: 1, rotation: -3, duration: 0.42, ease: "back.out(2.6)"}}, {b(beat)});')
        if n + 1 < len(sc["pops"]):  # each badge clears after 4 beats; the scene's last one leaves with the frame
            add(f'tl.to("#{sid}-pop{n}", {{opacity: 0, scale: 0.8, duration: 0.15, ease: "power3.in"}}, {b(beat + 4)});')
    for beat, name in sc.get("sfx", []):
        sfx.append((b(beat), name))

    # markup
    shots = "\n".join(f'          <img id="{sid}-shot{n}" class="shot" src="assets/screens/{f}" alt="" />' for n, (_, f) in enumerate(sc["shots"]))
    dl = ""
    for n, (_, _, f) in enumerate(dialogs):
        w, h = size(f)
        dl += f'\n          <img id="{sid}-dlg{n}" class="dlg" src="assets/screens/{f}" alt="" style="left:{(1920 - w) // 2}px; top:{(1080 - h) // 2}px; width:{w}px; height:{h}px;" />'
    hl = ""
    if sc.get("highlight"):
        _, hx, hy, hw, hh = sc["highlight"]
        hl = f'\n          <div id="{sid}-hl" class="hl" style="left:{hx}px; top:{hy}px; width:{hw}px; height:{hh}px;"></div>'
    cursor = ""
    if sc.get("cursor"):
        cursor = f'\n        <div id="{sid}-cursor" class="cursor"><svg id="{sid}-cursor-art" class="cursor-art" viewBox="0 0 24 24" width="44" height="44"><path d="M3 2 L3 19 L7.5 14.8 L10.6 21.6 L13.6 20.3 L10.6 13.6 L16.8 13.6 Z" fill="#ffffff" stroke="#1e120c" stroke-width="1.6" stroke-linejoin="round"/></svg></div>'
    pops = "\n".join(f'      <div id="{sid}-pop{n}" class="pop" style="left:{px}px; top:{py}px;">{text}</div>' for n, (_, text, px, py) in enumerate(sc.get("pops", [])))
    lines = "\n".join(f'        <p id="{sid}-l{n}" class="line">{words(text)}</p>' for n, (_, text) in enumerate(sc["lines"]))
    kicker = " ".join(f'<span class="w">{w}</span>' for w in sc["kicker"].split(" "))
    css = f'''    #{sid}-ground {{ position: absolute; inset: 0; background: {sc["ground"]}; }}
    #{sid}-big {{ position: absolute; left: {40 if side == "right" else 560}px; top: 690px; font-size: 400px; font-weight: 800; letter-spacing: -0.05em;
      line-height: 1; color: {tone["soft"]}; white-space: nowrap; }}
    #{sid}-shadow {{ position: absolute; left: {fx + 40}px; top: {FTOP + FH - 10}px; width: {FW - 80}px; height: 60px; border-radius: 50%;
      background: radial-gradient(ellipse at 50% 50%, rgba(20,12,8,0.35), rgba(20,12,8,0) 70%); }}
    #{sid}-frame {{ position: absolute; left: {fx}px; top: {FTOP}px; width: {FW}px; height: {FH}px; border-radius: 22px; overflow: hidden;
      box-shadow: 0 34px 70px rgba(20, 12, 8, 0.42); background: #1e120c; }}
    #{sid}-cam {{ position: absolute; left: 0; top: 0; width: 1920px; height: 1080px; transform-origin: 0 0; }}
    #{sid}-frame .shot {{ position: absolute; left: 0; top: 0; width: 1920px; height: 1080px; opacity: 0; }}
    #{sid}-dim {{ position: absolute; inset: 0; background: rgba(10, 6, 4, 0.7); opacity: 0; }}
    #{sid}-frame .dlg {{ position: absolute; opacity: 0; transform-origin: 50% 50%; }}
    #{sid}-frame .hl {{ position: absolute; border: 5px solid {tone["accent"]}; border-radius: 12px; transform-origin: 0 50%; opacity: 0; }}
    #{sid}-frame .cursor {{ position: absolute; left: 0; top: 0; opacity: 0; }}
    #{sid}-frame .cursor-art {{ display: block; transform-origin: 3px 2px; filter: drop-shadow(0 3px 5px rgba(0,0,0,0.4)); }}
    #{sid}-cap {{ position: absolute; left: {CX[side]}px; top: 236px; width: 540px; color: {tone["ink"]}; }}
    #{sid}-eyebrow {{ display: inline-block; padding: 10px 20px; border-radius: 999px; background: {tone["chip"]}; color: {tone["chipText"]};
      font-size: 28px; font-weight: 700; letter-spacing: 0.04em; transform-origin: 0 50%; }}
    #{sid}-kicker {{ margin-top: 24px; font-size: 96px; font-weight: 800; letter-spacing: -0.04em; line-height: 0.95; }}
    #{sid}-kicker .w {{ display: inline-block; transform-origin: 0 60%; }}
    #{sid}-lines {{ margin-top: 26px; }}
    #{sid}-cap .line {{ font-size: 50px; font-weight: 800; letter-spacing: -0.02em; line-height: 1.08; margin-bottom: 18px; }}
    #{sid}-cap .line .w {{ display: inline-block; opacity: 0; }}
    #{sid}-cap .accent {{ color: {tone["accent"]}; }}
    #{sid}-pops .pop {{ position: absolute; padding: 14px 26px; border-radius: 18px; background: #fdf9f4; color: #1e120c; font-size: 34px; font-weight: 800;
      letter-spacing: -0.01em; white-space: nowrap; box-shadow: 0 14px 30px rgba(20,12,8,0.35); border: 3px solid #1e120c; opacity: 0; transform-origin: 50% 50%; }}'''
    body = f'''    <div id="{sid}-ground"></div>
    <div id="{sid}-big" data-layout-ignore>{sc["bigword"]}</div>
    <div id="{sid}-shadow"></div>
    <div id="{sid}-cap">
      <div id="{sid}-eyebrow">{sc["eyebrow"]}</div>
      <div id="{sid}-kicker">{kicker}</div>
      <div id="{sid}-lines">
{lines}
      </div>
    </div>
    <div id="{sid}-frame" data-layout-allow-overflow>
      <div id="{sid}-cam">
{shots}
          <div id="{sid}-dim"></div>{dl}{hl}
      </div>{cursor}
    </div>
    <div id="{sid}-pops" data-layout-allow-overlap>
{pops}
    </div>'''
    return wrap(sid, css, body, tl), [s for s in sfx if s[1]]

# ------------------------------------------------------------------ end card
def end_html(sc, prev):
    sid = sc["id"]
    tl = [
        f'tl.fromTo("#{sid}-ground", {{backgroundColor: "{prev["ground"]}"}}, {{backgroundColor: "#1e120c", duration: 0.3}}, 0);',
        f'tl.fromTo("#{sid}-logo", {{scale: 2.2, opacity: 0, filter: "blur(16px)", rotation: -6}}, {{scale: 1, opacity: 1, filter: "blur(0px)", rotation: 0, duration: 0.5, ease: "expo.out"}}, {b(2)});',
        f'tl.fromTo("#{sid}-tag .w", {{opacity: 0, scale: 1.4, filter: "blur(10px)"}}, {{opacity: 1, scale: 1, filter: "blur(0px)", duration: 0.22, ease: "expo.out", stagger: {b(0.5)}}}, {b(4)});',
        f'tl.fromTo("#{sid}-sub .w", {{opacity: 0, filter: "blur(6px)"}}, {{opacity: 1, filter: "blur(0px)", duration: 0.13, stagger: 0.05, ease: "power2.out"}}, {b(8)});',
        f'tl.fromTo("#{sid}-credit", {{opacity: 0}}, {{opacity: 1, duration: 0.4}}, {b(5)});',
        f'tl.fromTo("#{sid}-bar", {{scaleX: 0}}, {{scaleX: 1, duration: 0.5, ease: "expo.out"}}, {b(2)});',
    ]
    css = f'''    #{sid}-ground {{ position: absolute; inset: 0; background: #1e120c; }}
    #{sid}-card {{ position: absolute; inset: 0; display: flex; flex-direction: column; align-items: center; justify-content: center; color: #fdf9f4; }}
    #{sid}-logo {{ width: 900px; height: auto; background: #ffffff; border-radius: 34px; padding: 18px 50px; box-shadow: 0 30px 70px rgba(0,0,0,0.5); }}
    #{sid}-bar {{ width: 900px; height: 10px; margin-top: 26px; border-radius: 10px; background: #f7d9c4; transform-origin: 0 50%; }}
    #{sid}-tag {{ margin-top: 46px; font-size: 76px; font-weight: 800; letter-spacing: -0.03em; }}
    #{sid}-tag .w {{ display: inline-block; }}
    #{sid}-tag .accent {{ color: #f7d9c4; }}
    #{sid}-sub {{ margin-top: 18px; font-size: 34px; font-weight: 600; color: rgba(253, 249, 244, 0.7); }}
    #{sid}-sub .w {{ display: inline-block; }}
    #{sid}-credit {{ position: absolute; left: 0; right: 0; bottom: 70px; text-align: center; font-size: 28px; font-weight: 600; color: rgba(253, 249, 244, 0.55); }}'''
    body = f'''    <div id="{sid}-ground"></div>
    <div id="{sid}-card">
      <img id="{sid}-logo" src="assets/logo.png" alt="CaPera logo" />
      <div id="{sid}-bar"></div>
      <div id="{sid}-tag">{words("Runs your café. *Offline.*")}</div>
      <div id="{sid}-sub">{words("Staff app · Admin app · everything saved on your own computer")}</div>
    </div>
    <div id="{sid}-credit">Music: “Red Moonlight (Radio Edit)” by Pokki DJ, CC BY 3.0 (Jamendo) · Photos: Unsplash and Wikimedia Commons, CC0 / public domain</div>'''
    sfx = [(b(2), "impact-bass-2"), (b(2) - SFX_PEAK["riser"] + 0.9 + SFX_PEAK["riser"] - 0.9, None)]
    return wrap(sid, css, body, tl), [(b(2), "impact-bass-1"), (b(4), "pop"), (b(5), "pop")]

# ------------------------------------------------------------------ write everything
(HERE / "compositions").mkdir(exist_ok=True)
for old in (HERE / "compositions").glob("*.html"):
    old.unlink()
hosts, audio, t = [], [], 0.0
for i, sc in enumerate(SCENES):
    prev = SCENES[i - 1] if i else {}
    nxt = SCENES[i + 1] if i + 1 < len(SCENES) else {}
    if sc["kind"] == "cafe":
        html, sfx = cafe_html(sc, prev)
        sfx = [(b(sc["beats"] - 2.25) + 0.25, "whoosh-cinematic")]
    elif sc["kind"] == "app":
        html, sfx = app_html(sc, prev, nxt)
    else:
        html, sfx = end_html(sc, prev)
    (HERE / "compositions" / f'{sc["id"]}.html').write_text(html)
    dur = b(sc["beats"])
    hosts.append((sc["id"], round(t, 3), dur))
    for k, (st, name) in enumerate(sfx):
        audio.append((f'{sc["id"]}-sfx{k}', name, round(t + st, 3)))
    t += dur
total = round(t, 3)
# the drop: an impact on beat 12 where the first zoom-through lands; the riser rides into the end card's logo
audio.append(("drop-impact", "impact-bass-1", b(12)))
end_start = [h for h in hosts if h[0] == "e1"][0][1]
audio.append(("end-riser", "riser", round(end_start + b(2) - SFX_PEAK["riser"], 3)))

VOL = {"click": 0.5, "click-soft": 0.45, "pop": 0.42, "whoosh": 0.32, "whoosh-short": 0.3, "key-press": 0.3,
       "impact-bass-1": 0.6, "impact-bass-2": 0.5, "whoosh-cinematic": 0.38, "riser": 0.3}
host_html = "\n".join(
    f'      <div id="{sid}" data-composition-id="{sid}" data-composition-src="compositions/{sid}.html" data-start="{st}" data-duration="{d}" data-track-index="1" data-track-kind="graphics" data-width="1920" data-height="1080"></div>'
    for sid, st, d in hosts)
audio_lines = []
for n, (aid, name, st) in enumerate(audio):
    start = round(max(0, st - SFX_PEAK[name] + 1 / 30), 3)
    audio_lines.append(f'      <audio id="{aid}" class="clip" src="assets/sfx/{name}.mp3" data-start="{start}" data-duration="{SFX_LEN[name]}" data-volume="{VOL[name]}" data-track-index="{3 + n}"></audio>')
music = f'      <audio id="music" class="clip" src="assets/music.mp3" data-start="0" data-media-start="{MUSIC_START}" data-duration="{total}" data-volume="0.5" data-fade-out="1.5" data-track-index="2"></audio>'
(HERE / "index.html").write_text(f'''<!doctype html>
<html lang="en">
  <head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=1920, height=1080" />
    <script src="https://cdn.jsdelivr.net/npm/gsap@3.15.0/dist/gsap.min.js"></script>
    <style>
      * {{ margin: 0; padding: 0; box-sizing: border-box; }}
      html, body {{ margin: 0; width: 1920px; height: 1080px; overflow: hidden; background: #1e120c; }}
      #root {{ position: relative; width: 100%; height: 100%; }}
    </style>
  </head>
  <body>
    <div id="root" data-composition-id="main" data-start="0" data-duration="{total}" data-width="1920" data-height="1080">
{host_html}
{music}
{chr(10).join(audio_lines)}
    </div>
    <script>
      const tl = gsap.timeline({{ paused: true }});
      window.__timelines["main"] = tl;
    </script>
  </body>
</html>
''')
(HERE / "grades.json").write_text(json.dumps(GRADES, indent=2))
print(f"wrote {len(hosts)} scenes, {len(audio)} sounds, {total} s")
