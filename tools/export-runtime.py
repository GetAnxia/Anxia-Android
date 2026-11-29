"""Use the same Android exporter as the Anxia private-repository release workflow."""
import argparse
from pathlib import Path
import subprocess
import sys

parser = argparse.ArgumentParser()
parser.add_argument('--source', required=True, type=Path)
args = parser.parse_args()
source = args.source.resolve()
exporter = source / 'dev_tools/export_android_runtime.py'
if not exporter.is_file():
    parser.error('The Anxia source must include dev_tools/export_android_runtime.py')
output = Path(__file__).resolve().parents[1] / 'app/src/main/assets/runtime'
subprocess.run([sys.executable, str(exporter), '--source', str(source), '--output', str(output)], check=True)
