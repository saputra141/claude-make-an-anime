# Wan and LTX workflow integration

This project deliberately does not publish a made-up universal ComfyUI graph: Wan and LTX releases, checkpoints, custom nodes, text encoders and video output nodes differ. Export an API-format workflow from the exact ComfyUI installation that has the model installed.

## One workflow template, many storyboard shots

The local studio submits each storyboard shot sequentially. In the API workflow JSON, replace the text/number values in the relevant node inputs with these literal placeholders:

| Placeholder | Replaced with |
|---|---|
| `{{prompt}}` | Style + story idea + character notes + this shot's prompt |
| `{{negative_prompt}}` | Project negative prompt |
| `{{seed}}` | Shot seed (defaults to shot number) |
| `{{width}}`, `{{height}}` | Project dimensions (defaults 832 × 480) |
| `{{duration}}` | Shot duration in seconds |
| `{{style}}` | Selected visual style |
| `{{character}}` | Character/continuity notes |

The replacement is recursive and applies only to string values in the JSON graph. Keep the correct ComfyUI node IDs and input keys from your own exported workflow. For Wan, put `{{prompt}}` in the positive text-conditioning input and use the correct Wan video latent, sampler, decode and video-save nodes. For LTX-Video, put it in the positive conditioning input and retain the matching LTX latent, sampler, decode and video-save nodes.

Save the workflow JSON somewhere inside the repository, then enter its repository-relative path in the studio. One workflow file is reused for every shot; each shot receives its own prompt and seed. The backend returns an output list per shot and stores files in `output/free-studio/shot-NN/`.

## Important limitations

- This is a workflow-template bridge, not an automatic model installer or graph generator.
- Duration is supplied as a placeholder; your chosen graph must map it to the model's frame-count/FPS inputs correctly. The conversion from seconds to frames is model/workflow-specific and intentionally not guessed.
- Image-to-video workflows still need an input image configured in the workflow. This UI does not upload or bind reference images yet.
- Model files and custom nodes are not bundled. Review model/node licenses and hardware requirements.
- No paid API fallback is used.
