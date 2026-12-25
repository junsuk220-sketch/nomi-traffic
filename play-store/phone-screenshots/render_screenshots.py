# -*- coding: utf-8 -*-
"""Render Play Store phone screenshots at 1080x1920 from promo video stills."""

from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent
FRAMES = ROOT / "frames"
ICON = Path(r"c:\nomi-traffic\app\src\main\res\mipmap-xxxhdpi\ic_launcher.png")
W, H = 1080, 1920

FONT_KO = r"C:\Windows\Fonts\malgunbd.ttf"
FONT_KO_REG = r"C:\Windows\Fonts\malgun.ttf"
FONT_EN = r"C:\Windows\Fonts\segoeuib.ttf"
FONT_EN_REG = r"C:\Windows\Fonts\segoeui.ttf"


def font(path, size):
    return ImageFont.truetype(path, size)


def cover(path):
    image = Image.open(path).convert("RGB")
    scale = max(W / image.width, H / image.height)
    resized = image.resize(
        (round(image.width * scale), round(image.height * scale)),
        Image.Resampling.LANCZOS,
    )
    left = (resized.width - W) // 2
    top = (resized.height - H) // 2
    return resized.crop((left, top, left + W, top + H))


def gradient(height, top_alpha, bottom_alpha):
    band = Image.new("L", (1, height))
    pixels = band.load()
    for y in range(height):
        t = y / max(height - 1, 1)
        pixels[0, y] = int(top_alpha + (bottom_alpha - top_alpha) * t)
    return band.resize((W, height))


def wrap(draw, text, face, max_width):
    words = text.split(" ")
    lines = []
    current = ""
    for word in words:
        trial = word if not current else current + " " + word
        if draw.textlength(trial, font=face) <= max_width:
            current = trial
        else:
            if current:
                lines.append(current)
            current = word
    if current:
        lines.append(current)
    return lines


def render(spec):
    base = cover(FRAMES / spec["frame"]).convert("RGBA")
    overlay = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    top = Image.new("RGBA", (W, 620), (8, 14, 22, 255))
    top.putalpha(gradient(620, 210, 0))
    overlay.paste(top, (0, 0), top)
    bottom = Image.new("RGBA", (W, 760), (8, 14, 22, 255))
    bottom.putalpha(gradient(760, 0, 230))
    overlay.paste(bottom, (0, H - 760), bottom)
    canvas = Image.alpha_composite(base, overlay)
    draw = ImageDraw.Draw(canvas)

    ko = spec["lang"] == "KO"
    brand_font = font(FONT_KO if ko else FONT_EN, 34)
    title_font = font(FONT_KO if ko else FONT_EN, 62 if ko else 58)
    spoken_font = font(FONT_KO if ko else FONT_EN, 40 if ko else 38)
    small_font = font(FONT_KO_REG if ko else FONT_EN_REG, 28)
    label_font = font(FONT_KO if ko else FONT_EN, 26)

    icon = Image.open(ICON).convert("RGBA").resize((64, 64), Image.Resampling.LANCZOS)
    canvas.paste(icon, (56, 52), icon)
    draw.text((136, 64), spec["app"], font=brand_font, fill=(255, 255, 255, 255))

    y = 150
    for line in spec["title"]:
        draw.text((56, y), line, font=title_font, fill=(255, 255, 255, 255))
        y += 78

    max_width = W - 144
    wrapped_lines = []
    for line in spec["lines"]:
        wrapped_lines.extend(wrap(draw, line, spoken_font, max_width))
    panel_height = 78 + len(wrapped_lines) * 54 + max(len(spec["lines"]) - 1, 0) * 12 + 78
    panel_top = H - 48 - panel_height
    draw.rounded_rectangle(
        (40, panel_top, W - 40, H - 48),
        radius=32,
        fill=(10, 16, 24, 230),
    )
    draw.text((72, panel_top + 28), spec["label"], font=label_font, fill=(242, 184, 75, 255))

    text_y = panel_top + 78
    for index, line in enumerate(spec["lines"]):
        for wrapped in wrap(draw, line, spoken_font, max_width):
            draw.text((72, text_y), wrapped, font=spoken_font, fill=(255, 255, 255, 255))
            text_y += 54
        if index != len(spec["lines"]) - 1:
            text_y += 12

    draw.text((72, H - 108), spec["foot"], font=small_font, fill=(214, 220, 228, 255))
    out = ROOT / spec["file"]
    canvas.convert("RGB").save(out, "PNG")
    print(out)


SHOTS = [
    {
        "file": "01-ko-what-it-says.png",
        "frame": "bus.png",
        "lang": "KO",
        "app": "교통음성알림",
        "title": ["버스가 몇 분 뒤 오는지", "말로 알려 드립니다"],
        "label": "지금 들리는 안내",
        "lines": ["109번, 109번 버스가 4분 후 도착합니다."],
        "foot": "네이버 지도 · 구글 지도, 쓰던 대로 쓰세요",
    },
    {
        "file": "02-en-what-it-says.png",
        "frame": "bus.png",
        "lang": "EN",
        "app": "Transit Voice Alert",
        "title": ["Hear when your bus", "arrives"],
        "label": "Spoken now",
        "lines": ["Bus 109 arrives in 4 minutes."],
        "foot": "Keep using Naver Map or Google Maps",
    },
    {
        "file": "03-ko-get-off.png",
        "frame": "ride.png",
        "lang": "KO",
        "app": "교통음성알림",
        "title": ["내릴 정류장을", "미리 알려 드립니다"],
        "label": "지금 들리는 안내",
        "lines": [
            "다음 정류장은 종로3가입니다. 내릴 준비하세요.",
            "이번 정류장은 종로3가입니다.",
            "이번 정류장에서 하차하세요.",
        ],
        "foot": "한 정거장 앞에서, 그리고 내릴 때 다시 말합니다",
    },
    {
        "file": "04-en-get-off.png",
        "frame": "ride.png",
        "lang": "EN",
        "app": "Transit Voice Alert",
        "title": ["Hear your stop", "before you get off"],
        "label": "Spoken now",
        "lines": [
            "The next stop is Jongno 3-ga.",
            "This stop is Jongno 3-ga.",
        ],
        "foot": "The stop before, then this stop",
    },
    {
        "file": "05-ko-transfer.png",
        "frame": "transfer.png",
        "lang": "KO",
        "app": "교통음성알림",
        "title": ["내린 뒤 환승과", "열차 시간을 알려 드립니다"],
        "label": "지금 들리는 안내",
        "lines": [
            "이번 역은 종로3가입니다. 1호선으로 환승입니다.",
            "1호선이 3분 후 도착합니다.",
        ],
        "foot": "휴대폰을 다시 열지 않아도 됩니다",
    },
    {
        "file": "06-en-transfer.png",
        "frame": "transfer.png",
        "lang": "EN",
        "app": "Transit Voice Alert",
        "title": ["Get off, then hear", "the next train"],
        "label": "Spoken now",
        "lines": [
            "This stop is Jongno 3-ga. You can transfer to Line 1.",
            "The Line 1 train arrives in 3 minutes.",
        ],
        "foot": "Station names follow the signs",
    },
    {
        "file": "07-ko-dont-run.png",
        "frame": "train.png",
        "lang": "KO",
        "app": "교통음성알림",
        "title": ["뛰어가지 마세요.", "언제 오는지 알려 드립니다"],
        "label": "지금 들리는 안내",
        "lines": ["1호선이 3분 후 도착합니다."],
        "foot": "열차가 몇 분 뒤인지 먼저 들립니다",
    },
    {
        "file": "08-en-dont-run.png",
        "frame": "train.png",
        "lang": "EN",
        "app": "Transit Voice Alert",
        "title": ["Don't run.", "Hear when it arrives"],
        "label": "Spoken now",
        "lines": ["The Line 1 train arrives in 3 minutes."],
        "foot": "The minutes are spoken before you hurry",
    },
]


def main():
    for spec in SHOTS:
        render(spec)


if __name__ == "__main__":
    main()
