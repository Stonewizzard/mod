"""Compatibility entry point: Sky assets and acquisition are owned by the rune generator."""
from pathlib import Path
import runpy
runpy.run_path(str(Path(__file__).with_name('generate_forge_runes.py')),run_name='__main__')
