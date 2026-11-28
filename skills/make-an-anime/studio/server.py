#!/usr/bin/env python3
"""Local-first studio web server. Standard library only; FFmpeg and ComfyUI are external runtime dependencies."""
from __future__ import annotations
import json, os, subprocess, sys, uuid
from http.server import ThreadingHTTPServer, SimpleHTTPRequestHandler
from pathlib import Path
from urllib.parse import urlparse
ROOT = Path(__file__).resolve().parent
REPO = ROOT.parents[2]
OUT = REPO / "output" / "free-studio"
OUT.mkdir(parents=True, exist_ok=True)
sys.path.insert(0, str(REPO / "skills/make-an-anime/scripts/tools/python"))
try:
    from free_local_comfyui import submit_workflow, wait_for_outputs, download_outputs, ComfyUIError
except ImportError:
    submit_workflow = wait_for_outputs = download_outputs = None
    ComfyUIError = RuntimeError

def safe_path(value):
    p = (REPO / str(value)).resolve()
    if p != REPO and REPO not in p.parents:
        raise ValueError("Path harus berada di dalam folder repository/server.")
    return p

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
                if not target.is_file(): return self.send_json(404, {"error":"File tidak ditemukan"})
                body = target.read_bytes()
                self.send_response(200); self.send_header("Content-Type", "video/mp4" if target.suffix.lower()==".mp4" else "application/octet-stream")
                self.send_header("Content-Length", str(len(body))); self.end_headers(); self.wfile.write(body)
                return
            except Exception as e: return self.send_json(400, {"error":str(e)})
        if parsed.path == "/api/health":
            import urllib.request
            try:
                urllib.request.urlopen(os.getenv("COMFYUI_URL","http://127.0.0.1:8188")+"/system_stats", timeout=2).close(); connected=True
            except Exception: connected=False
            return self.send_json(200, {"ok":True,"comfyui":connected,"free_local":True})
        return super().do_GET()
    def do_POST(self):
        try:
            n=int(self.headers.get("Content-Length","0"))
            if n > 2_000_000: return self.send_json(413,{"error":"Request terlalu besar"})
            data=json.loads(self.rfile.read(n) or b"{}")
            route=urlparse(self.path).path
            if route=="/api/storyboard":
                name="storyboard-"+uuid.uuid4().hex[:8]+".json"; target=OUT/name
                target.write_text(json.dumps(data,ensure_ascii=False,indent=2),encoding="utf-8")
                return self.send_json(200,{"ok":True,"path":str(target.relative_to(REPO))})
            if route=="/api/generate":
                if not submit_workflow: raise RuntimeError("ComfyUI client tidak ditemukan")
                workflow_path=safe_path(data.get("workflow",""))
                if not workflow_path.is_file(): raise ValueError("Workflow JSON tidak ditemukan pada server.")
                workflow=json.loads(workflow_path.read_text(encoding="utf-8"))
                server=os.getenv("COMFYUI_URL","http://127.0.0.1:8188")
                job=submit_workflow(server,workflow)
                outputs=wait_for_outputs(server,job,int(data.get("timeout",3600)))
                files=download_outputs(server,outputs,OUT)
                return self.send_json(200,{"ok":True,"prompt_id":job,"files":[str(x.relative_to(REPO)) for x in files],"paid_api_used":False})
            if route=="/api/export":
                videos=[safe_path(x) for x in data.get("videos",[]) if x]
                if not videos: raise ValueError("Tambahkan minimal satu video.")
                for p in videos:
                    if not p.is_file(): raise ValueError("Video tidak ditemukan: "+str(p))
                output=safe_path(data.get("output","output/final.mp4")); output.parent.mkdir(parents=True,exist_ok=True)
                listing=OUT/("concat-"+uuid.uuid4().hex+".txt")
                listing.write_text("".join("file '"+str(p).replace("'","'\\''")+"'\n" for p in videos),encoding="utf-8")
                cmd=["ffmpeg","-y","-f","concat","-safe","0","-i",str(listing)]
                audio=data.get("audio")
                if audio:
                    ap=safe_path(audio)
                    if not ap.is_file(): raise ValueError("Audio tidak ditemukan: "+str(ap))
                    cmd += ["-i",str(ap),"-map","0:v:0","-map","1:a:0","-c:v","libx264","-c:a","aac","-shortest","-movflags","+faststart",str(output)]
                else: cmd += ["-c:v","libx264","-c:a","aac","-movflags","+faststart",str(output)]
                result=subprocess.run(cmd,capture_output=True,text=True,timeout=1800)
                if result.returncode: raise RuntimeError(result.stderr[-3000:])
                return self.send_json(200,{"ok":True,"output":str(output.relative_to(REPO)),"download":"/files/"+str(output.relative_to(REPO))})
            return self.send_json(404,{"error":"Endpoint tidak ditemukan"})
        except Exception as e:
            return self.send_json(400,{"error":str(e)})
    def do_GET_file(self):
        pass

if __name__=="__main__":
    host=os.getenv("STUDIO_HOST","0.0.0.0"); port=int(os.getenv("STUDIO_PORT","7860"))
    print(f"Free Motion Studio: http://{host}:{port} (LAN users use the host machine IP)")
    ThreadingHTTPServer((host,port),Handler).serve_forever()
