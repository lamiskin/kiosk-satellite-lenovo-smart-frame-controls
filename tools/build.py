#!/usr/bin/env python3
"""Build the plugin ZIP. Needs Python 3 and a JDK (21 matches releases), but no Android SDK."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import tempfile
import urllib.request
import zipfile

ROOT = Path(__file__).resolve().parents[1]
R8_VERSION = '8.7.18'
R8_URL = f'https://dl.google.com/android/maven2/com/android/tools/r8/{R8_VERSION}/r8-{R8_VERSION}.jar'
R8_SHA256 = '58366f77067207c39a17d469de7b05701d2877212a9c55201bcb0af43e59e903'
VERSION_PATTERN = r'[0-9]+\.[0-9]+\.[0-9]+(?:-[a-zA-Z0-9.-]+)?'


def java_tool(name):
    home = os.environ.get('JAVA_HOME')
    return str(Path(home) / 'bin' / name) if home else name


def compile_java(sources, output, classpath=()):
    output.mkdir(parents=True, exist_ok=True)
    command = [java_tool('javac'), '-nowarn', '-Xlint:-options', '-encoding', 'UTF-8', '--release', '8', '-d', str(output)]
    if classpath:
        command += ['-cp', os.pathsep.join(map(str, classpath))]
    subprocess.run([*command, *map(str, sources)], check=True)


def java_files(folder):
    return sorted((ROOT / folder).rglob('*.java'))


def r8_jar():
    """Google's DEX compiler, downloaded once and checked against a pinned hash."""
    jar = ROOT / '.cache' / f'r8-{R8_VERSION}.jar'
    if not jar.exists():
        print(f'Downloading {R8_URL}')
        with urllib.request.urlopen(R8_URL, timeout=120) as response:
            data = response.read()
        jar.parent.mkdir(exist_ok=True)
        jar.write_bytes(data)
    if hashlib.sha256(jar.read_bytes()).hexdigest() != R8_SHA256:
        jar.unlink()
        raise SystemExit('The R8 download does not match its pinned SHA-256')
    return jar


def add(archive, name, data):
    # A fixed date keeps builds of the same source identical.
    info = zipfile.ZipInfo(name, date_time=(2020, 1, 1, 0, 0, 0))
    info.compress_type = zipfile.ZIP_DEFLATED
    info.external_attr = 0o644 << 16
    archive.writestr(info, data)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--version', help='Version to build, normally taken from the release tag')
    args = parser.parse_args()
    manifest = json.loads((ROOT / 'kiosk-satellite-plugin.json').read_text(encoding='utf-8'))
    if args.version:
        manifest['version'] = args.version
    if not re.fullmatch(VERSION_PATTERN, manifest['version']):
        raise SystemExit('The version must look like 1.2.3')
    manifest_bytes = (json.dumps(manifest, indent=2, ensure_ascii=False) + '\n').encode('utf-8')

    dist = ROOT / 'dist'
    dist.mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory(prefix='smart-frame-controls-') as temp:
        temp = Path(temp)
        stubs, classes, dex = temp / 'stubs', temp / 'classes', temp / 'dex'
        dex.mkdir()
        compile_java(java_files('stubs'), stubs)
        compile_java(java_files('src'), classes, [stubs])
        stubs_jar = temp / 'stubs.jar'
        subprocess.run([java_tool('jar'), 'cf', str(stubs_jar), '-C', str(stubs), '.'], check=True)
        subprocess.run([
            java_tool('java'), '-cp', str(r8_jar()), 'com.android.tools.r8.D8', '--release',
            '--min-api', str(manifest['minAndroidSdk']), '--classpath', str(stubs_jar),
            '--output', str(dex), *map(str, sorted(classes.rglob('*.class'))),
        ], check=True)
        plugin_jar = temp / 'plugin.jar'
        with zipfile.ZipFile(plugin_jar, 'w') as archive:
            add(archive, 'classes.dex', (dex / 'classes.dex').read_bytes())
        package = dist / f"{manifest['id']}-{manifest['version']}.zip"
        with zipfile.ZipFile(package, 'w') as archive:
            add(archive, 'kiosk-satellite-plugin.json', manifest_bytes)
            add(archive, 'plugin.jar', plugin_jar.read_bytes())
            add(archive, 'LICENSE', (ROOT / 'LICENSE').read_bytes())
            icon = f"assets/{manifest['icon']}"
            add(archive, icon, (ROOT / icon).read_bytes())
    digest = hashlib.sha256(package.read_bytes()).hexdigest()
    package.with_suffix('.zip.sha256').write_text(f'{digest}  {package.name}\n')
    (dist / 'kiosk-satellite-plugin.json').write_bytes(manifest_bytes)
    print(f'Package: {package.relative_to(ROOT)}\nSHA-256: {digest}')


if __name__ == '__main__':
    main()
