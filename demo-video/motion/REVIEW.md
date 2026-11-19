# Review v3 (before render)

- `hyperframes check`: 0 errors, 0 warnings (lint, runtime, layout, contrast, craft, audio), 9 samples + 599 craft samples.
- Looked at: every feature step at its midpoint (37 frames), every section's establishing shot, the café vignettes,
  the freeze, the reveal, the zoom-through seam (23.12 / 23.2 / 23.25 s), the theme floods, the pull-back into the café
  (106.0-107.0 s) and the end card hold.
- Fixed in review:
  - shots that come back later in a section (Login, Sales, More, History) were hidden from frame 0 by their own
    fade-in tween (immediateRender) and showed an empty window;
  - wide strips (search bar, KPI rows, low-stock row, reset requests, date range) were squeezed to ~0.6x beside the
    caption; they now run full width under it at ~0.95-1.4x;
  - captions were on screen ~1 s against a 1.4-3 s reading floor; cut to one 2-4 word title per feature;
  - the barista's head covered the chalkboard; the reveal title covered the board, then the crowd (customers now step
    aside and the title sits on the counter);
  - ghosting at the café -> Setup hand-off; a jumpy expo.out pull-back in the payoff;
  - frame-0 states that only a tl.set at 0 created (iris overlay, first shot, crowd, clock, slips) now live in markup;
  - memory: the first check was killed (exit 137) by 33 full 3840 px PNGs plus a filtered 6x zoom; screens are now
    13 MB of JPEGs sized per use and the café filter is cleared after the freeze. Heavy commands run under
    `systemd-run --user --scope -p MemoryMax=3500M` on this 7.5 GB machine.
- Not heard: sound is placed by measured peaks and the beat grid; levels get checked on the rendered file.
- Known: the receipt, shift report and History show the real capture time (about 11:53 AM), not the story's 8 AM.
