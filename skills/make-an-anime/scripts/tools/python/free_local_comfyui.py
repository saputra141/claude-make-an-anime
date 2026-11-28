#!/usr/bin/env python3
"""Minimal, dependency-free client for a self-hosted ComfyUI instance.

This client only talks to the configured ComfyUI server. It has no cloud-provider
integration and deliberately contains no paid API fallback.
"""
from __future__ import annotations

import argparse
import json
import os
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path
from typing import Any


class ComfyUIError(RuntimeError):
    pass


def _request(base_url: str, path: str, *, data: bytes | None = None,
             content_type: str | None = None, timeout: int = 30) -> bytes:
    url = base_url.rstrip("/") + path
    headers = {}
    if content_type:
        headers["Content-Type"] = content_type
    req = urllib.request.Request(url, data=data, headers=headers)
    try:
        with urllib.request.urlopen(req, timeout=timeout) as response:
            return response.read()
    except (urllib.error.URLError, TimeoutError) as exc:
        raise ComfyUIError(f"Cannot reach local ComfyUI at {url}: {exc}") from exc


def submit_workflow(base_url: str, workflow: dict[str, Any]) -> str:
    if not isinstance(workflow, dict) or not workflow:
        raise ComfyUIError("Workflow must be a non-empty ComfyUI API-format JSON object.")
    body = json.dumps({"prompt": workflow}).encode("utf-8")
    result = json.loads(_request(base_url, "/prompt", data=body,
                                 content_type="application/json").decode("utf-8"))
    prompt_id = result.get("prompt_id")
    if not prompt_id:
        raise ComfyUIError(f"ComfyUI did not return prompt_id: {result}")
    return str(prompt_id)


def wait_for_outputs(base_url: str, prompt_id: str, timeout: int = 3600,
                     poll_interval: float = 2.0) -> dict[str, Any]:
    deadline = time.monotonic() + timeout
    while time.monotonic() < deadline:
        raw = _request(base_url, "/history/" + urllib.parse.quote(prompt_id, safe=""))
        history = json.loads(raw.decode("utf-8"))
        entry = history.get(prompt_id)
        if entry and entry.get("outputs"):
            status = entry.get("status", {})
            if status.get("status_str") == "error":
                raise ComfyUIError(f"ComfyUI workflow failed: {status}")
            if entry.get("outputs"):
                return entry["outputs"]
        time.sleep(poll_interval)
    raise ComfyUIError(f"Timed out waiting for ComfyUI job {prompt_id}")


def download_outputs(base_url: str, outputs: dict[str, Any], output_dir: Path) -> list[Path]:
    output_dir.mkdir(parents=True, exist_ok=True)
    saved: list[Path] = []
    for node_id, node_output in outputs.items():
        for kind in ("videos", "gifs", "images"):
            for item in node_output.get(kind, []):
                query = urllib.parse.urlencode({
                    "filename": item["filename"],
                    "subfolder": item.get("subfolder", ""),
                    "type": item.get("type", "output"),
                })
                data = _request(base_url, "/view?" + query, timeout=120)
                suffix = Path(item["filename"]).suffix or (".mp4" if kind == "videos" else ".png")
                target = output_dir / f"{node_id}_{len(saved) + 1}{suffix}"
                target.write_bytes(data)
                saved.append(target)
    return saved


def main() -> int:
    parser = argparse.ArgumentParser(description="Run a ComfyUI workflow without paid APIs.")
    parser.add_argument("--server", default=os.environ.get("COMFYUI_URL", "http://127.0.0.1:8188"))
    parser.add_argument("--workflow", required=True, help="ComfyUI API-format workflow JSON")
    parser.add_argument("--output-dir", default="output/free-local")
    parser.add_argument("--timeout", type=int, default=3600)
    parser.add_argument("--poll-interval", type=float, default=2.0)
    args = parser.parse_args()

    try:
        workflow = json.loads(Path(args.workflow).read_text(encoding="utf-8"))
        prompt_id = submit_workflow(args.server, workflow)
        print(f"Queued local job: {prompt_id}")
        outputs = wait_for_outputs(args.server, prompt_id, args.timeout, args.poll_interval)
        saved = download_outputs(args.server, outputs, Path(args.output_dir))
        if not saved:
            raise ComfyUIError("Workflow finished but returned no video, GIF, or image outputs. Check its Save node.")
        for path in saved:
            print(f"Saved: {path}")
        return 0
    except (OSError, json.JSONDecodeError, ComfyUIError) as exc:
        print(f"Free Local error: {exc}", file=sys.stderr)
        print("No paid provider was contacted. Check that ComfyUI is running and the workflow is valid.", file=sys.stderr)
        return 2


if __name__ == "__main__":
    raise SystemExit(main())
