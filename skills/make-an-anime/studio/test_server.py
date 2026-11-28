import json
import shutil
import subprocess
import sys
import tempfile
import threading
import unittest
import urllib.error
import urllib.request
from pathlib import Path
from unittest.mock import patch
from http.server import ThreadingHTTPServer

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts" / "tools" / "python"))
import server


class StudioUnitTests(unittest.TestCase):
    def test_workflow_placeholders_are_replaced_recursively(self):
        graph = {"1": {"inputs": {"text": "{{prompt}}", "seed": "{{seed}}"}}}
        rendered = server.render_workflow(graph, {"prompt": "cinematic ocean", "seed": 42})
        self.assertEqual(rendered["1"]["inputs"], {"text": "cinematic ocean", "seed": "42"})

    def test_unknown_placeholders_are_preserved(self):
        self.assertEqual(server.render_workflow({"x": "{{missing}}"}, {}), {"x": "{{missing}}"})

    def test_prompt_combines_style_story_and_shot(self):
        result = server.prompt_for(
            {"style": "photorealistic", "idea": "storm at sea", "character": "red jacket"},
            {"prompt": "wide aerial view"},
        )
        self.assertEqual(result, "photorealistic, storm at sea, red jacket, wide aerial view")

    def test_path_traversal_is_rejected(self):
        with self.assertRaises(ValueError):
            server.safe_path("../../outside.txt")


class StudioHttpTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.httpd = ThreadingHTTPServer(("127.0.0.1", 0), server.Handler)
        cls.thread = threading.Thread(target=cls.httpd.serve_forever, daemon=True)
        cls.thread.start()
        cls.base = "http://127.0.0.1:" + str(cls.httpd.server_port)

    @classmethod
    def tearDownClass(cls):
        cls.httpd.shutdown()
        cls.thread.join(timeout=3)
        cls.httpd.server_close()

    def post(self, route, payload):
        req = urllib.request.Request(self.base + route, data=json.dumps(payload).encode(),
                                     headers={"Content-Type": "application/json"}, method="POST")
        with urllib.request.urlopen(req, timeout=5) as response:
            return json.loads(response.read())

    def test_storyboard_endpoint_persists_project(self):
        result = self.post("/api/storyboard", {"idea": "A test scene", "shots": []})
        saved = server.safe_path(result["path"])
        self.assertTrue(saved.is_file())
        self.assertEqual(json.loads(saved.read_text())["idea"], "A test scene")
        saved.unlink()

    def test_export_endpoint_invokes_ffmpeg_and_returns_download(self):
        with tempfile.TemporaryDirectory(dir=server.OUT) as folder:
            source = Path(folder) / "source.mp4"
            source.write_bytes(b"fake input")
            output = Path(folder) / "final.mp4"
            def fake_ffmpeg(command, **kwargs):
                Path(command[-1]).write_bytes(b"fake mp4 output")
                class Result:
                    returncode = 0
                    stderr = ""
                return Result()
            relative_source = str(source.relative_to(server.REPO))
            relative_output = str(output.relative_to(server.REPO))
            with patch.object(server.subprocess, "run", side_effect=fake_ffmpeg) as runner:
                result = self.post("/api/export", {"videos": [relative_source], "output": relative_output})
            self.assertTrue(result["ok"])
            self.assertTrue(output.is_file())
            self.assertEqual(runner.call_count, 1)
            output.unlink()

    def test_export_rejects_missing_video(self):
        with self.assertRaises(urllib.error.HTTPError) as error:
            self.post("/api/export", {"videos": ["output/does-not-exist.mp4"]})
        self.assertEqual(error.exception.code, 400)


    def test_real_ffmpeg_mp4_export_with_audio(self):
        if not shutil.which("ffmpeg"):
            self.skipTest("FFmpeg is not installed")
        with tempfile.TemporaryDirectory(dir=server.OUT) as folder:
            root = Path(folder)
            clips = []
            for index, color in enumerate(("red", "blue")):
                clip = root / f"clip-{index}.mp4"
                subprocess.run(["ffmpeg", "-y", "-f", "lavfi", "-i", f"color=c={color}:s=160x120:r=24:d=1",
                                "-an", "-c:v", "libx264", "-pix_fmt", "yuv420p", str(clip)],
                               check=True, capture_output=True)
                clips.append(str(clip.relative_to(server.REPO)))
            audio = root / "tone.wav"
            subprocess.run(["ffmpeg", "-y", "-f", "lavfi", "-i", "sine=frequency=440:duration=2",
                            "-c:a", "pcm_s16le", str(audio)], check=True, capture_output=True)
            output = root / "combined.mp4"
            result = self.post("/api/export", {"videos": clips, "audio": str(audio.relative_to(server.REPO)),
                                               "output": str(output.relative_to(server.REPO))})
            self.assertTrue(result["ok"])
            self.assertGreater(output.stat().st_size, 1000)

if __name__ == "__main__":
    unittest.main()
