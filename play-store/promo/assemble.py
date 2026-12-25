import subprocess
from pathlib import Path

ff = r"C:\Users\leejunseok\AppData\Local\Programs\Python\Python311\Lib\site-packages\imageio_ffmpeg\binaries\ffmpeg-win-x86_64-v7.1.exe"
root = Path(r"c:\nomi-traffic\play-store\promo")
downloads = Path.home() / "Downloads"
clips = [
    downloads / "Man_walking_on_Seoul_sidewalk_b88d9d1e.mp4",
    downloads / "Man_walking_on_sidewalk_16417593.mp4",
    downloads / "Man_boarding_city_bus_d899e0ea.mp4",
    downloads / "Man_entering_subway_station_ae98f955.mp4",
]
voices = [
    (0.25, root / "voice" / "01.wav"),
    (3.90, root / "voice" / "02.wav"),
    (8.20, root / "voice" / "03.wav"),
    (11.45, root / "voice" / "04.wav"),
    (16.20, root / "voice" / "05.wav"),
    (19.00, root / "voice" / "06.wav"),
    (24.20, root / "voice" / "07.wav"),
    (28.95, root / "voice" / "08.wav"),
    (32.05, root / "voice" / "09.wav"),
]
duration = 36

ass = root / "captions.ass"
ass.write_text(
    """[Script Info]
ScriptType: v4.00+
PlayResX: 720
PlayResY: 1280
WrapStyle: 0

[V4+ Styles]
Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV, Encoding
Style: Line,Segoe UI,46,&H00FFFFFF,&H000000FF,&H00000000,&H96000000,-1,0,0,0,100,100,0,0,3,10,0,5,48,48,0,1
Style: Banner,Segoe UI,34,&H00FFFFFF,&H000000FF,&H00000000,&H96000000,-1,0,0,0,100,100,0,0,3,8,0,8,28,28,56,1

[Events]
Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text
Dialogue: 1,0:00:00.00,0:00:36.00,Banner,,0,0,0,,Use Google Maps or Naver Map as usual.\\NHear the bus and transfer alerts.
Dialogue: 0,0:00:00.25,0:00:03.80,Line,,0,0,0,,Transit voice alert.\\NGuidance starting.
Dialogue: 0,0:00:03.90,0:00:06.20,Line,,0,0,0,,About 6 minutes on foot.
Dialogue: 0,0:00:08.20,0:00:11.35,Line,,0,0,0,,Bus 109 arrives in 4 minutes.
Dialogue: 0,0:00:11.45,0:00:14.35,Line,,0,0,0,,Bus 109 is now approaching.
Dialogue: 0,0:00:16.20,0:00:18.90,Line,,0,0,0,,Please board bus 109.
Dialogue: 0,0:00:19.00,0:00:21.80,Line,,0,0,0,,The next stop is Jongno 3-ga.
Dialogue: 0,0:00:24.20,0:00:28.85,Line,,0,0,0,,This stop is Jongno 3-ga.\\NYou can transfer to Line 1.
Dialogue: 0,0:00:28.95,0:00:31.90,Line,,0,0,0,,The Line 1 train arrives\\Nin 3 minutes.
Dialogue: 0,0:00:32.05,0:00:35.40,Line,,0,0,0,,This stop is Jongno.
""",
    encoding="utf-8",
)

inputs = []
for clip in clips:
    inputs += ["-i", str(clip)]
for _, wav in voices:
    inputs += ["-i", str(wav)]

video_parts = [
    f"[{i}:v]scale=720:1280,setsar=1,fps=24,format=yuv420p[v{i}]" for i in range(4)
]
video = ";".join(video_parts) + ";" + "".join(f"[v{i}]" for i in range(4)) + "concat=n=4:v=1:a=0[vcat]"
video += ";[vcat]tpad=stop_mode=clone:stop_duration=4[vpad]"

audio_parts = [f"anullsrc=r=48000:cl=stereo,atrim=0:{duration},asetpts=PTS-STARTPTS[abase]"]
mix_labels = ["[abase]"]
for index, (start, _) in enumerate(voices):
    src = 4 + index
    delay = int(round(start * 1000))
    label = f"a{index}"
    audio_parts.append(
        f"[{src}:a]aresample=48000,aformat=channel_layouts=stereo,adelay={delay}|{delay},apad,atrim=0:{duration}[{label}]"
    )
    mix_labels.append(f"[{label}]")
audio = ";".join(audio_parts) + ";" + "".join(mix_labels) + f"amix=inputs={len(mix_labels)}:normalize=0:dropout_transition=0[aout]"
filter_complex = video + ";" + audio + ";[vpad]subtitles=captions.ass[vout]"

out = root / "jongno-tourist-en.mp4"
cmd = [
    ff, "-y", "-hide_banner",
    *inputs,
    "-filter_complex", filter_complex,
    "-map", "[vout]", "-map", "[aout]",
    "-c:v", "libx264", "-pix_fmt", "yuv420p", "-preset", "medium", "-crf", "18",
    "-c:a", "aac", "-b:a", "160k",
    "-movflags", "+faststart",
    "-t", str(duration),
    str(out),
]
subprocess.check_call(cmd, cwd=str(root))
print(out, out.stat().st_size)
