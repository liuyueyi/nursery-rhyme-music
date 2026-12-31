"""Report candidate C4/D4 intervals for manual review. Does not change the bank."""
from pathlib import Path
import math
import subprocess
import sys
import wave
import numpy as np


def read(path):
    try:
        with wave.open(str(path)) as w:
            if w.getsampwidth() == 2:
                samples = np.frombuffer(w.readframes(w.getnframes()), "<i2")
                return samples.reshape(-1, w.getnchannels()).mean(axis=1), w.getframerate()
    except wave.Error:
        pass
    raw = subprocess.check_output(["ffmpeg", "-v", "error", "-i", str(path),
                                   "-ac", "1", "-ar", "24000", "-f", "f32le", "-"])
    return np.frombuffer(raw, "<f4"), 24000


def matches(frame, rate, hz):
    # Require the pitch to explain most energy and reject octave-only partials.
    a = abs(np.fft.rfft(frame * np.hanning(len(frame)), rate))[:6000]
    if a.max() == 0:
        return False
    peaks = np.where((a[1:-1] > a[:-2]) & (a[1:-1] >= a[2:])
                     & (a[1:-1] > .08*a.max()))[0]+1
    for p in peaks[np.argsort(-a[peaks])[:6]]:
        harmonic = round(p/hz)
        if harmonic < 1 or abs(1200*math.log2(p/harmonic/hz)) > 50:
            continue
        base = p/harmonic
        order = np.rint(peaks/base).astype(int)
        good = (order > 0) & (abs(peaks-order*base) < 12)
        h = np.unique(order[good])
        if len(h) and np.gcd.reduce(h) == 1 and (1 in h or len(h) >= 3):
            if np.sum(a[peaks[good]]**2) > .80*np.sum(a[peaks]**2):
                return True
    return False


def scan(path):
    x, rate = read(path)
    hop, width = rate//25, rate//8
    targets = [('C4', 261.626), ('D4', 293.665)]
    for name, hz in targets:
        start = None
        for i in range(0, len(x)+hop, hop):
            if i+width <= len(x) and matches(x[i:i+width], rate, hz):
                if start is None:
                    start = i
            elif start is not None:
                if i-start >= 3*hop:
                    print(path.name, name, f"{start/rate:.3f}-{(i-hop+width)/rate:.3f}s")
                start = None


if __name__ == "__main__":
    if len(sys.argv) > 1:
        paths = map(Path, sys.argv[1:])
    else:
        paths = sorted(f for f in Path("build/sources").iterdir()
                       if f.suffix == ".mp3" or (f.suffix == ".wav" and
                                                 f.stem.startswith(("suona_", "dizi_"))))
    for source in paths:
        scan(source)
