#!/usr/bin/env bash
# Renders on the NVIDIA RTX 2050 of this hybrid (Intel + NVIDIA) laptop.
# Without the PRIME offload variables headless Chrome draws on the Intel iGPU (gl-egl) or in software (SwiftShader).
# Usage: ./render-gpu.sh [extra hyperframes render args]   e.g. ./render-gpu.sh --start 40 --end 43 -o renders/test.mp4
set -euo pipefail
cd "$(dirname "$0")"
export __NV_PRIME_RENDER_OFFLOAD=1
export __GLX_VENDOR_LIBRARY_NAME=nvidia
export __VK_LAYER_NV_optimus=NVIDIA_only
export __EGL_VENDOR_LIBRARY_FILENAMES=/usr/share/glvnd/egl_vendor.d/10_nvidia.json
export PRODUCER_BROWSER_GPU_MODE=hardware      # Chrome: --use-gl=angle --use-angle=gl-egl (now the NVIDIA EGL driver)
mkdir -p renders
# Memory cap: on 7.5 GB a runaway render took VS Code down once; the scope keeps it contained.
exec systemd-run --user --scope -q -p MemoryMax=4G -p MemorySwapMax=1G \
  npx hyperframes render --browser-gpu --gpu "$@"
