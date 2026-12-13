"""Original sound design for Ancient Discoveries, Forgemaster vault, 2026.

All four sounds are synthesized here from seeded noise and oscillators. No source
recordings, third-party samples or models. Regenerate using Python 3, NumPy, SciPy
and FFmpeg with libvorbis. The game needs only the resulting mono Ogg files.
"""
from pathlib import Path
import subprocess

import numpy as np
from scipy.signal import butter, sosfilt

RATE = 44100
DEST = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/examplemod/sounds/entity/vault'


class Sound:
    def __init__(self, duration, seed):
        self.t = np.arange(round(RATE * duration)) / RATE
        self.rng = np.random.default_rng(seed)
        self.mix = np.zeros_like(self.t)

    def band(self, low, high):
        filt = butter(2, (low, high), fs=RATE, btype='bandpass', output='sos')
        signal = sosfilt(filt, self.rng.standard_normal(len(self.t)))
        return signal / np.std(signal)

    def sweep(self, hz):
        return np.sin(2 * np.pi / RATE * np.cumsum(hz))

    def strike(self, start, decay, gain, low, high, attack=.001):
        t = np.maximum(self.t - start, 0)
        self.mix += gain * self.band(low, high) * (1 - np.exp(-t / attack)) * np.exp(-t / decay)

    def write(self, name, rms):
        # Sparse early reflections from the masonry. Fade to silence before the next cue.
        dry = self.mix.copy()
        for seconds, gain in ((.019, .13), (.037, -.085), (.059, .064), (.081, -.04)):
            delay = round(seconds * RATE)
            self.mix[delay:] += gain * dry[:-delay]
        self.mix *= np.clip((self.t[-1] - self.t) / .042, 0, 1)
        self.mix *= np.clip(self.t / .001, 0, 1)
        audio = np.tanh(self.mix / np.std(self.mix) * .27)
        audio *= min(.74 / max(abs(audio)), 10 ** (rms / 20) / np.std(audio))
        subprocess.run([
            'ffmpeg', '-loglevel', 'error', '-y', '-f', 'f32le', '-ac', '1', '-ar', str(RATE),
            '-i', '-', '-fflags', '+bitexact', '-flags:a', '+bitexact', '-c:a', 'libvorbis',
            '-q:a', '5', str(DEST / f'{name}.ogg')
        ], input=audio.astype('<f4').tobytes(), check=True)


def intake():
    s = Sound(1.04, 1901)
    t = s.t
    # The heavy hinge lifts, then each leather fold flexes in succession.
    s.strike(.005, .085, .42, 70, 190)
    s.strike(.035, .045, .24, 330, 650)
    air = np.interp(t, [0, .11, .63, .8, 1.02], [0, .13, 1, .85, 0])
    s.mix += air * (.24 * s.band(115, 420) + .09 * s.band(680, 2150))
    flex = .015 * s.band(3, 26)
    for i, onset in enumerate((.046, .248, .42, .57, .706, .823)):
        x = np.maximum(t - onset, 0)
        pulse = np.exp(-x / .07) * (1 - np.exp(-x / .009))
        tone = (114 + 7 * i + 94 * np.exp(-x / .043)) * (1 + flex)
        grain = s.sweep(tone) + .65 * s.sweep(tone * 2.14) + .31 * s.sweep(tone * 3.03)
        s.mix += pulse * grain * (.37 + .06 * s.band(8, 73))
        s.strike(onset, .034, .11, 530, 1470, .007)
    s.strike(.876, .045, .32, 91, 260)
    s.write('intake', -18)


def groan():
    s = Sound(1.18, 1902)
    t = s.t
    # The grate bows against its ratchet. Detuned plates strain past one another.
    swell = np.interp(t, [0, .14, .45, .81, 1.05, 1.17], [0, .38, .57, .83, 1, 0])
    rate = 77 + 33 * t + 64 * t * t + 2.5 * s.band(3, 14)
    for ratio, gain in ((1, .62), (1.052, .45), (2.31, .29), (3.76, .18), (6.34, .09)):
        slip = .006 * s.band(8, 63)
        s.mix += swell * gain * (1 + .2 * s.band(2, 16)) * s.sweep(rate * ratio * (1 + slip))
    s.mix += swell * (.19 * s.band(85, 370) + .09 * s.band(650, 1890))
    for at in (.01, .31, .56, .75, .915, 1.053):
        s.strike(at, .064, .22, 180, 410)
        s.strike(at, .021, .12, 890, 3400)
    s.write('groan', -17)


def impact():
    s = Sound(.53, 1903)
    t = s.t
    # Body of the blow, ringing modes of the plate and grit skittering away.
    s.strike(.002, .077, .55, 65, 186)
    s.strike(.006, .036, .42, 340, 1210)
    s.strike(.002, .018, .41, 1500, 6100)
    s.mix += s.sweep(57 + 136 * np.exp(-t / .029)) * np.exp(-t / .105)
    for freq, gain in ((246, .54), (374, .29), (662, .23), (1061, .13), (1645, .10)):
        s.mix += gain * np.sin(2 * np.pi * freq * t) * np.exp(-t / .165)
    for at in (.077, .145, .19, .264, .34):
        s.strike(at, .019, .18 * np.exp(-at / .18), 435, 3360)
    s.write('impact', -15.5)


def release():
    s = Sound(.48, 1904)
    t = s.t
    # A valve snaps open. Air thins and drops in pitch as the pressure equalizes.
    s.strike(.002, .029, .4, 220, 690)
    s.strike(.008, .027, .24, 1220, 4050)
    s.strike(.023, .113, .38, 2250, 8100, .008)
    s.strike(.027, .138, .31, 630, 2450, .021)
    s.strike(.035, .105, .21, 230, 520, .026)
    s.mix += .105 * s.sweep(1580 - 1710 * t + 25 * s.band(15, 44)) * np.exp(-t / .109)
    s.write('release', -19)


if __name__ == '__main__':
    DEST.mkdir(parents=True, exist_ok=True)
    intake()
    groan()
    impact()
    release()
