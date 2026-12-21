"""Live capture of just the two adjacent Minecraft windows on the test's private Xvfb."""
import os
import re
import subprocess
import time

FFMPEG = ['ffmpeg', '-hide_banner', '-loglevel', 'error', '-y']
# Offset from the first client-side observation of each phase, in seconds.
SHOTS = {1: [('BRACE', .85)], 2: [('BRACE', 1.75), ('EXPOSED', .95), ('DEFEATED', .45)],
         3: [('DEFEATED', 1.3)]}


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
        conf.write_text(f'[wave]\nfile = {self.wave}\n')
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

    def export(self, owner_log):
        target = self.folder / f'{self.stage}-pair.mp4'
        # Keep native video timestamps and stream-copy the captured frames. Exclude shutdown.
        args = FFMPEG + ['-i', str(self.raw)]
        if self.offset is not None:
            if self.stage == 2:
                subprocess.run(FFMPEG + ['-ss', str(self.offset), '-i', str(self.wave), '-t', str(self.duration - .15),
                                         '-c:a', 'copy', str(self.folder / '2-owner.wav')], check=True)
            args += ['-ss', str(self.offset), '-i', str(self.wave), '-map', '0:v', '-map', '1:a',
                     '-c:a', 'aac', '-b:a', '192k']
        subprocess.run(args + ['-t', str(self.duration - .15), '-c:v', 'copy', '-movflags', '+faststart',
                               str(target)], check=True)
        for phase, delay in SHOTS[self.stage]:
            marker = re.search(rf'PAIR_VIEW {phase} (\d+)', owner_log)
            if not marker:
                raise RuntimeError(f'Owner did not observe {phase} in stage {self.stage}')
            seconds = min(int(marker[1]) / 1000 - self.started + delay, self.duration - .5)
            shot = self.folder / f'{self.stage}-{phase.lower()}.png'
            subprocess.run(FFMPEG + ['-ss', str(seconds), '-i', str(target), '-frames:v', '1', str(shot)], check=True)
            if not shot.is_file():
                raise RuntimeError(f'No captured frame for {phase}')
        print(f'Captured {target.name}, owner mix: {self.offset is not None}', flush=True)
