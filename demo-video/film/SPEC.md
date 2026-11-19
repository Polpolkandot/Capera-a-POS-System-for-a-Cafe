# CaPera POS demo v2: SPEC ("One day at the café", hyped, captions + music)

GOAL:    in about 84 s a stranger gets that CaPera POS runs a café's counter offline: staff sell and close shifts, admins run the menu, people and reports.
OUTPUT:  HyperFrames, 1920 x 1080, 30 fps.
TIME:    174 beats at 124 BPM (0.4839 s a beat) = 84.2 s. Music: "Red Moonlight (Radio Edit)", Pokki DJ, CC BY 3.0, from 25.175 s so beat 12 is its drop.
LOOK:    a real café (Unsplash CC0 photo, softened with media-treatment blur 0.32; 2 PM warm; 9 PM graded down to night) with a
         POS register on the counter (856 x 482 screen, 22 px bezel, stand and base) showing the real app.
         App scenes: the app's palettes as full grounds (dawn #efe4d8, morning #f7d9c4, afternoon #e8b996, Latte flood #fbf6f0, night #1e120c),
         a 1180 x 664 frame tilted 7° in 2000 px perspective, a 400 px background word at 7% ink, Plus Jakarta Sans:
         kicker 96 px ExtraBold, lines 50 px, eyebrow chip 28 px, badges 34 px ExtraBold in cream pills with a 3 px ink border.
MOTION:  every cut on the beat. App frames whip in from the right (0.5 s expo.out, 18 px blur) and out to the left (0.32 s power3.in);
         camera punch-ins 1 beat power3.inOut; kicker words slam 1.5 → 1 with 12 px blur, a half beat apart; badges back.out(2.6);
         café → app: zoom through the register's screen (2.25 beats power3.in), the frame then settles from full screen (0.7 s expo.out).
SHOTS:   c1 0–5.8 café 6:30 · a1 setup · a2 rush hour (Spanish Latte options) · a3 cash in, receipt · a4 admin adds Ube Latte with a photo ·
         c2 café 2:00 PM "Uh oh" · a5 forgot-password ticket → reset · a6 staff More: picture, Latte theme flood · c3 café 9:00 PM night ·
         a7 close shift, over ₱20, report · a8 best seller · e1 logo slam on the beat, tagline, credits.
SOUND:   music bed 0.5; impact on the drop and on the logo; riser into the logo (once); whoosh on every whip, cinematic whoosh on each
         zoom-through; clicks on cursor clicks, key ticks on typing, pops on badges; each placed so its peak lands one frame after its picture.
BANNED:  dark void with small floating UI; glow, particles, glass; click rings; titles moving after they land; three cards in a row.
