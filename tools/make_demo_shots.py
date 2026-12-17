# Makes fictional demo screenshots (made-up names, numbers and shops) for store captures.
# Usage: python tools/make_demo_shots.py <out_dir>
import os
import sys
from PIL import Image, ImageDraw, ImageFont

W, H = 1080, 2220
F = "C:/Windows/Fonts/segoeui.ttf"
FB = "C:/Windows/Fonts/segoeuib.ttf"


def font(size, bold=False):
    return ImageFont.truetype(FB if bold else F, size)


def shot(name, bg, header, header_color, lines, accent=None):
    img = Image.new("RGB", (W, H), bg)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, W, 90], fill=(20, 20, 20))
    d.text((40, 22), "12:41", font=font(40), fill="white")
    d.rectangle([0, 90, W, 290], fill=header_color)
    d.text((60, 150), header, font=font(64, True), fill="white")
    y = 360
    for text, size, bold, color in lines:
        if text == "--":
            d.line([60, y, W - 60, y], fill=(210, 210, 210), width=3)
            y += 40
            continue
        if text.startswith("[BOX]"):
            d.rounded_rectangle([60, y, W - 60, y + 150], 24, fill=accent or (230, 240, 255))
            d.text((100, y + 40), text[5:], font=font(size, bold), fill=color)
            y += 190
            continue
        d.text((60, y), text, font=font(size, bold), fill=color)
        y += int(size * 1.6)
    img.save(name)


def main(out):
    os.makedirs(out, exist_ok=True)
    dark, grey = (30, 30, 30), (110, 110, 110)
    shot(os.path.join(out, "Screenshot_20261215-101500_Bank.png"), (250, 250, 250), "Mobil Şube", (0, 90, 160), [
        ("Havale / EFT Dekontu", 58, True, dark), ("--", 0, 0, 0),
        ("Alıcı", 40, False, grey), ("Deniz Kaya", 52, True, dark),
        ("IBAN", 40, False, grey), ("TR12 0001 0002 0003 0004 0005 06", 48, True, dark),
        ("İşlem Tutarı", 40, False, grey), ("2.450,00 TL", 64, True, (0, 120, 60)),
        ("Açıklama", 40, False, grey), ("Kira – Aralık", 48, False, dark),
        ("--", 0, 0, 0), ("İşlem No: 8841 2207 3390", 40, False, grey),
    ])
    shot(os.path.join(out, "Screenshot_20261216-183000_Messages.png"), (255, 255, 255), "Mesajlar", (60, 60, 60), [
        ("KargoHızlı", 44, True, dark),
        ("[BOX]Kargonuz yola çıktı! 📦", 44, False, dark),
        ("[BOX]Takip No: 7301 5520 9981", 44, True, dark),
        ("[BOX]Sipariş No: 40-118527", 44, False, dark),
        ("Tahmini teslim: 18 Aralık", 42, False, grey),
    ], accent=(232, 236, 245))
    shot(os.path.join(out, "Screenshot_20261210-090000_Recipe.png"), (255, 252, 245), "Mercimek Çorbası", (190, 90, 30), [
        ("Malzemeler", 56, True, dark),
        ("• 1 su bardağı kırmızı mercimek", 44, False, dark), ("• 1 adet soğan", 44, False, dark),
        ("• 1 adet havuç", 44, False, dark), ("• 1 yemek kaşığı tereyağı", 44, False, dark),
        ("• 6 su bardağı sıcak su", 44, False, dark),
        ("Hazırlanışı", 56, True, dark),
        ("Soğanı ve havucu tereyağında kavurun.", 42, False, dark),
        ("Mercimeği ve suyu ekleyip 25 dakika", 42, False, dark), ("pişirin, blenderdan geçirin.", 42, False, dark),
    ])
    shot(os.path.join(out, "Screenshot_20261212-201500_Shop.png"), (255, 255, 255), "ModaSepet", (200, 30, 80), [
        ("Kışlık Mont – Lacivert", 56, True, dark),
        ("[BOX]Kampanya: %30 İndirim", 52, True, (200, 30, 80)),
        ("1.299,90 TL   ", 64, True, dark), ("Beden: S  M  L  XL", 46, False, dark),
        ("Ücretsiz Kargo · Stokta", 42, False, (0, 120, 60)),
        ("[BOX]Sepete Ekle", 56, True, (255, 255, 255)),
    ], accent=(255, 236, 242))
    shot(os.path.join(out, "Screenshot_20261214-071000_Flight.png"), (245, 248, 252), "Boarding Pass", (20, 40, 90), [
        ("IST  →  AMS", 80, True, dark), ("Flight XA 1907 · 19 DEC", 46, False, grey), ("--", 0, 0, 0),
        ("Passenger", 40, False, grey), ("ALEX DEMIR", 52, True, dark),
        ("Seat 14C     Gate B12     Boarding 06:55", 44, True, dark),
        ("[BOX]PNR: X7K9QZ", 56, True, dark),
    ])
    shot(os.path.join(out, "Screenshot_20261211-140000_Map.png"), (255, 255, 255), "Konum", (30, 130, 80), [
        ("Ayşe'nin yeni evi", 56, True, dark),
        ("Adres:", 44, True, dark), ("Moda Mahallesi, Bahariye Caddesi", 46, False, dark),
        ("No: 12 Daire 4, Kadıköy / İstanbul", 46, False, dark),
        ("Posta Kodu: 34710", 44, False, grey),
    ])
    shot(os.path.join(out, "Screenshot_20261208-221000_Meme.png"), (20, 20, 30), "Sohbet", (90, 50, 160), [
        ("[BOX]haha bu çok iyiydi 😂😂", 50, False, (255, 255, 255)),
        ("[BOX]yarın akşam maç var mı?", 50, False, (255, 255, 255)),
    ], accent=(70, 60, 110))


if __name__ == "__main__":
    main(sys.argv[1])
