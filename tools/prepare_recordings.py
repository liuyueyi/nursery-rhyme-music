"""Offline preparation of licensed mono PCM samples. See docs/recordings.md."""
from functools import lru_cache
from pathlib import Path
import subprocess
import sys
import wave

import numpy as np

SOURCE = Path(sys.argv[1]) if len(sys.argv) > 1 else Path("build/sources")
OUTPUT = Path("app/src/main/res/raw")
RATE = 48000
NOTES = (60, 62, 64, 65, 67, 69, 71, 72)


@lru_cache(maxsize=2)
def decode(name):
    data = subprocess.check_output([
        "ffmpeg", "-v", "quiet", "-i", str(SOURCE / name),
        "-ac", "1", "-ar", str(RATE), "-f", "f32le", "-"
    ])
    return np.frombuffer(data, dtype="<f4")


def extract(name, start, end, pitch, key, voice):
    x = decode(name)[round(start*RATE):round(end*RATE)].astype(float)
    x -= x.mean()
    plucked = voice in ("key", "guitar")
    if plucked or voice == "violin":
        threshold = .045 if plucked else .19
        onset = np.argmax(np.abs(x) > threshold*np.max(np.abs(x)))
        x = x[max(0, onset-48):]
    # Transpose only by resampling the source. No generated oscillators or looping.
    step = 2**((NOTES[key]-pitch)/12)
    x = np.interp(np.arange(0, len(x)-1, step), np.arange(len(x)), x)
    # Extend short stable passages with phase-matched overlaps before shaping the tail.
    if len(x) < RATE*.81 and not plucked:
        width = 960
        i = len(x)//6
        a = x[i:i+width]
        j = min(range(len(x)-width-480,len(x)-width), key=lambda k: np.mean((a-x[k:k+width])**2))
        f = np.linspace(0,1,width)
        cycle = np.r_[x[j:j+width]*(1-f)+a*f,x[i+width:j]]
        x = np.r_[x[:j],np.tile(cycle, int(np.ceil(RATE/len(cycle))))]
    x = x[:round(RATE * (2.6 if plucked else 1.15))]
    attack = int(RATE * (.0009 if plucked else .009))
    release = min(len(x)//2, int(RATE * (.5 if plucked else .23)))
    x[:attack] *= np.sin(np.linspace(0, np.pi/2, attack))**2
    x[-release:] *= np.cos(np.linspace(0, np.pi/2, release))**2
    if not plucked:
        x *= np.exp(-.57*np.arange(len(x))/RATE)
    # Keep the reed's bright upper partials at a gentler level than the flute.
    rms = np.sqrt(np.mean(x[:RATE//3]**2))
    level = dict(key=.146, guitar=.142, violin=.116, suona=.081, dizi=.12, xiao=.124)[voice]
    x *= min(.83/np.max(np.abs(x)), level/rms)
    with wave.open(str(OUTPUT / f"{voice}{key+1}.wav"), "wb") as wav:
        wav.setparams((1, 2, RATE, 0, "NONE", "not compressed"))
        wav.writeframes(np.round(32767*x).astype("<i2").tobytes())


# Each set lists the source and measured fractional MIDI pitch in C4..C5 order.
for key, (note, pitch) in enumerate(zip(
    ["C4","D4","E4","F#4","F#4","G#4","A#4","C5"],
    [60.05,62.01,64.02,66.01,66.01,67.99,70.01,72.05]
)):
    extract(f"new_JHPiano_NoSus_Close_{note}_vl3_rr1.wav", 0, 3, pitch, key, "key")

for key, (start, pitch) in enumerate([
    (0,59.85), (15.7,61.87), (30.9,63.83), (40.1,64.87),
    (55.6,66.94), (72.7,68.93), (87.45,71.02), (0,71.82)
]):
    span = "C4B4" if key < 7 else "C5Gb5"
    extract(f"iowa_Guitar.mf.sulB.{span}.mono.aif", start, start+3, pitch, key, "guitar")

for key, (start, pitch) in enumerate([
    (12.5,60.15), (32.5,61.87), (51.8,63.92), (62.0,64.96),
    (71.9,66.70), (93.9,68.64), (113.9,71.33), (1.6,72.47)
]):
    span = "B3B4" if key < 7 else "C5G5"
    extract(f"Violin.arco.mf.sulG.{span}.aiff", start, start+1.55, pitch, key, "violin")

# FolkMusic: file, stable interval in seconds, measured MIDI pitch.
winds = {
    "suona": [
        (1013,2.35,2.56,64.04)]*3 + [(1133,1.23,1.58,65.32),
        (358,2.49,2.96,67.27), (250,2.72,2.99,69.00),
        (1127,.89,1.48,71.03), (1128,1.731,1.954,72.36)],
    "dizi": [
        (1293,.265,.47,62.34)]*2 + [(1293,.53,.74,64.54),
        (377,2.67,2.875,65.28), (1293,.83,1.10,67.32),
        ("fs108.mp3",13.68,14.70,69.17), ("fs108.mp3",2.25,3.04,71.23), (579,.12,1.22,72.11)],
    "xiao": [
        (641,2.11,2.54,61.00)]*2 + [(1011,.39,.94,63.83),
        (1013,.15,1.14,64.74), (64,.27,1.53,66.81), (1010,.35,1.47,68.80),
        (637,1.16,1.76,71.02), (1015,.36,1.20,71.82)]
}
for voice, notes in winds.items():
    prefix = "dongxiao" if voice == "xiao" else voice
    for key,(number,start,end,pitch) in enumerate(notes):
        extract(number if isinstance(number,str) else f"{prefix}_{number}.wav",start,end,pitch,key,voice)

