#!/usr/bin/env bash
# Applies the café photo grades from grades.json (written by build.py) with hyperframes media-treatment.
set -euo pipefail
cd "$(dirname "$0")"
L=/home/ncvq/.claude/plugins/cache/hyperframes/hyperframes/0.9.43/skills/hyperframes/scripts/plugin-cli.mjs
for id in c1 c2 c3; do
  grading=$(python3 -c "import json;print(json.dumps(json.load(open('grades.json'))['$id']))")
  node "$L" media-treatment --file "compositions/$id.html" --selector "#$id-photo" --grading "$grading" --apply --json >/dev/null 2>&1 \
    && echo "graded $id" || { echo "grade failed for $id"; exit 1; }
done
