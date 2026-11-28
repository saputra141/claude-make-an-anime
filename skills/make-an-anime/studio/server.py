#!/usr/bin/env python3
"""Local-first mobile studio. Requires Python 3.10; ComfyUI and FFmpeg are optional runtime services."""
from __future__ import annotations
import json, os, re, subprocess, sys, uuid
from http.server import ThreadingHTTPServer, SimpleHTTPRequestHandler
from pathlib import Path
from urllib.parse import urlparse

ROOT = Path(__file__).resolve().parent
REPO = ROOT.parents[2]
OUT = REPO / "output" / "free-studio"
OUT.mkdir(parents=True, exist_ok=True)
sys.path.insert(0, str(REPO / "skills/make-an-anime/scripts/tools/python"))
try:
    from free_local_comfyui import submit_workflow, wait_for_outputs, download_outputs
except ImportError:
    submit_workflow = wait_for_outputs = download_outputs = None

def safe_path(value):
    p = (REPO / str(value)).resolve()
    if p != REPO and REPO not in p.parents:
        raise ValueError("Path harus berada di dalam folder repository.")
    return p

def render_workflow(template, values):
    """Replace explicit {{token}} strings anywhere in a ComfyUI API workflow."""
    if isinstance(template, dict):
        return {k: render_workflow(v, values) for k, v in template.items()}
    if isinstance(template, list):
        return [render_workflow(v, values) for v in template]
    if isinstance(template, str):
        return re.sub(r"\{\{([a-z_]+)\}\}", lambda m: str(values.get(m.group(1), m.group(0))), template)
    return template

def prompt_for(project, shot):
    parts = [project.get("style", "cinematic"), project.get("idea", ""), project.get("character", ""), shot.get("prompt", "")]
    return ", ".join(str(x).strip() for x in parts if str(x).strip())

class Handler(SimpleHTTPRequestHandler):
    def __init__(self, *args, **kwargs):
        super().__init__(*args, directory=str(ROOT / "web"), **kwargs)
    def log_message(self, fmt, *args):
        print("[studio]", fmt % args)
    def send_json(self, code, obj):
        raw = json.dumps(obj, ensure_ascii=False).encode()
        self.send_response(code); self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(raw))); self.end_headers(); self.wfile.write(raw)
    def do_GET(self):
        parsed = urlparse(self.path)
        if parsed.path.startswith("/files/"):
            try:
                target = safe_path(parsed.path[len("/files/"):])
                if not target.is_file(): return self.send_json(404, {"error": "File tidak ditemukan"})
                body = target.read_bytes()
                self.send_response(200)
                self.send_header("Content-Type", "video/mp4" if target.suffix.lower() == ".mp4" else "application/octet-stream")
                self.send_header("Content-Length", str(len(body))); self.end_headers(); self.wfile.write(body)
                return
            except Exception as exc: return self.send_json(400, {"error": str(exc)})
        if parsed.path == "/api/health":
            import urllib.request
            try:
                with urllib.request.urlopen(os.getenv("COMFYUI_URL", "http://127.0.0.1:8188") + "/system_stats", timeout=2): connected = True
            except Exception: connected = False
            return self.send_json(200, {"ok": True, "comfyui": connected, "ffmpeg": bool(__import__("shutil").which("ffmpeg")), "free_local": True})
        return super().do_GET()
    def do_POST(self):
        try:
            n = int(self.headers.get("Content-Length", "0"))
            if n <= 0 or n > 2_000_000: return self.send_json(413, {"error": "Request kosong atau terlalu besar"})
            data = json.loads(self.rfile.read(n))
            route = urlparse(self.path).path
            if route == "/api/storyboard":
                name = "storyboard-" + uuid.uuid4().hex[:8] + ".json"
                target = OUT / name
                target.write_text(json.dumps(data, ensure_ascii=False, indent=2), encoding="utf-8")
                return self.send_json(200, {"ok": True, "path": str(target.relative_to(REPO))})
            if route == "/api/generate":
                if not all((submit_workflow, wait_for_outputs, download_outputs)):
                    raise RuntimeError("ComfyUI client tidak tersedia.")
                workflow_path = safe_path(data.get("workflow", ""))
                if not workflow_path.is_file(): raise ValueError("Workflow API JSON tidak ditemukan.")
                workflow_template = json.loads(workflow_path.read_text(encoding="utf-8"))
                project = data.get("project") or {}
                shots = project.get("shots") or [{"title": "Shot 01", "prompt": project.get("idea", ""), "duration": 5}]
                if len(shots) > 30: raise ValueError("Maksimal 30 shot per project.")
                server = os.getenv("COMFYUI_URL", "http://127.0.0.1:8188")
                results = []
                for index, shot in enumerate(shots, 1):
                    title = str(shot.get("title") or f"Shot {index:02d}")
                    values = {"prompt": prompt_for(project, shot), "negative_prompt": str(project.get("negative_prompt", "")),
                              "seed": str(shot.get("seed", index)), "width": str(project.get("width", 832)),
                              "height": str(project.get("height", 480)), "duration": str(shot.get("duration", 5)),
                              "style": str(project.get("style", "")), "character": str(project.get("character", ""))}
                    workflow = render_workflow(workflow_template, values)
                    job = submit_workflow(server, workflow)
                    outputs = wait_for_outputs(server, job, int(data.get("timeout", 3600)))
                    shot_dir = OUT / ("shot-" + str(index).zfill(2))
                    files = download_outputs(server, outputs, shot_dir)
                    results.append({"shot": title, "prompt_id": job, "files": [str(x.relative_to(REPO)) for x in files]})
                return self.send_json(200, {"ok": True, "shots": results, "paid_api_used": False})
            if route == "/api/export":
                videos = [safe_path(x) for x in data.get("videos", []) if x]
                if not videos: raise ValueError("Tambahkan minimal satu video.")
                for path in videos:
                    if not path.is_file(): raise ValueError("Video tidak ditemukan: " + str(path))
                output = safe_path(data.get("output", "output/final.mp4"))
                if output.suffix.lower() != ".mp4": raise ValueError("Nama file output harus berekstensi .mp4.")
                output.parent.mkdir(parents=True, exist_ok=True)
                listing = OUT / ("concat-" + uuid.uuid4().hex + ".txt")
                def quote_concat(path):
                    if "'" in str(path) or "\n" in str(path): raise ValueError("Nama file video tidak boleh mengandung tanda petik atau baris baru.")
                    return "file '" + str(path) + "'"\n"
                listing.write_text("".join(quote_concat(p) for p in videos), encoding="utf-8")
                cmd = ["ffmpeg", "-y", "-f", "concat", "-safe", "0", "-i", str(listing)]
                audio = data.get("audio")
                if audio:
                    ap = safe_path(audio)
                    if not ap.is_file(): raise ValueError("Audio tidak ditemukan: " + str(ap))
                    cmd += ["-i", str(ap), "-map", "0:v:0", "-map", "1:a:0", "-c:v", "libx264", "-c:a", "aac", "-shortest"]
                else:
                    cmd += ["-c:v", "libx264", "-c:a", "aac"]
                cmd += ["-movflags", "+faststart", str(output)]
                result = subprocess.run(cmd, capture_output=True, text=True, timeout=1800)
                if result.returncode: raise RuntimeError(result.stderr[-3000:] or "FFmpeg gagal.")
                if not output.is_file(): raise RuntimeError("FFmpeg tidak menghasilkan file output.")
                return self.send_json(200, {"ok": True, "output": str(output.relative_to(REPO)),
                                            "download": "/files/" + str(output.relative_to(REPO))})
            return self.send_json(404, {"error": "Endpoint tidak ditemukan"})
        except Exception as exc:
            return self.send_json(400, {"error": str(exc)})

if __name__ == "__main__":
    host = os.getenv("STUDIO_HOST", "0.0.0.0")
    port = int(os.getenv("STUDIO_PORT", "7860"))
    print(f"Free Motion Studio listening on {host}:{port}")
    ThreadingHTTPServer((host, port), Handler).serve_forever()
