#!/data/data/com.termux/files/usr/bin/bash
# Read-only Android hardware probe for Free Motion Studio.
# Run in Termux: bash android/scripts/probe-device.sh
set -u

out="${1:-android-gpu-report.json}"
command -v python >/dev/null 2>&1 || { echo "Python is required: pkg install python"; exit 1; }

soc="$(getprop ro.soc.model 2>/dev/null || true)"
hardware="$(getprop ro.hardware 2>/dev/null || true)"
manufacturer="$(getprop ro.product.manufacturer 2>/dev/null || true)"
model="$(getprop ro.product.model 2>/dev/null || true)"
abi="$(getprop ro.product.cpu.abi 2>/dev/null || true)"
android="$(getprop ro.build.version.release 2>/dev/null || true)"
sdk="$(getprop ro.build.version.sdk 2>/dev/null || true)"
gpu_lines="$(dumpsys SurfaceFlinger 2>/dev/null | grep -iE 'GLES:|GL_RENDERER|Adreno|Vulkan' | head -n 8 || true)"
mem_total="$(awk '/MemTotal/ {print $2}' /proc/meminfo 2>/dev/null || true)"
mem_available="$(awk '/MemAvailable/ {print $2}' /proc/meminfo 2>/dev/null || true)"
storage="$(df -Pk "$HOME" 2>/dev/null | awk 'NR==2 {print $4}' || true)"

vulkan_status="not_checked"
vulkan_output=""
if command -v vulkaninfo >/dev/null 2>&1; then
  vulkan_status="installed"
  vulkan_output="$(vulkaninfo --summary 2>&1 | head -n 60 || true)"
fi

python - "$out" "$soc" "$hardware" "$manufacturer" "$model" "$abi" "$android" "$sdk" "$gpu_lines" "$mem_total" "$mem_available" "$storage" "$vulkan_status" "$vulkan_output" <<'PY'
import json, sys
(path, soc, hardware, manufacturer, model, abi, android, sdk, gpu,
 total, available, storage, vk_status, vk_output) = sys.argv[1:]
data = {
    "device": {"manufacturer": manufacturer, "model": model, "soc": soc,
               "hardware": hardware, "primary_abi": abi,
               "android_release": android, "api_level": sdk},
    "gpu": {"surfaceflinger_renderer_lines": gpu.splitlines(),
            "vulkaninfo_status": vk_status, "vulkan_summary": vk_output},
    "memory_kb": {"total": total, "available": available},
    "termux_home_available_kb": storage,
    "limitations": [
        "This is a read-only capability probe, not a GPU benchmark.",
        "Android does not expose a universal safe way for a shell script to reserve GPU memory.",
        "A detected Vulkan driver does not prove that a particular AI model/runtime supports this GPU."
    ]
}
with open(path, "w", encoding="utf-8") as f:
    json.dump(data, f, indent=2, ensure_ascii=False)
print(json.dumps(data, indent=2, ensure_ascii=False))
print("\nSaved:", path)
PY
