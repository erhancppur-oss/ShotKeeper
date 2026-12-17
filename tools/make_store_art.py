# Store art: icon 512, feature graphic 1024x500, captioned screenshots 1080x1920.
# Usage: python tools/make_store_art.py   (captures in store/raw/<lang>/NN.png)
import os
from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "store")
TEAL = (14, 124, 123)
AMBER = (255, 200, 69)
FB = "C:/Windows/Fonts/segoeuib.ttf"
F = "C:/Windows/Fonts/segoeui.ttf"

CAPTIONS = {
    "en": ["Every screenshot, sorted", "Find any word inside them", "Swipe to clean up",
           "Keep for 1, 7 or 30 days", "Clear the expired in one tap"],
    "tr": ["Tüm ekran görüntülerin düzenli", "İçlerindeki her kelimeyi bul", "Kaydırarak temizle",
           "1, 7 veya 30 gün sakla", "Süresi dolanları tek dokunuşla sil"],
}


def icon(size):
    s = size / 108.0
    img = Image.new("RGB", (size, size), TEAL)
    d = ImageDraw.Draw(img)
    # 108dp adaptive canvas; the full square is the store icon (Play applies the mask)
    d.rounded_rectangle([35 * s, 28 * s, 69 * s, 80 * s], radius=5 * s, fill="white")
    d.rectangle([41 * s, 35 * s, 63 * s, 71 * s], fill=TEAL)
    for y, w in ((39, 16), (44, 12), (49, 16), (54, 9)):
        d.rectangle([44 * s, y * s, (44 + w) * s, (y + 2.5) * s], fill="white")
    d.ellipse([55 * s, 47 * s, 77 * s, 69 * s], fill=AMBER)
    d.line([66 * s, 51.5 * s, 66 * s, 58 * s], fill=TEAL, width=int(2.4 * s))
    d.line([66 * s, 58 * s, 70.5 * s, 60.6 * s], fill=TEAL, width=int(2.4 * s))
    return img


def feature():
    img = Image.new("RGB", (1024, 500), TEAL)
    d = ImageDraw.Draw(img)
    ic = icon(300)
    mask = Image.new("L", (300, 300), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, 299, 299], 66, fill=255)
    img.paste(ic, (70, 100), mask)
    d.text((420, 150), "ShotKeeper", font=ImageFont.truetype(FB, 84), fill="white")
    d.text((424, 265), "Screenshot organizer & cleaner", font=ImageFont.truetype(F, 40), fill=(220, 245, 243))
    d.text((424, 325), "Offline OCR · Search · Auto timers", font=ImageFont.truetype(F, 34), fill=AMBER)
    return img


def framed(capture, caption):
    W, H = 1080, 1920
    img = Image.new("RGB", (W, H), TEAL)
    d = ImageDraw.Draw(img)
    f = ImageFont.truetype(FB, 72)
    while d.textlength(caption, font=f) > W - 100:
        f = ImageFont.truetype(FB, f.size - 4)
    d.text(((W - d.textlength(caption, font=f)) / 2, 90), caption, font=f, fill="white")
    shot = Image.open(capture).convert("RGB")
    h = H - 300
    w = int(shot.width * h / shot.height)
    shot = shot.resize((w, h), Image.LANCZOS)
    mask = Image.new("L", (w, h), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, w - 1, h - 1], 40, fill=255)
    img.paste(shot, ((W - w) // 2, 260), mask)
    return img


def main():
    icon(512).save(os.path.join(ROOT, "icon-512.png"))
    feature().save(os.path.join(ROOT, "feature-1024x500.png"))
    for lang, caps in CAPTIONS.items():
        src = os.path.join(ROOT, "raw", lang)
        if not os.path.isdir(src):
            continue
        out = os.path.join(ROOT, "screenshots", lang)
        os.makedirs(out, exist_ok=True)
        for i, cap in enumerate(caps, 1):
            p = os.path.join(src, f"{i:02d}.png")
            if os.path.exists(p):
                framed(p, cap).save(os.path.join(out, f"{i:02d}.png"))
    print("ok")


if __name__ == "__main__":
    main()
