"""Render the same phrase in each recorded voice without recording a device."""
from pathlib import Path
import subprocess
import wave
import numpy as np

rate = 48000
raw = Path("app/src/main/res/raw")
preview = []
for voice in ("key","guitar","violin","suona","dizi","xiao"):
    take = np.zeros(4*rate)
    beat = round(.375*rate)
    for i, note in enumerate("1231345"):
        with wave.open(str(raw / f"{voice}{note}.wav"), "rb") as f:
            assert f.getframerate() == rate and f.getnchannels() == 1
            x = np.frombuffer(f.readframes(f.getnframes()),dtype="<i2").astype(float)
        if voice not in ("key","guitar") and i < 6:
            stop = beat
        elif voice == "key" and i == 0:
            stop = 3*beat
        else:
            stop = len(x)
        end = min(len(x),stop+round(.035*rate))
        x[stop:end] *= np.linspace(1,0,end-stop)
        pos = i*beat
        length = min(end,len(take)-pos)
        take[pos:pos+length] += .76*x[:length]
    take[-rate//3:] *= np.linspace(1,0,len(take[-rate//3:]))
    preview.append(take)
subprocess.run(["ffmpeg","-loglevel","error","-y","-f","s16le","-ar",str(rate),"-ac","1",
                "-i","-","-b:a","160k","dist/instruments.mp3"],check=True,
               input=np.clip(np.concatenate(preview),-32768,32767).astype("<i2").tobytes())
