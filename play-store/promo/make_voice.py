import os
import subprocess
import wave
from pathlib import Path

out = Path(r"c:\nomi-traffic\play-store\promo\voice")
out.mkdir(parents=True, exist_ok=True)

lines = [
    ("01", "Transit voice alert. Guidance starting."),
    ("02", "About 6 minutes on foot."),
    ("03", "Bus 109 arrives in 4 minutes."),
    ("04", "Bus 109 is now approaching."),
    ("05", "Please board bus 109."),
    ("06", "The next stop is Jongno 3-ga."),
    ("07", "This stop is Jongno 3-ga. You can transfer to Line 1."),
    ("08", "The Line 1 train arrives in 3 minutes."),
    ("09", "This stop is Jongno."),
]

ps = r"""
Add-Type -AssemblyName System.Speech
$s = New-Object System.Speech.Synthesis.SpeechSynthesizer
$s.SelectVoice('Microsoft Zira Desktop')
$s.Rate = 1
$s.Volume = 100
$s.SetOutputToWaveFile($env:VOICE_WAV)
$s.Speak($env:VOICE_TEXT)
$s.Dispose()
"""

for key, text in lines:
    wav = out / f"{key}.wav"
    env = os.environ.copy()
    env["VOICE_WAV"] = str(wav)
    env["VOICE_TEXT"] = text
    subprocess.check_call(["powershell", "-NoProfile", "-Command", ps], env=env)
    with wave.open(str(wav), "rb") as handle:
        duration = handle.getnframes() / float(handle.getframerate())
    print(f"{key} {duration:.2f}s {text}")
