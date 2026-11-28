import json
import sys
import tempfile
import threading
import unittest
from pathlib import Path
from unittest.mock import patch
from urllib.request import Request, urlopen
from http.server import ThreadingHTTPServer

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / 'scripts' / 'tools' / 'python'))
import server

class BatchGenerationTests(unittest.TestCase):
    def test_each_shot_gets_a_separate_workflow_and_output(self):
        httpd = ThreadingHTTPServer(('127.0.0.1', 0), server.Handler)
        thread = threading.Thread(target=httpd.serve_forever, daemon=True)
        thread.start()
        try:
            with tempfile.TemporaryDirectory(dir=server.OUT) as folder:
                workflow_path = Path(folder) / 'template.json'
                workflow_path.write_text(json.dumps({'1': {'inputs': {'text': '{{prompt}}', 'seed': '{{seed}}'}}}))
                seen = []
                def submit(base, graph):
                    seen.append(graph['1']['inputs'].copy())
                    return 'job-' + str(len(seen))
                def wait(base, job, timeout):
                    return {'9': {'videos': [{'filename': job + '.mp4'}]}}
                def download(base, outputs, target):
                    target.mkdir(parents=True, exist_ok=True)
                    path = target / 'clip.mp4'
                    path.write_bytes(b'video')
                    return [path]
                payload = {'workflow': str(workflow_path.relative_to(server.REPO)), 'project': {'style': 'photorealistic', 'idea': 'Train in rain', 'shots': [{'prompt': 'wide view'}, {'prompt': 'close-up'}]}}
                request = Request('http://127.0.0.1:' + str(httpd.server_port) + '/api/generate', data=json.dumps(payload).encode(), headers={'Content-Type': 'application/json'}, method='POST')
                with patch.object(server, 'submit_workflow', side_effect=submit), patch.object(server, 'wait_for_outputs', side_effect=wait), patch.object(server, 'download_outputs', side_effect=download):
                    with urlopen(request, timeout=5) as response:
                        result = json.loads(response.read())
                self.assertEqual(len(result['shots']), 2)
                self.assertIn('wide view', seen[0]['text'])
                self.assertIn('close-up', seen[1]['text'])
                self.assertEqual([item['seed'] for item in seen], ['1', '2'])
        finally:
            httpd.shutdown()
            thread.join(timeout=3)
            httpd.server_close()

if __name__ == '__main__':
    unittest.main()