# CaPera POS demo v3: SPEC ("The overwhelmed café", motion graphics)

GOAL:    in about 116 s a stranger feels a small café drowning without a system, then sees CaPera POS fix it,
         screen by screen: Setup, Sign-in, POS, Checkout, Sales, More (staff), Reports, History, Inventory,
         Accounts, Settings (admin), the four themes, and the same café calm again.
OUTPUT:  HyperFrames, 1920 x 1080, 30 fps.
TIME:    239 beats at 124 BPM (0.48387 s a beat) = 115.65 s.
         Music: "Red Moonlight (Radio Edit)", Pokki DJ, CC BY 3.0 (same bed as v2), entered at 11.63 s so its drop
         (track 30.98 s) lands on film beat 40, the reveal. Beats 0-34 low-passed at 700 Hz x2 (the café, muffled and
         stuffy); beats 34-40 silent except the clock and a riser; beat 40 the full track opens.

LOOK:    Act 1 and the payoff: a flat 2D illustrated café in the app's Espresso palette, no outlines, no gradients:
           wall #efe4d8, wainscot #e1d0bf, counter top #9a5f3a, counter front #6b4430, chalkboard #2a1810,
           barista skin #e8a87c, hair #3d261c, shirt #2a1810, apron #f7d9c4, coins #e0a35c, slips #fffdf8.
           Customers seen from behind in the foreground (hair circle + shoulders), colours #8fa98f #7aa7f0 #d46a55
           #e0a35c #a8968a #cfe3b8 #6b4430 #4f6658.
         Act 2: the real app (HD captures, written as JPEGs sized to the largest scale each is shown at, max 2.0x,
           so text stays sharp without decoding 3840 px images the film never needs)
           inside a crop window on warm colour fields #f4ece3 #f7d9c4 #fbf6f0 #efe4d8 #e8b996.
           The window's aspect ratio changes to fit each feature: a tall card for the receipt and busiest hours,
           a wide strip for the search bar, KPI row and low-stock row, a square for dialogs. Corner radius 22 px,
           drop shadow 0 28 px 40 px rgba(30,18,12,0.38). Max window box 1130 x 880 px beside the caption; a region wider
           than 3.2:1 gets a full-width 1740 x 400 box under the caption instead.
         Type: Plus Jakarta Sans (the app's own face). Chapter word 250 px ExtraBold, -0.05em, which then becomes
           the 360 px background word at 6% ink. Feature title 76 px ExtraBold -0.035em; sub 34 px SemiBold #6e5a4e;
           eyebrow chip 24 px Bold in #2a1a12 with #fdf9f4 text. Act 1 lines: 96 px ExtraBold cream on espresso
           label blocks that wipe in. One accent #9a5f3a word per title at most.
         Annotations: highlight boxes 5 px #f2a65a, radius 14; pins are cream pills with a 3 px ink border.

MOTION:  arrivals expo.out 0.35-0.55 s; window morphs power3.inOut 0.62 s; exits power3.in 0.3 s; colour floods
         power2.inOut 0.4 s; cursor moves power3.inOut 0.4-0.5 s, press 0.05 s, release back.out(3) 0.14 s.
         Words blur 8 px -> 0 in 0.18 s, 0.06 s apart. Landed titles never move.
TRANSITIONS (5 kinds, each with a cause):
         zoom through the register's screen (café -> Setup); iris from the click (every section exit, opened at the
         button the cursor presses: Next, Sign In, Proceed to Checkout, Close, More, Log out, History, Inventory,
         Accounts, Settings); colour flood (theme picks); morph (window region changes inside a section);
         reverse zoom (POS screen pulls back into the café register for the payoff).

SHOTS (beats):
  cafe   0-48   7:59 calm counter -> 8:00 rush -> slips pile ("Who ordered the oat milk?") -> coins spill ("Change for
                ₱1,000?") -> clipboard tallies ("How much did we sell today?") -> milk gone ("Out of milk. Again.")
                -> everything at once ("Every. Single. Day.") -> slip avalanche, record scratch, freeze (34) ->
                "There has to be a better way." -> the register drops onto the counter on the drop (40) ->
                "Meet CaPera POS" -> zoom through its screen (45.5-48).
  s1 setup 14 · s2 sign-in 11 · s3 POS 18 · s4 checkout 17 · s5 sales 19 · s6 more 13 · s7 reports 16 ·
  s8 history 11 · s9 inventory 16 · s10 accounts 13 · s11 settings 13 · themes 10 · calm 8 · end 12.
  Each section: chapter word slams (0-1.25), becomes the background word while the whole screen whips in
  (establishing), then one morph per feature, then the cursor presses the real button that leads on.

SOUND:   Act 1 muffled bed + crowd murmur 0.35 + espresso machine + clock tick; paper on slips, coins on the
         spill, cup clatter on the milk; record scratch at 34; riser 36-40; impact on 40 and on the end logo.
         Act 2: whoosh on each window whip (3 takes rotated), click on every cursor press, pop on pins,
         register "ching" on Payment Complete, drawer+receipt on the receipt, shutter on the profile photo.
         Each hit placed so its measured peak lands 1 frame after its picture.

CAPTIONS: one title per feature, 2-4 words, in with the window move, out at the next move; the establishing shot
         has no caption (the chapter word is its heading). Each title holds at least 0.5 s + 0.3 s a word.
BANNED:  dark void with small floating UI; glow, particles, glass, gradients on the illustration; click rings;
         titles drifting after they land; three cards in a row; numbered "01/02" labels; the logo docked in a
         corner; product UI tilted in 3D; zooming a 16:9 screenshot to show a detail (crop the window instead).
QA:      frame 0 (calm café, 7:59 legible), beat 9 (slips), beat 30 (chaos wide), beat 41 (reveal title),
         each section's first morph, the receipt (tall window), busiest hours (tall), KPI strip (wide),
         the theme floods, the payoff, the end card hold.
