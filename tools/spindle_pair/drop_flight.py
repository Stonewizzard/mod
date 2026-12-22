"""A private trace of SpindleB in one boot. No profile or default recording settings."""
import os
from pathlib import Path
import subprocess
import xml.etree.ElementTree as xml


def options(folder):
    # Some Java events default to enabled. Take only the names from this JDK,
    # then turn off every event outside the allowlist, including game telemetry.
    jdk = Path(os.environ['JAVA_HOME']) / 'lib/jfr/default.jfc'
    names = {e.get('name') for e in xml.parse(jdk).iter('event')}
    names.update('minecraft.' + n for n in (
        'LoadWorld', 'StructureGeneration', 'ServerTickTime', 'PacketSent', 'PacketReceived',
        'NetworkSummary', 'ClientFps', 'ChunkRegionWrite', 'ChunkRegionRead', 'ChunkGeneration'))
    enabled = {
        'jdk.ExecutionSample': dict(period='4 ms'),
        'jdk.NativeMethodSample': dict(period='8 ms'),
        'jdk.ClassLoad': dict(threshold='0 ms', stackTrace='false'),
        'jdk.GCPhasePause': dict(threshold='1 ms'),
        'jdk.JavaMonitorEnter': dict(threshold='8 ms', stackTrace='true'),
        'jdk.ThreadPark': dict(threshold='8 ms', stackTrace='true'),
    }
    root = xml.Element('configuration', version='2.0', label='Spindle drop')
    for name in sorted(names | enabled.keys()):
        entry = xml.SubElement(root, 'event', name=name)
        settings = dict(enabled='true' if name in enabled else 'false', **enabled.get(name, {}))
        for key, value in settings.items():
            xml.SubElement(entry, 'setting', name=key).text = value
    xml.ElementTree(root).write(folder / 'drop.jfc', encoding='utf-8', xml_declaration=True)
    return [f'-XX:FlightRecorderOptions=repository={folder}',
            f'-XX:StartFlightRecording=settings={folder}/drop.jfc,filename={folder}/drop.jfr,dumponexit=true,maxsize=32m']


def summarize(folder, output, log):
    # Run only after clean exit, outside all measured windows. Failure must not
    # change gameplay checks. The surrounding TemporaryDirectory also owns the trace.
    trace = folder / 'drop.jfr'
    try:
        subprocess.run(['java', '-Xmx192m', '-XX:ActiveProcessorCount=2',
                        str(Path(__file__).with_name('DropSummary.java')), str(trace), str(log), str(output)],
                       stdin=subprocess.DEVNULL, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL,
                       check=True, timeout=30)
    except (OSError, subprocess.SubprocessError):
        print('Drop sampling unavailable. No trace exported.', flush=True)
    finally:
        trace.unlink(missing_ok=True)
