# Free Motion AI Studio — Design System

Version: 0.2  
Platform: Android phones first; optimized for compact portrait screens.

## Design direction

A premium creative workstation: dark, calm, technical, and focused on the user's current task. The interface should feel like a capable editing studio, not a generic settings utility. Prioritize clear hierarchy, large touch targets, readable status, and low visual noise.

## Core tokens

| Token | Value | Usage |
|---|---|---|
| Background | #080D18 | App canvas |
| Surface | #111B2C | Cards, fields, navigation |
| Surface raised | #18243A | Active panels and overlays |
| Primary text | #EAF1FF | Main labels and values |
| Secondary text | #91A2BC | Supporting copy |
| Accent cyan | #50D9E8 | Primary action and active navigation |
| Accent blue | #7CA8FF | Gradient partner accent |
| Success | #72E6AE | Connected/complete state |
| Warning | #FFC76A | Waiting/attention state |
| Error | #FF7C86 | Failed state |
| Radius | 12–18 dp | Fields and cards |
| Touch target | 48 dp minimum | Buttons and navigation |

## Layout rules

- Use a consistent 8 dp spacing rhythm.
- Keep screen content in a vertically scrolling canvas with 16–20 dp horizontal padding.
- Use a clear page title, one-line explanation, then task-specific sections.
- Group related controls inside cards; avoid long unbroken forms.
- Keep primary actions full-width and visually dominant.
- Keep secondary actions quieter and visually distinct.
- Use short labels and sentence-case explanatory copy.
- Show connection, generation, and failure states in place; never rely on color alone.
- Support narrow devices and system font scaling. Avoid fixed-width layouts.

## Navigation

The top-level destinations are Create, Models, and GPU. The selected destination must be visually obvious and remain synchronized with the visible screen. Future destinations (Timeline, Audio, Settings) should be added only when their core workflows are implemented.

## Component guidance

### Buttons
- Primary: cyan-to-blue gradient, dark bold text, 48–52 dp height.
- Secondary: surface background, cyan text, subtle border where possible.
- Disabled: muted surface and text; retain readable contrast.

### Input fields
- Surface background, 12 dp radius, 13–14 sp text.
- Provide explicit labels and useful hints.
- Multiline prompt/workflow fields must have enough vertical space and preserve pasted content.

### Status panels
- Use distinct success, progress, warning, and error labels.
- Include job IDs and actionable next steps for long-running work.
- Status text must render real line breaks, not literal escaped backslash-n characters.

### Cards
- Use 16–18 dp radius and 14–16 dp internal padding.
- Keep one purpose per card.
- Do not put destructive actions next to primary actions.

## Accessibility and device performance

- Minimum touch target 48 dp.
- Text contrast should remain strong against the dark background.
- Do not communicate status through color alone.
- Respect Android back navigation, keyboard behavior, and screen rotation.
- Avoid heavy blur, continuous decorative animation, and expensive shadows on Adreno-class mobile GPUs.
- Motion should be purposeful, short, and interruptible.

## Feature-specific visual requirements

- Create: prompt, workflow import, server connection, generation progress, and output preview.
- Models: clear folder grouping, model count, file details, storage impact, and explicit confirmation for deletion.
- GPU: distinguish device detection from actual compute tests; show benchmark results only after a real workload runs.
- Timeline: readable tracks, visible clip boundaries, touch-friendly handles, and undo/redo.
- Audio: waveform/track clarity, playback controls, and generation state.

## Design review checklist

- [ ] All three tabs update both content and selected navigation state.
- [ ] No horizontal overflow on compact phones.
- [ ] Buttons are comfortably tappable.
- [ ] Empty, loading, success, and error states exist.
- [ ] Long status messages are selectable and use proper line breaks.
- [ ] No screen claims local AI inference unless a local model actually runs.
- [ ] No placeholder controls that appear functional but do nothing.
