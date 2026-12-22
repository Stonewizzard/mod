"""Record a matched listening test. The client driver still performs all interactions."""
from array import array
import re
import subprocess


class ContactMix:
    def __init__(self, qa, angle):
        assert angle in ('front', 'detail')
        self.qa, self.angle = qa, angle
        self.takes = {}

    def shot(self, name, slot):
        assert slot in (1, 2)
        return f"{name}-{self.angle}-{'current' if slot == 1 else 'restrained'}"

    def add(self, shot, start, wave, name, choice, slot):
        assert start > 44 and shot not in self.takes
        end = wave.stat().st_size
        with wave.open('rb') as stream:
            stream.seek(start)
            data = stream.read(end - start)
        peak = max(map(abs, array('h', data)), default=0)
        assert 0 < peak < 32767 and len(data) >= 3 * 48000 * 4, (shot, peak, len(data))
        op = name.removeprefix('archive-').removesuffix('-first')
        tick = {'bluefall': 20, 'reveal': 22, 'lock': 29, 'reveal-after-lock': 22}[op]
        self.takes[shot] = dict(op=op, mode='current' if slot == 1 else 'restrained',
                                choice=choice, tick=tick, start=start, end=end, peak=peak)

    def events(self):
        log = (self.qa / 'client.log').read_text(errors='replace')
        return re.findall(r'WASH_CONTACT (current|restrained) ([-a-z]+) (\d+) (\d+) (\d+)', log)

    def finish(self, wait_for):
        wait_for(lambda _: len(self.events()) >= 10, 'ten observed contacts')
        events = self.events()
        assert len(self.takes) == len(events) == 10, events
        # One fixed gain for all ten clips. Preserve each native sample and the relative levels.
        gain = min(128, 17000 / max(r['peak'] for r in self.takes.values()))
        with (self.qa / 'wash_archive.wav').open('rb') as wave:
            for (shot, take), event in zip(self.takes.items(), events):
                mode, op, choice, tick, clock = event
                assert (mode, op, int(choice), int(tick)) == (
                    take['mode'], take['op'], take['choice'], take['tick']), (shot, take, event)
                take['clock'] = int(clock)
                wave.seek(take['start'])
                pcm = wave.read(take['end'] - take['start'])
                video = self.qa / 'captures' / (shot + '.mp4')
                mixed = video.with_suffix('.mixed.mp4')
                subprocess.run(['ffmpeg', '-loglevel', 'error', '-i', str(video), '-f', 's16le',
                                '-ar', '48000', '-ac', '2', '-i', 'pipe:0', '-c:v', 'copy',
                                '-c:a', 'aac', '-b:a', '192k', '-af', f'volume={gain},apad',
                                '-shortest', '-movflags', '+faststart', '-y', str(mixed)],
                               input=pcm, check=True)
                mixed.replace(video)
        return dict(scope='wash_sound', angle=self.angle, gain=gain, clips=self.takes)
