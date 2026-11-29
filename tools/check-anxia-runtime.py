"""Verify the exported runtime and Android task adapters without controlling a device.

Run with a desktop OAS Python environment containing its normal dependencies.
The desktop ONNX backend is used only for this host-side import check.
"""
import hashlib
import json
import logging
import os
from pathlib import Path
import sys
import tempfile
import zipfile

import onnxruntime  # Load the desktop backend before adding Android's bridge module.
import pyclipper


project = Path(__file__).resolve().parents[1]
assets = project / 'app/src/main/assets/runtime'
manifest = json.loads((assets / 'manifest.json').read_text(encoding='utf-8'))
archive_path = assets / 'oas-runtime.zip'
assert hashlib.sha256(archive_path.read_bytes()).hexdigest() == manifest['archiveSha256']

with tempfile.TemporaryDirectory(prefix='anxia-runtime-') as directory:
    root = Path(directory)
    with zipfile.ZipFile(archive_path) as archive:
        names = set(archive.namelist())
        assert len(names) == manifest['fileCount']
        for entry in manifest['files']:
            name = entry['path']
            assert not Path(name).is_absolute() and '..' not in Path(name).parts
            assert not name.startswith(('log/', 'records/', 'screenshot/', '.git/'))
            assert not name.startswith('module/asset_reader/')
            assert not name.startswith('config/') or name == 'config/deploy.template.yaml'
            assert '.pre_' not in name and '__pycache__' not in name
            data = archive.read(name)
            assert len(data) == entry['size']
            assert hashlib.sha256(data).hexdigest() == entry['sha256']
        archive.extractall(root)
    (root / 'runtime-manifest.json').write_text(json.dumps(manifest), encoding='utf-8')
    sys.path[:0] = [str(root), str(project / 'app/src/main/python')]

    class Host:
        def gamePackage(self):
            return 'com.netease.onmyoji'

        def isRunning(self):
            return False

        def log(self, text):
            pass

    from android_oas import bootstrap
    bootstrap.initialize(str(root), Host())
    report = json.loads(bootstrap.audit())
    failures = [entry for entry in report if entry['status'] != 'ready']
    assert len(report) == manifest['taskCount']
    assert not failures, json.dumps(failures, ensure_ascii=False, indent=2)
    story = json.loads(bootstrap.task_config('AutoStory'))
    assert 'auto_switch' in story['value']['general_config']
    exploration = json.loads(bootstrap.task_config('ExplorationFight'))
    assert 'start_chapter' in exploration['value']['exploration_fight_config']
    assert (root / 'module/runtime_state.py').is_file()
    assert (root / 'tasks/DraftDuel/model/PP-OCRv6_small_rec.onnx').is_file()

    imported = json.loads(bootstrap.export_preset())
    imported['script']['device'].update(serial='127.0.0.1:9999', control_method='adb')
    bootstrap.create_preset('import-check', import_json=json.dumps(imported))
    device = bootstrap.config().script.device
    assert device.serial == 'android-shizuku'
    assert device.control_method == 'adb'
    assert device.screenshot_method == 'ADB'
    assert device.package_name == 'com.netease.onmyoji'
    bootstrap._income_mod().income_dates('import-check')
    from module.image.rpc import shutdown_image_server
    shutdown_image_server()
    logging.shutdown()
    os.chdir(project)

print(json.dumps(dict(tasks=len(report), ready=len(report), integrity=True,
    personalFilesExcluded=True, storyLinkConfig=True, desktopConfigImport=True,
    memoryAssetReaderExcluded=True,
    deviceOperationsTested=False), ensure_ascii=False))
