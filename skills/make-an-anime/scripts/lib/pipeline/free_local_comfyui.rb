# frozen_string_literal: true
# Bridge for Ruby pipeline jobs to the free, self-hosted ComfyUI adapter.
# This does not call Fal or any paid provider.
require "json"
require "open3"

module Pipeline
  class FreeLocalComfyUI
    def initialize(server: ENV.fetch("COMFYUI_URL", "http://127.0.0.1:8188"),
                   python: ENV.fetch("PYTHON", "python3"),
                   client_path: File.expand_path("../../tools/python/free_local_comfyui.py", __dir__))
      @server, @python, @client_path = server, python, client_path
    end

    def generate(workflow_path:, output_dir:, timeout: 3600)
      raise ArgumentError, "Workflow JSON not found: #{workflow_path}" unless File.file?(workflow_path)
      command = [@python, @client_path, "--server", @server, "--workflow", workflow_path,
                 "--output-dir", output_dir, "--timeout", timeout.to_i.to_s]
      stdout, stderr, status = Open3.capture3(*command)
      raise "Free ComfyUI generation failed (#{status.exitstatus}): #{stderr}" unless status.success?
      { provider: "comfyui-local", stdout: stdout, files: stdout.lines.filter_map { |line| line[/^Saved: (.+)$/, 1]&.strip },
        paid_api_used: false }
    end
  end
end
