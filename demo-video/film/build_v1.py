"""Writes index.html and compositions/sNN.html from the scene table below (run once; the HTML is then the source to edit).

Coordinates are in the captured screens' own pixels (1920 x 1080). The screen frame shows them at 1160 x 652.
"""
import json, struct
from pathlib import Path

HERE = Path(__file__).parent
SCREENS = HERE / "assets" / "screens"
FW, FH = 1160, 652          # frame size on the canvas
S0 = FW / 1920              # screen -> frame scale at zoom 1
FRAME_TOP = 214
SIDE_X = {"right": 700, "left": 60}
CAP_X = {"right": 96, "left": 1284}

def size(png):
    d = (SCREENS / png).read_bytes()[:24]
    return struct.unpack(">II", d[16:24])

# ---------------------------------------------------------------- scene table
LIGHT = dict(ink="#2a1a12", accent="#9a5f3a", muted="rgba(42,26,18,0.6)")
AFTERNOON = dict(ink="#2a1a12", accent="#5a3422", muted="rgba(42,26,18,0.6)")
NIGHT = dict(ink="#fdf9f4", accent="#f7d9c4", muted="rgba(253,249,244,0.6)")
G = dict(dawn="#efe4d8", morning="#f7d9c4", afternoon="#e8b996", latte="#fbf6f0", night="#1e120c")

SCENES = [
    dict(id="s01", dur=7, ground=G["dawn"], tone=LIGHT, side="right", clock="6:30 AM",
         lines=[(0.5, "Before the first customer,"), (2.2, "the café opens *CaPera* POS.")],
         shots=[(0, "01-login.png")],
         cams=[(0, 0, 960, 540, 1.0), (3.4, 1.0, 960, 560, 1.55)],
         cursor=[(2.2, 0, 1500, 980, False), (4.6, 1.0, 960, 728, True)],
         sfx=[(4.6, "click", 0.55)]),
    dict(id="s02", dur=9, ground=G["dawn"], tone=LIGHT, side="right", clock="6:30 AM",
         lines=[(0.4, "Name, logo and *theme*, in one setup."), (5.4, "Staff run the counter. Admins run the business.")],
         shots=[(0, "02-setup-business.png"), (2.9, "02-setup-theme.png"), (5.3, "02-setup-accounts.png")],
         cams=[(0, 0, 960, 540, 1.0), (3.1, 0.8, 1162, 380, 1.5), (5.4, 0.8, 1164, 520, 1.45)],
         cursor=[(0, 0, 960, 560, False), (2.5, 1.0, 1772, 962, True), (4.9, 1.0, 1772, 962, True)],
         sfx=[(2.5, "click", 0.55), (4.9, "click", 0.55)]),
    dict(id="s03", dur=10, ground=G["morning"], tone=LIGHT, side="left", clock="8:00 AM",
         lines=[(0.6, "Large, iced, with *oat milk*."), (3.6, "Tap the drink. Pick options. Add a note.")],
         shots=[(0, "03-pos-menu.png"), (6.6, "03-pos-order.png")],
         dialogs=[(2.2, 6.6, "03-pos-options-dialog.png")],
         cams=[(0, 0, 960, 540, 1.0), (0.6, 0.9, 600, 520, 1.35), (2.4, 0.8, 900, 600, 1.55), (6.8, 0.9, 1600, 520, 1.5)],
         cursor=[(0.6, 0, 900, 900, False), (1.9, 1.0, 180, 470, True), (3.5, 0.6, 846, 408, True), (4.2, 0.5, 798, 522, True),
                 (4.9, 0.5, 980, 636, True), (5.6, 0.5, 900, 752, True), (6.4, 0.6, 960, 838, True)],
         sfx=[(1.9, "click", 0.55), (3.5, "click-soft", 0.5), (4.2, "click-soft", 0.5), (4.9, "click-soft", 0.5),
              (5.75, "key-press", 0.35), (5.95, "key-press", 0.3), (6.4, "click", 0.55), (6.65, "pop", 0.45)]),
    dict(id="s04", dur=7, ground=G["morning"], tone=LIGHT, side="left", clock="8:00 AM",
         lines=[(0.4, "Cash in. The *change* and receipt are worked out.")],
         shots=[(0, "04-payment.png")],
         dialogs=[(3.2, 4.6, "04-payment-done-dialog.png"), (4.6, 7.0, "04-receipt-dialog.png")],
         cams=[(0, 0, 1600, 540, 1.5), (0.4, 0.8, 480, 380, 1.6), (2.2, 0.8, 1100, 700, 1.15), (3.4, 0.6, 960, 540, 1.35), (4.8, 0.8, 952, 520, 1.7)],
         cursor=[(0.4, 0, 700, 600, False), (1.0, 0.5, 200, 464, True), (2.9, 1.0, 1584, 974, True)],
         sfx=[(1.25, "key-press", 0.35), (1.45, "key-press", 0.3), (1.65, "key-press", 0.35), (2.9, "click", 0.55), (3.25, "pop", 0.45), (4.65, "whoosh-short", 0.3)]),
    dict(id="s05", dur=8, ground=G["morning"], tone=LIGHT, side="left", clock="8:00 AM",
         lines=[(0.4, "New on the menu?"), (2.4, "Admins add it with its own *photo*.")],
         shots=[(0, "05-inventory.png"), (5.8, "05-inventory-added.png")],
         dialogs=[(1.6, 5.8, "05-product-add-dialog.png")],
         cams=[(0, 0, 960, 540, 1.0), (0.3, 0.8, 1500, 300, 1.4), (2.0, 0.8, 960, 560, 1.55), (4.4, 0.7, 1100, 800, 1.3), (6.0, 0.8, 960, 540, 1.0)],
         cursor=[(0.2, 0, 1200, 700, False), (1.2, 0.8, 1740, 206, True), (3.2, 0.9, 1304, 618, True), (5.4, 0.8, 1274, 1002, True)],
         sfx=[(1.2, "click", 0.55), (1.65, "pop", 0.4), (3.2, "click", 0.55), (3.45, "pop", 0.45), (5.4, "click", 0.55)]),
    dict(id="s06", dur=11, ground=G["afternoon"], tone=AFTERNOON, side="right", clock="2:00 PM",
         lines=[(0.6, "Forgot a password? Send the admin a *ticket*."), (5.2, "The admin resets it from Accounts.")],
         shots=[(0, "01-login.png"), (4.6, "06-accounts-ticket.png"), (9.4, "06-accounts-done.png")],
         dialogs=[(1.4, 3.2, "06-forgot-dialog.png"), (3.2, 4.6, "06-forgot-sent-dialog.png"), (7.2, 9.4, "06-reset-dialog.png")],
         cams=[(0, 0, 960, 600, 1.3), (1.6, 0.7, 960, 560, 1.5), (4.6, 0.6, 960, 540, 1.0), (5.8, 0.9, 1300, 470, 1.6), (7.4, 0.7, 960, 600, 1.4), (9.5, 0.7, 960, 500, 1.15)],
         cursor=[(0.4, 0, 1300, 1000, False), (1.1, 0.7, 960, 820, True), (2.9, 0.8, 1090, 786, True), (5.3, 0.6, 1154, 1020, False),
                 (6.9, 0.9, 1708, 504, True), (9.1, 0.8, 1096, 726, True)],
         sfx=[(1.1, "click", 0.55), (1.45, "pop", 0.4), (2.9, "click", 0.55), (3.25, "pop", 0.45), (4.6, "whoosh", 0.35),
              (6.9, "click", 0.55), (7.25, "pop", 0.4), (7.8, "key-press", 0.3), (8.0, "key-press", 0.3), (8.2, "key-press", 0.3), (8.4, "key-press", 0.3), (9.1, "click", 0.55)]),
    dict(id="s07", dur=9, ground=G["afternoon"], tone=AFTERNOON, side="right", clock="2:00 PM",
         lines=[(0.4, "Staff get their own space:"), (2.4, "a picture, a password, a *theme*.")],
         shots=[(0, "07-more.png"), (1.8, "07-more-hover.png"), (4.8, "07-more-avatar.png"), (6.2, "07-more-latte.png")],
         dialogs=[(2.6, 3.6, "07-picture-dialog-dialog.png"), (3.6, 4.8, "07-picture-set-dialog.png")],
         cams=[(0, 0, 960, 540, 1.0), (0.3, 0.8, 560, 470, 1.55), (2.8, 0.6, 960, 540, 1.3), (5.0, 0.7, 640, 460, 1.4), (6.2, 0.8, 960, 540, 1.0)],
         cursor=[(0.6, 0, 700, 800, False), (1.5, 0.8, 124, 532, False), (2.3, 0.2, 128, 536, True), (4.4, 0.8, 960, 812, True)],
         floods=[(6.2, G["latte"])],
         sfx=[(2.3, "click", 0.55), (2.65, "pop", 0.4), (3.6, "pop", 0.5), (4.4, "click", 0.55), (6.2, "whoosh", 0.4)]),
    dict(id="s08", dur=8.5, ground=G["night"], tone=NIGHT, side="left", clock="9:00 PM",
         lines=[(0.7, "Close the shift. Count the drawer."), (3.6, "Over or short, it's on the *report*.")],
         shots=[(0, "08-sales.png")],
         dialogs=[(1.4, 4.6, "08-close-shift-dialog.png"), (4.6, 8.5, "08-shift-report-dialog.png")],
         cams=[(0, 0, 960, 540, 1.0), (1.6, 0.8, 960, 660, 1.55), (3.0, 0.6, 1100, 760, 1.7), (4.8, 0.8, 960, 560, 1.6)],
         cursor=[(2.0, 0, 1500, 980, False), (4.2, 0.9, 1102, 886, True)],
         sfx=[(1.45, "pop", 0.4), (2.3, "key-press", 0.3), (2.5, "key-press", 0.3), (2.7, "key-press", 0.3), (2.9, "key-press", 0.3),
              (4.2, "click", 0.55), (4.65, "whoosh-short", 0.3)]),
    dict(id="s09", dur=7.5, ground=G["night"], tone=NIGHT, side="left", clock="9:00 PM",
         lines=[(0.4, "The owner sees what sold, item by item."), (2.8, "The *Spanish Latte* leads the week.")],
         shots=[(0, "09-reports.png")],
         cams=[(0, 0, 960, 540, 1.0), (1.0, 0.9, 622, 820, 1.6), (4.6, 1.0, 1554, 800, 1.6)],
         highlight=(2.6, 46, 800, 1150, 40),
         cursor=[],
         sfx=[(2.65, "pop", 0.45)]),
]
END = dict(id="s10", dur=7.5, ground=G["night"])

# ---------------------------------------------------------------- helpers
def cam_state(cx, cy, z):
    s = S0 * z
    x = min(0, max(FW - 1920 * s, FW / 2 - cx * s))
    y = min(0, max(FH - 1080 * s, FH / 2 - cy * s))
    return dict(x=round(x, 2), y=round(y, 2), scale=round(s, 5))

def cam_at(cams, t):
    """Camera state once every move that has started by t has landed."""
    state = cam_state(*cams[0][2:])
    for start, dur, cx, cy, z in cams:
        if start <= t:
            state = cam_state(cx, cy, z)
    return state

def words(text, tone, cls):
    out = []
    for w in text.split(" "):
        accent = w.startswith("*") or w.endswith("*") or w.endswith("*,") or w.endswith("*.")
        clean = w.replace("*", "")
        out.append(f'<span class="{cls}{" accent" if accent else ""}">{clean}</span>')
    return " ".join(out)

def js(o):
    return json.dumps(o)

# ---------------------------------------------------------------- scene writer
def scene_html(i, sc, prev):
    sid, tone = sc["id"], sc["tone"]
    side, prev_side = sc["side"], prev["side"] if prev else sc["side"]
    prev_ground = prev["ground"] if prev else sc["ground"]
    if prev and prev.get("floods"):
        prev_ground = prev["floods"][-1][1]
    prev_clock = prev["clock"] if prev else sc["clock"]
    tl = []
    add = tl.append

    # ground flood and frame carry
    add(f'tl.fromTo("#{sid}-ground", {{backgroundColor: "{prev_ground}"}}, {{backgroundColor: "{sc["ground"]}", duration: 0.6, ease: "power2.inOut"}}, 0);')
    for t, col in sc.get("floods", []):
        add(f'tl.to("#{sid}-ground", {{backgroundColor: "{col}", duration: 0.5, ease: "power2.inOut"}}, {t});')
        add(f'tl.to("#{sid}-cap", {{color: "#2a1a12", duration: 0.5, ease: "power2.inOut"}}, {t});')
    if sc.get("frame_in"):
        add(f'tl.fromTo("#{sid}-frame", {{y: 90, opacity: 0, filter: "blur(10px)"}}, {{y: 0, opacity: 1, filter: "blur(0px)", duration: 0.9, ease: "expo.out"}}, 0.25);')
    elif prev_side != side:
        add(f'tl.fromTo("#{sid}-frame", {{x: {SIDE_X[prev_side] - SIDE_X[side]}}}, {{x: 0, duration: 0.75, ease: "power2.inOut"}}, 0);')
        add(f'tl.fromTo("#{sid}-cap", {{opacity: 0}}, {{opacity: 1, duration: 0.3, ease: "power2.out"}}, 0.45);')

    # clock: rolls when the time of day changes
    if prev_clock != sc["clock"]:
        add(f'tl.fromTo("#{sid}-clock-old", {{y: 0, opacity: 1, filter: "blur(0px)"}}, {{y: -70, opacity: 0, filter: "blur(8px)", duration: 0.3, ease: "power3.in"}}, 0.15);')
        add(f'tl.fromTo("#{sid}-clock-new", {{y: 70, opacity: 0, filter: "blur(8px)"}}, {{y: 0, opacity: 1, filter: "blur(0px)", duration: 0.45, ease: "expo.out"}}, 0.4);')
    else:
        add(f'tl.set("#{sid}-clock-old", {{opacity: 0}}, 0);')
        add(f'tl.set("#{sid}-clock-new", {{opacity: 1}}, 0);')

    # caption lines, word by word; out together just before the cut
    for n, (t, _) in enumerate(sc["lines"]):
        add(f'tl.fromTo("#{sid}-l{n} .w", {{opacity: 0, filter: "blur(6px)"}}, {{opacity: 1, filter: "blur(0px)", duration: 0.13, stagger: 0.067, ease: "power2.out"}}, {t});')
    add(f'tl.to("#{sid}-lines", {{opacity: 0, filter: "blur(8px)", duration: 0.2, ease: "power3.in"}}, {sc["dur"] - 0.3});')

    # screens: blur swap on one stage
    for n, (t, _) in enumerate(sc["shots"]):
        if n == 0:
            add(f'tl.set("#{sid}-shot0", {{opacity: 1}}, 0);')
        else:
            add(f'tl.fromTo("#{sid}-shot{n}", {{opacity: 0}}, {{opacity: 1, duration: 0.22, ease: "power2.out"}}, {t});')
            add(f'tl.to("#{sid}-shot{n-1}", {{opacity: 0, duration: 0.22}}, {t + 0.05});')

    # dialogs over a dim layer, the way the app draws them
    dialogs = sc.get("dialogs", [])
    if dialogs:
        runs = []
        for t_in, t_out, _ in dialogs:
            if runs and abs(runs[-1][1] - t_in) < 0.01:
                runs[-1][1] = t_out
            else:
                runs.append([t_in, t_out])
        for k, (dim_in, dim_out) in enumerate(runs):
            if k == 0:
                add(f'tl.fromTo("#{sid}-dim", {{opacity: 0}}, {{opacity: 1, duration: 0.2, ease: "power2.out"}}, {dim_in});')
            else:
                add(f'tl.to("#{sid}-dim", {{opacity: 1, duration: 0.2, ease: "power2.out"}}, {dim_in});')
            if dim_out < sc["dur"]:
                add(f'tl.to("#{sid}-dim", {{opacity: 0, duration: 0.18, ease: "power2.in"}}, {dim_out});')
        for n, (t_in, t_out, _) in enumerate(dialogs):
            chained = n > 0 and abs(dialogs[n - 1][1] - t_in) < 0.01
            if chained:
                add(f'tl.fromTo("#{sid}-dlg{n}", {{opacity: 0}}, {{opacity: 1, duration: 0.2, ease: "power2.out"}}, {t_in});')
            else:
                add(f'tl.fromTo("#{sid}-dlg{n}", {{opacity: 0, scale: 0.95, y: 18}}, {{opacity: 1, scale: 1, y: 0, duration: 0.32, ease: "expo.out"}}, {t_in});')
            if t_out < sc["dur"]:
                follows = n + 1 < len(dialogs) and abs(dialogs[n + 1][0] - t_out) < 0.01
                add(f'tl.to("#{sid}-dlg{n}", {{opacity: 0, {"" if follows else "scale: 0.97, "}duration: 0.16, ease: "power3.in"}}, {t_out + (0.04 if follows else 0)});')

    # camera
    first = cam_state(*sc["cams"][0][2:])
    add(f'tl.set("#{sid}-cam", {js(first)}, 0);')
    for start, dur, cx, cy, z in sc["cams"][1:]:
        st = cam_state(cx, cy, z)
        add(f'tl.to("#{sid}-cam", {{...{js(st)}, duration: {dur}, ease: "power2.inOut"}}, {start});')

    # report highlight bar
    if sc.get("highlight"):
        t, hx, hy, hw, hh = sc["highlight"]
        add(f'tl.fromTo("#{sid}-hl", {{scaleX: 0, opacity: 1}}, {{scaleX: 1, duration: 0.45, ease: "expo.out"}}, {t});')

    # cursor: positions are computed from where the camera is when it arrives
    for n, (t, dur, sx, sy, click) in enumerate(sc.get("cursor", [])):
        st = cam_at(sc["cams"], t)
        fx, fy = round(sx * st["scale"] + st["x"], 1), round(sy * st["scale"] + st["y"], 1)
        if n == 0:
            add(f'tl.set("#{sid}-cursor", {{x: {fx}, y: {fy}}}, 0);')
            add(f'tl.fromTo("#{sid}-cursor", {{opacity: 0}}, {{opacity: 1, duration: 0.25}}, {t});')
        else:
            add(f'tl.to("#{sid}-cursor", {{x: {fx}, y: {fy}, duration: {dur}, ease: "power2.inOut"}}, {round(t - dur, 3)});')
        if click:
            add(f'tl.to("#{sid}-cursor-art", {{scale: 0.82, duration: 0.06, ease: "power2.in"}}, {t});')
            add(f'tl.to("#{sid}-cursor-art", {{scale: 1, duration: 0.14, ease: "power2.out"}}, {t + 0.06});')
    if sc.get("cursor"):
        add(f'tl.to("#{sid}-cursor", {{opacity: 0, duration: 0.2}}, {sc["dur"] - 0.35});')

    # ------------------------------------------------ markup
    shots = "\n".join(f'          <img id="{sid}-shot{n}" class="shot" src="assets/screens/{f}" alt="" />' for n, (_, f) in enumerate(sc["shots"]))
    dlgs = ""
    for n, (_, _, f) in enumerate(dialogs):
        w, h = size(f)
        dlgs += f'\n          <img id="{sid}-dlg{n}" class="dlg" src="assets/screens/{f}" alt="" style="left:{(1920 - w) // 2}px; top:{(1080 - h) // 2}px; width:{w}px; height:{h}px;" />'
    hl = ""
    if sc.get("highlight"):
        t, hx, hy, hw, hh = sc["highlight"]
        hl = f'\n          <div id="{sid}-hl" class="hl" style="left:{hx}px; top:{hy}px; width:{hw}px; height:{hh}px;"></div>'
    cursor = ""
    if sc.get("cursor"):
        cursor = f'''
        <div id="{sid}-cursor" class="cursor"><svg id="{sid}-cursor-art" class="cursor-art" viewBox="0 0 24 24" width="40" height="40"><path d="M3 2 L3 19 L7.5 14.8 L10.6 21.6 L13.6 20.3 L10.6 13.6 L16.8 13.6 Z" fill="#ffffff" stroke="#1e120c" stroke-width="1.6" stroke-linejoin="round"/></svg></div>'''
    lines = "\n".join(f'        <p id="{sid}-l{n}" class="line">{words(text, tone, "w")}</p>' for n, (_, text) in enumerate(sc["lines"]))
    frame_style = f"left:{SIDE_X[side]}px; top:{FRAME_TOP}px;"
    cap_style = f"left:{CAP_X[side]}px;"
    return f'''<template>
  <style>
    @font-face {{ font-family: "Jakarta"; src: url("assets/fonts/PlusJakartaSans-ExtraBold.ttf"); font-weight: 800; }}
    @font-face {{ font-family: "Jakarta"; src: url("assets/fonts/PlusJakartaSans-SemiBold.ttf"); font-weight: 600; }}
    #root {{ position: absolute; inset: 0; overflow: hidden; font-family: "Jakarta", sans-serif; }}
    #{sid}-ground {{ position: absolute; inset: 0; background: {sc["ground"]}; }}
    #{sid}-frame {{ position: absolute; width: {FW}px; height: {FH}px; border-radius: 22px; overflow: hidden;
      box-shadow: 0 30px 60px rgba(30, 18, 12, 0.35); background: #1e120c; }}
    #{sid}-cam {{ position: absolute; left: 0; top: 0; width: 1920px; height: 1080px; transform-origin: 0 0; }}
    #{sid}-frame .shot {{ position: absolute; left: 0; top: 0; width: 1920px; height: 1080px; opacity: 0; }}
    #{sid}-dim {{ position: absolute; inset: 0; background: rgba(10, 6, 4, 0.7); opacity: 0; }}
    #{sid}-frame .dlg {{ position: absolute; opacity: 0; transform-origin: 50% 50%; }}
    #{sid}-frame .hl {{ position: absolute; border: 4px solid {tone["accent"]}; border-radius: 12px; transform-origin: 0 50%; opacity: 0; }}
    #{sid}-frame .cursor {{ position: absolute; left: 0; top: 0; opacity: 0; }}
    #{sid}-frame .cursor-art {{ display: block; transform-origin: 3px 2px; filter: drop-shadow(0 3px 4px rgba(0,0,0,0.35)); }}
    #{sid}-cap {{ position: absolute; top: 250px; width: 540px; color: {tone["ink"]}; }}
    #{sid}-clock {{ position: relative; height: 170px; }}
    #{sid}-clock span {{ position: absolute; left: 0; top: 0; font-size: 132px; font-weight: 800; letter-spacing: -0.03em; line-height: 1; white-space: nowrap; }}
    #{sid}-lines {{ margin-top: 34px; }}
    #{sid}-cap .line {{ font-size: 58px; font-weight: 800; letter-spacing: -0.02em; line-height: 1.08; margin-bottom: 22px; }}
    #{sid}-cap .w {{ display: inline-block; opacity: 0; }}
    #{sid}-cap .accent {{ color: {tone["accent"]}; }}
  </style>
  <div id="root" data-composition-id="{sid}" data-width="1920" data-height="1080">
    <div id="{sid}-ground"></div>
    <div id="{sid}-cap" style="{cap_style}">
      <div id="{sid}-clock"><span id="{sid}-clock-old">{prev_clock if prev_clock != sc["clock"] else ""}</span><span id="{sid}-clock-new">{sc["clock"]}</span></div>
      <div id="{sid}-lines">
{lines}
      </div>
    </div>
    <div id="{sid}-frame" style="{frame_style}" data-layout-allow-overflow>
      <div id="{sid}-cam">
{shots}
          <div id="{sid}-dim"></div>{dlgs}{hl}
      </div>{cursor}
    </div>
  </div>
  <script>
    const tl = gsap.timeline({{ paused: true }});
    {chr(10).join("    " + l if k else l for k, l in enumerate(tl))}
    window.__timelines["{sid}"] = tl;
  </script>
</template>
'''

def end_html(prev):
    sid = END["id"]
    last = cam_at(prev["cams"], prev["dur"])
    tl = [
        f'tl.set("#{sid}-cam", {js(last)}, 0);',
        f'tl.to("#{sid}-frame", {{scale: 0.86, opacity: 0, filter: "blur(12px)", duration: 0.5, ease: "power3.in"}}, 0.1);',
        f'tl.fromTo("#{sid}-logo", {{scale: 0.7, opacity: 0, filter: "blur(10px)"}}, {{scale: 1, opacity: 1, filter: "blur(0px)", duration: 0.8, ease: "expo.out"}}, 0.7);',
        f'tl.fromTo("#{sid}-tag .w", {{opacity: 0, filter: "blur(6px)"}}, {{opacity: 1, filter: "blur(0px)", duration: 0.13, stagger: 0.067, ease: "power2.out"}}, 1.6);',
        f'tl.fromTo("#{sid}-sub .w", {{opacity: 0, filter: "blur(6px)"}}, {{opacity: 1, filter: "blur(0px)", duration: 0.13, stagger: 0.05, ease: "power2.out"}}, 2.5);',
    ]
    tag = words("CaPera POS: a café register that runs *offline*.", NIGHT, "w")
    sub = words("Staff app · Admin app · everything saved on your own computer", NIGHT, "w")
    return f'''<template>
  <style>
    @font-face {{ font-family: "Jakarta"; src: url("assets/fonts/PlusJakartaSans-ExtraBold.ttf"); font-weight: 800; }}
    @font-face {{ font-family: "Jakarta"; src: url("assets/fonts/PlusJakartaSans-SemiBold.ttf"); font-weight: 600; }}
    #root {{ position: absolute; inset: 0; overflow: hidden; font-family: "Jakarta", sans-serif; }}
    #{sid}-ground {{ position: absolute; inset: 0; background: {END["ground"]}; }}
    #{sid}-frame {{ position: absolute; left: {SIDE_X[prev["side"]]}px; top: {FRAME_TOP}px; width: {FW}px; height: {FH}px; border-radius: 22px; overflow: hidden; transform-origin: 50% 50%; }}
    #{sid}-cam {{ position: absolute; left: 0; top: 0; width: 1920px; height: 1080px; transform-origin: 0 0; }}
    #{sid}-cam img {{ position: absolute; left: 0; top: 0; width: 1920px; height: 1080px; }}
    #{sid}-card {{ position: absolute; inset: 0; display: flex; flex-direction: column; align-items: center; justify-content: center; color: #fdf9f4; }}
    #{sid}-logo {{ width: 860px; height: auto; background: #ffffff; border-radius: 32px; padding: 18px 48px; }}
    #{sid}-tag {{ margin-top: 56px; font-size: 60px; font-weight: 800; letter-spacing: -0.02em; }}
    #{sid}-sub {{ margin-top: 22px; font-size: 32px; font-weight: 600; color: rgba(253, 249, 244, 0.62); }}
    #{sid}-card .w {{ display: inline-block; }}
    #{sid}-card .accent {{ color: #f7d9c4; }}
  </style>
  <div id="root" data-composition-id="{sid}" data-width="1920" data-height="1080">
    <div id="{sid}-ground"></div>
    <div id="{sid}-frame" data-layout-allow-overflow>
      <div id="{sid}-cam"><img src="assets/screens/{prev["shots"][-1][1]}" alt="" /></div>
    </div>
    <div id="{sid}-card">
      <img id="{sid}-logo" src="assets/logo.png" alt="CaPera logo" />
      <div id="{sid}-tag">{tag}</div>
      <div id="{sid}-sub">{sub}</div>
    </div>
  </div>
  <script>
    const tl = gsap.timeline({{ paused: true }});
    {chr(10).join("    " + l if k else l for k, l in enumerate(tl))}
    window.__timelines["{sid}"] = tl;
  </script>
</template>
'''

# ---------------------------------------------------------------- write
(HERE / "compositions").mkdir(exist_ok=True)
hosts, audio, t = [], [], 0.0
prev = None
for i, sc in enumerate(SCENES):
    (HERE / "compositions" / f'{sc["id"]}.html').write_text(scene_html(i, sc, prev))
    hosts.append((sc["id"], t, sc["dur"]))
    for k, (st, name, vol) in enumerate(sc.get("sfx", [])):
        audio.append((f'{sc["id"]}-sfx{k}', name, round(t + st, 3), vol, None))
    t += sc["dur"]
    prev = sc
(HERE / "compositions" / "s10.html").write_text(end_html(prev))
hosts.append(("s10", t, END["dur"]))
audio.append(("s10-riser", "riser", round(t + 0.72 - 2.57, 3), 0.3, 0.9))  # the riser peaks 3.47 s into its file: land that on the logo
audio.append(("s10-impact", "impact-bass-1", round(t + 0.72, 3), 0.45, None))
total = round(t + END["dur"], 3)

host_html = "\n".join(
    f'      <div id="{sid}" data-composition-id="{sid}" data-composition-src="compositions/{sid}.html" data-start="{round(st, 3)}" data-duration="{d}" data-track-index="1" data-track-kind="graphics" data-width="1920" data-height="1080"></div>'
    for sid, st, d in hosts)
SFX_LEN = {"click": 0.37, "click-soft": 0.37, "pop": 0.72, "whoosh": 0.58, "whoosh-short": 0.58, "key-press": 0.4, "impact-bass-1": 2.1}
audio_html = "\n".join(
    f'      <audio id="{aid}" class="clip" src="assets/sfx/{name}.mp3" data-start="{st}"{f" data-media-start={chr(34)}{ms}{chr(34)} data-duration={chr(34)}2.6{chr(34)}" if ms else f" data-duration={chr(34)}{SFX_LEN[name]}{chr(34)}"} data-volume="{vol}" data-track-index="{2 + n}"></audio>'
    for n, (aid, name, st, vol, ms) in enumerate(audio))
(HERE / "index.html").write_text(f'''<!doctype html>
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
{audio_html}
    </div>
    <script>
      const tl = gsap.timeline({{ paused: true }});
      window.__timelines["main"] = tl;
    </script>
  </body>
</html>
''')
print(f"wrote {len(hosts)} scenes, {len(audio)} sounds, {total} s")
