#!/usr/bin/env python3
"""Run the plugin's tests against a fake host. Needs a JDK, but no frame and no Android SDK."""
from pathlib import Path
import subprocess
import tempfile

from build import compile_java, java_files, java_tool

with tempfile.TemporaryDirectory(prefix='smart-frame-controls-test-') as temp:
    compile_java([*java_files('stubs'), *java_files('src'), *java_files('tests')], Path(temp))
    subprocess.run([java_tool('java'), '-cp', temp, 'LenovoSmartFrameControlsPluginTest'], check=True)
