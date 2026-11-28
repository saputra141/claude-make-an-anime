# QA Team — 5 Virtual Test Roles

This document defines the release gate for Free Motion AI Studio. These are assigned review roles, not five independent human testers or physical devices.

## Roles

1. **Functional QA** — checks navigation, buttons, inputs, loading states, empty states, and error recovery.
2. **Android Compatibility QA** — reviews Android API compatibility, permissions, intents, lifecycle behavior, keyboard handling, and narrow-screen layouts. Device-only claims require a real device run.
3. **AI Workflow QA** — checks ComfyUI URL validation, connection failures, workflow JSON, prompt injection, queue submission, history polling, and output metadata.
4. **GPU/Native QA** — checks JNI loading, Vulkan instance/device enumeration, queue reporting, and memory reporting. It must reject claims of GPU compute until a real compute shader is dispatched and verified.
5. **Security & Release QA** — checks network behavior, input handling, dependency/build output, misleading claims, artifact identity, and release notes.

## Mandatory release gates

- [ ] Android debug APK builds successfully from the current commit.
- [ ] Project checks pass on the same commit.
- [ ] MainActivity and native library package without unresolved symbols.
- [ ] All navigation destinations can be opened and selected state matches visible content.
- [ ] Server unreachable, invalid URL, malformed workflow JSON, and missing prompt are handled without crashing.
- [ ] A real ComfyUI server accepts a workflow and produces a retrievable output. This requires an available test server; CI compilation alone cannot prove it.
- [ ] Model inventory handles unavailable folders and empty results without implying models were downloaded or installed.
- [ ] GPU screen clearly labels hardware probing separately from compute execution.
- [ ] No app copy implies fully offline/local inference while inference is performed by a separately hosted ComfyUI server.
- [ ] APK is installed and exercised on a physical Android device before claiming device-level QA passed.

## Current known limitations (do not hide these)

- Create submits an API-format workflow to a user-supplied ComfyUI server; it is not a bundled local image/video inference engine.
- Model Manager currently reads model filenames from ComfyUI endpoints. Download, install, and delete actions are not implemented.
- Vulkan code currently probes hardware and queue/memory properties; a real compute workload has not yet been dispatched.
- Generated output is currently opened through an external URL intent; an in-app media preview/download flow remains to be implemented.
- Timeline editing and audio generation are not implemented yet.
- GitHub Actions build success is not equivalent to physical-device functional testing.

## Failure reporting format

For every failure, record: commit SHA, device/API level (if tested), screen/feature, exact reproduction steps, expected result, actual result, crash/log excerpt, severity, and whether the failure is reproducible. Fixes must be followed by a rerun of the relevant test and the full build workflow.

## Severity

- **Blocker:** app cannot launch/build, data loss, security issue, or core workflow crashes.
- **Critical:** a primary advertised workflow cannot complete.
- **Major:** a key feature is unusable or gives materially false status.
- **Minor:** visual inconsistency or non-blocking interaction issue.
