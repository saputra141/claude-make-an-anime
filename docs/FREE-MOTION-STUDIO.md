# Free Motion Studio — Wan / LTX / ComfyUI workflows

The studio is a mobile-friendly control panel for a **self-hosted** ComfyUI server. It intentionally does not proxy to Fal, Replicate, or another paid generation API.

## Included in this change
- Responsive browser UI for phones and desktop.
- Visual style selector (photorealistic, anime 2D, 3D, documentary, fantasy, sci-fi, horror, product).
- Storyboard/shot editor and JSON saving.
- Character consistency notes passed with the project metadata.
- ComfyUI workflow submission through the existing standard-library Python client.
- FFmpeg concat + optional audio mux to MP4.
- Ruby bridge class for invoking local ComfyUI from Ruby tasks.

## Start
From the repository root:
```sh
python3 skills/make-an-anime/studio/server.py
```
Open `http://127.0.0.1:7860`. To use it from an Android phone, run the server on a computer/VPS you control and open `http://HOST-LAN-IP:7860` from the phone. Set `STUDIO_HOST=0.0.0.0` (default) and allow port 7860 on the host firewall. Do not expose this unauthenticated development server to the public internet.

## Connect ComfyUI
Run ComfyUI on the same host (default `http://127.0.0.1:8188`) or set `COMFYUI_URL`. In ComfyUI, load a workflow with the required model and nodes, then export it in **API format**. Put that JSON file inside the repository and enter its relative path in the UI.

### Wan
Use a ComfyUI workflow compatible with the Wan version you installed (text-to-video or image-to-video). Include its required model loader, text encoders, sampler, VAE and video output/save node. Wan workflow graphs differ by model release and custom-node versions; therefore this project does not ship a guessed/incompatible graph or model weights.

### LTX-Video
Use the API-exported workflow for your installed LTX-Video checkpoint and ComfyUI node versions. Include conditioning, latent/video decode and a video save node. The workflow can be text-to-video or image-to-video depending on the installed model.

The UI passes the selected style/storyboard as project metadata; it does not rewrite arbitrary ComfyUI node graphs. Set the prompt, dimensions, frame count, seed and reference-image inputs inside your workflow. A workflow's prompt fields must be configured before running.

## Ruby bridge
```ruby
require_relative "lib/pipeline/free_local_comfyui"
result = Pipeline::FreeLocalComfyUI.new.generate(
  workflow_path: "workflows/wan_api.json",
  output_dir: "output/shot-01",
  timeout: 3600
)
```
This is an explicit adapter. It does not silently replace existing Fal-backed pipeline steps; select it in your own orchestration when a local workflow is configured.

## Export
FFmpeg must be installed and on PATH. Add generated video paths (relative to repository root) and optional audio path in the UI. The exporter concatenates clips and optionally muxes one audio track. It re-encodes to H.264/AAC MP4. It does not yet perform multi-track editing, transitions, subtitles, or automatic per-shot generation from the storyboard.

## Cost, privacy and hardware
- No paid API fallback exists in these endpoints.
- Model downloads, GPU hosting, electricity and storage may cost money.
- Quality/speed depends on the host GPU and model; a phone browser is only the remote control, not the rendering GPU.
- Check each checkpoint and custom node's license before commercial use.
- The included server has no authentication; keep it on a trusted LAN or behind a properly secured reverse proxy.
