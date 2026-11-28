# Free Multimodal Studio — implementation plan

This document defines the zero-paid-API direction for this repository. It is an engineering specification, not a claim that the free backend is already implemented.

## Product direction

Expand the production workflow beyond anime into a style-agnostic AI video studio. A project selects a visual mode, while story, shot planning, continuity, timeline editing, subtitles, compositing and export remain shared.

Supported creative modes:
- 2D anime, manga and cel animation
- 3D animation and stylized CGI
- Photorealistic live-action / cinematic
- Documentary, nature and wildlife
- Fantasy, science fiction, horror and action
- Product, social, music-video and promotional content

## Non-negotiable cost policy

- No paid API is called in **Free Local** mode.
- No API key, account credit, metered cloud endpoint or hidden fallback is permitted in Free Local mode.
- If a local model or dependency is missing, stop and explain how to install it. Never silently switch to a paid provider.
- Show model download size, disk/RAM/VRAM requirements, estimated generation time and license before downloading.
- Model weights may have separate licenses from this repository. Check each model's current license and permitted use before enabling it.
- FFmpeg-based pan/zoom, cuts, titles and compositing are free local editing operations, but must not be mislabeled as generative video.

## Backend architecture

Introduce a provider interface instead of calling Fal directly from pipeline steps:

- `VideoProvider`: image-to-video, text-to-video where supported, start/end frame, duration, seed, resolution, progress and cancellation.
- `ImageProvider`: text-to-image, image editing and reference images.
- `SpeechProvider`: local text-to-speech and optional voice reference.
- `MusicProvider`: optional local music generation; always allow user-supplied audio.
- `ProviderRegistry`: selects a provider from project config and validates capabilities before a run.
- `CostGuard`: blocks all remote/metered providers when `provider_mode: free_local`.

Keep Fal as an explicitly optional paid provider for existing users. It must never be the default for a Free Local project.

## Candidate local runtimes

Prefer a local ComfyUI server with workflow files and a small adapter, because it supports swappable open model workflows and can run on a separate computer/server. Candidate model families to evaluate (availability, VRAM, speed and licenses must be checked at implementation time):

- Video: Wan family, LTX-Video, HunyuanVideo and CogVideoX.
- Images: SDXL and FLUX variants whose model license is suitable for the user's intended use.
- Speech: Piper or Kokoro-compatible local TTS.
- Audio: user-supplied audio first; evaluate permissively licensed local audio models separately.

Do not promise all models run on a phone. High-quality video generation generally needs a capable GPU, substantial RAM/VRAM and storage. A phone can control a remote local server through a browser, but that does not make the server compute free if it is rented.

## Project configuration

Add a validated project config with:
- `provider_mode: free_local | paid_remote`
- `visual_style: anime_2d | anime_3d | stylized_3d | photorealistic | documentary | fantasy | sci_fi | horror | product | custom`
- `image_provider`, `video_provider`, `speech_provider`, `music_provider`
- local ComfyUI base URL and workflow paths
- resolution, frame rate, aspect ratio, duration and seed
- strict `allow_paid_fallback: false` for Free Local

Credentials must never be requested or logged in Free Local mode.

## User workflow

1. Choose a visual style or describe a custom look.
2. Enter a prompt/story or upload a script and reference images.
3. Generate a storyboard and character/location reference sheets.
4. Approve the shot list and see which stages are true AI generation versus deterministic editing.
5. Generate locally, review each shot and retry only selected shots.
6. Assemble audio, subtitles, transitions and effects with local tools.
7. Export MP4 and a reproducible project manifest.

## Acceptance tests

- Free Local mode makes zero outbound calls to paid providers.
- Missing local server produces a clear actionable error and does not fall back to Fal.
- Every generation stage reports the selected model and whether it is local or remote.
- A project can use anime style in one scene and photorealistic style in another.
- A local-only test workflow can create a short clip and assemble it with FFmpeg.
- Documentation clearly distinguishes AI-generated motion from still-image motion effects.

## Device reality

The repository's current workflow is designed for a computer and its README requires Ruby, FFmpeg, ImageMagick, Python, Node.js and Chrome. The owner's Android phone can be used as a control interface to a computer running the local models, but this branch does not claim that high-quality text-to-video generation runs natively on Android. A no-cost hosted GPU is not guaranteed: free notebook quotas are limited and may change.
