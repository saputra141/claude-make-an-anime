import json
import unittest
from unittest.mock import patch

from free_local_comfyui import ComfyUIError, submit_workflow, wait_for_outputs


class ComfyUITests(unittest.TestCase):
    @patch("free_local_comfyui._request", return_value=b'{"prompt_id":"abc123"}')
    def test_submit_returns_job_id(self, request):
        self.assertEqual(submit_workflow("http://127.0.0.1:8188", {"1": {"class_type": "SaveImage"}}), "abc123")
        request.assert_called_once()

    def test_empty_workflow_rejected_without_network(self):
        with self.assertRaises(ComfyUIError):
            submit_workflow("http://127.0.0.1:8188", {})

    @patch("free_local_comfyui._request", return_value=b'{"abc123":{"outputs":{"9":{"videos":[{"filename":"clip.mp4"}]}}}}')
    def test_history_returns_outputs(self, request):
        result = wait_for_outputs("http://127.0.0.1:8188", "abc123", timeout=1, poll_interval=0)
        self.assertIn("9", result)


    @patch("free_local_comfyui._request", return_value=b'{"abc123":{"status":{"status_str":"error","messages":["model failed"]},"outputs":{}}}')
    def test_failed_job_raises_immediately(self, request):
        with self.assertRaisesRegex(ComfyUIError, "workflow failed"):
            wait_for_outputs("http://127.0.0.1:8188", "abc123", timeout=1, poll_interval=0)

if __name__ == "__main__":
    unittest.main()
