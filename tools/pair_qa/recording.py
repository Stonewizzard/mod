"""Live capture of just the two adjacent Minecraft windows on the test's private Xvfb."""
import json
import os
import re
import subprocess
import time

FFMPEG = ['ffmpeg', '-hide_banner', '-loglevel', 'error', '-y']


class Recording:
    def __init__(self, stage, world, results):
        self.stage = stage
        self.folder = results / 'gameplay'
        self.folder.mkdir(exist_ok=True)
        self.raw = world / f'{stage}-live.mp4'
        self.wave = world / f'{stage}-owner.wav'
        self.progress = world / f'{stage}-progress.txt'
        self.process = None

    def owner_audio(self, env):
        conf = self.wave.with_suffix('.conf')
        conf.write_text('[general]\nfrequency = 48000\nchannels = stereo\nsample-type = int16\n'
                        f'[wave]\nfile = {self.wave}\n')
        env.update(ALSOFT_DRIVERS='wave,null', ALSOFT_CONF=str(conf))

    def start(self):
        # OpenAL's WAVE backend has already been writing since the owner's startup.
        # Use the live PCM byte count to locate the first captured frame in that mix.
        self.offset = None
        if self.wave.exists():
            with self.wave.open('rb') as audio:
                header = audio.read(512)
            byte_rate = int.from_bytes(header[28:32], 'little')
            if byte_rate and b'data' in header:
                self.offset = (self.wave.stat().st_size - header.index(b'data') - 8) / byte_rate

        self.started = time.time()
        cmd = FFMPEG + ['-f', 'x11grab', '-probesize', '32', '-draw_mouse', '0', '-video_size', '1280x360', '-framerate', '20',
                        '-i', os.environ['DISPLAY'] + '+0,180', '-c:v', 'libx264', '-threads', '2',
                        '-preset', 'ultrafast', '-crf', '16', '-pix_fmt', 'yuv420p',
                        '-stats_period', '0.1', '-progress', str(self.progress), str(self.raw)]
        self.process = subprocess.Popen(cmd, stdin=subprocess.PIPE, start_new_session=True)
        deadline = time.monotonic() + 12
        while not self.progress.exists() or 'frame=' not in self.progress.read_text():
            if self.process.poll() is not None or time.monotonic() > deadline:
                raise RuntimeError('X11 recorder did not receive its first frame')
            time.sleep(.05)
        time.sleep(.4)

    def stop(self):
        if self.process is None:
            return
        proc, self.process = self.process, None
        self.duration = time.time() - self.started
        try:
            proc.communicate(b'q', timeout=15)
        except subprocess.TimeoutExpired:
            proc.kill()
            proc.wait()
            raise
        if proc.returncode:
            raise RuntimeError(f'X11 recorder exited with status {proc.returncode}')

    def export(self, owner_log, shots):
        target = self.folder / f'{self.stage}-pair.mp4'
        # Preserve the original window frames, including slow ones, and trim disconnect.
        duration = self.duration - .15
        if self.offset is None or duration <= 0:
            raise RuntimeError('Missing first-client audio or timed recording')
        owner = self.folder / f'{self.stage}-owner.wav'
        subprocess.run(FFMPEG + ['-ss', str(self.offset), '-i', str(self.wave), '-t', str(duration),
                                 '-c:a', 'copy', str(owner)], check=True)
        subprocess.run(FFMPEG + ['-i', str(self.raw), '-i', str(owner), '-map', '0:v', '-map', '1:a',
                                 '-t', str(duration), '-c:v', 'copy', '-c:a', 'aac', '-b:a', '192k',
                                 '-movflags', '+faststart', str(target)], check=True)
        streams = json.loads(subprocess.check_output([
            'ffprobe', '-v', 'error', '-show_entries', 'stream=codec_type,width,height,channels,duration',
            '-of', 'json', str(target)]))['streams']
        if not any(s.get('width') == 1280 and s.get('height') == 360 for s in streams) or not any(
                s.get('channels') == 2 and float(s.get('duration', 0)) > 0 for s in streams):
            raise RuntimeError(f'Expected paired windows and stereo game audio in {target}')
        for phase, delay in shots:
            marker = re.search(rf'PAIR_VIEW {phase} (\d+)', owner_log)
            if not marker:
                raise RuntimeError(f'First client did not observe {phase} in stage {self.stage}')
            seconds = max(0, min(int(marker[1]) / 1000 - self.started + delay, self.duration - .35))
            shot = self.folder / f'{self.stage}-{phase.lower()}.png'
            subprocess.run(FFMPEG + ['-ss', str(seconds), '-i', str(target), '-frames:v', '1', str(shot)], check=True)
            if not shot.is_file():
                raise RuntimeError(f'No captured frame for {phase}')
        print(f'Captured {target.name} with {owner.name}', flush=True)
