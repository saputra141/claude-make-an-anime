# Running the Free Local ComfyUI adapter

This first runnable building block submits a ComfyUI **API-format workflow** to a ComfyUI server you operate, waits for completion, and downloads saved video/GIF/image outputs. It uses only Python's standard library and has no paid API fallback.

## Requirements

- Python 3.10+
- A running ComfyUI instance reachable from the device running this script
- A workflow exported from ComfyUI using **Save (API Format)**, with a video/image save node

## Run

```bash
python3 skills/make-an-anime/scripts/tools/python/free_local_comfyui.py \
  --server http://127.0.0.1:8188 \
  --workflow workflows/your_video_workflow_api.json \
  --output-dir output/free-local
```

Or set `COMFYUI_URL`. On a phone, the script can run on a computer on the same Wi-Fi and the phone can open the computer's web UI; bind ComfyUI to a LAN interface only when you understand the network exposure and firewall implications.

## Workflow compatibility

ComfyUI workflows are model- and custom-node-specific. This adapter does not pretend one generic workflow can run every video model. Create/import a workflow for a compatible installed model (for example a supported Wan, LTX-Video, HunyuanVideo or CogVideoX workflow), export it in API format, and pass that JSON file here. Install custom nodes and model weights according to their own licenses.

## Cost and capability truth

- The adapter itself is free and makes requests only to the configured ComfyUI server.
- It does not call Fal, MiniMax, ElevenLabs or any paid cloud generation service.
- Model weights and custom nodes have separate licenses and may have restrictions.
- Generation is only free in the sense of no paid generation API when you run it on hardware you own or otherwise have free access to. Hosted GPUs may charge; free notebook quotas are limited and can change.
- A phone can control a local/remote ComfyUI server, but current high-quality video models are generally not practical to run directly on a typical Android phone.
- FFmpeg still-image pan/zoom is editing, not AI-generated motion. This adapter expects actual model workflows that produce video/GIF outputs.

## Test

From this directory:

```bash
python3 -m unittest test_free_local_comfyui.py
```
