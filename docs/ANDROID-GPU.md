# Android GPU path (Galaxy S22 Ultra / Adreno 730)

## Goal

Use the Android phone as the compute device, not merely as a browser remote control. The first safe milestone is to identify the actual SoC, GPU renderer, Android version, ABI, available RAM and storage from the phone itself.

## Current status

- The existing Free Motion Studio server and ComfyUI adapter are Python/server-side components. They do **not** run AI inference on the phone GPU.
- The Galaxy S22 Ultra Snapdragon 8 Gen 1 has an Adreno 730 GPU, but that alone does not prove that a specific Android inference runtime or video model will work.
- This repository does not yet include a native Android GPU inference engine. Do not label this probe as AI generation or a GPU benchmark.

## Probe the phone (no PC required)

1. Install Termux from its official F-Droid or GitHub distribution. Avoid unofficial repackaged APKs.
2. Open Termux and run:

```sh
pkg update
pkg install python
```

3. Download/clone this repository in Termux, or copy the `android/scripts/probe-device.sh` file to the phone.
4. Run:

```sh
bash android/scripts/probe-device.sh
```

The script writes `android-gpu-report.json` in the current directory. It reads Android properties, SurfaceFlinger renderer information, memory and free storage. If `vulkaninfo` is already installed, it also records its summary. It does not change system settings, root the phone, or reserve GPU memory.

## Next engineering gate

Use the report to choose an Android-compatible runtime. The candidate path is native Android + Vulkan compute, with a small supported model first. Runtime/model selection must be based on the actual Vulkan device and memory report. A large Wan/LTX video diffusion model is not assumed to fit or run on this phone; do not download multi-gigabyte model weights until compatibility, memory needs and licensing are checked.

## Thermal and battery safety

Long GPU workloads can heat the phone and throttle performance. Test while unplugged or with moderate charging, keep ventilation clear, stop if the phone becomes unusually hot, and avoid sustained workloads in direct sunlight. Never disable thermal protections.
