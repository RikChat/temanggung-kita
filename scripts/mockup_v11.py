#!/usr/bin/env python3
"""Mockup render tiruan UI Temanggung Kita v1.1.0 (3 layar).
Bukan screenshot perangkat — digambar dengan PIL mengikuti desain aplikasi."""
from PIL import Image, ImageDraw, ImageFont
import math

CREAM = (244, 241, 232)
SURFACE = (255, 253, 247)
GREEN = (30, 91, 74)
SAGE = (143, 174, 155)
SAGE_BG = (220, 232, 221)
MUSTARD = (227, 179, 76)
INK = (32, 36, 31)
MUTED = (107, 114, 104)
OUTLINE = (201, 194, 174)
RED_BG = (249, 222, 220)
RED_TX = (140, 29, 24)
BLUE_BG = (220, 233, 247)
BLUE_TX = (29, 78, 121)
YEL_BG = (246, 227, 180)
YEL_TX = (107, 78, 5)
GRN_BG = (211, 232, 210)
GRN_TX = (30, 91, 46)

REG = "/usr/share/fonts/truetype/noto/NotoSans-Regular.ttf"
BOLD = "/usr/share/fonts/truetype/noto/NotoSans-Bold.ttf"


def font(size, bold=False):
    return ImageFont.truetype(BOLD if bold else REG, size)


def rr(d, box, radius, fill=None, outline=None, width=1):
    d.rounded_rectangle(box, radius=radius, fill=fill, outline=outline, width=width)


def text(d, xy, s, size=28, color=INK, bold=False, anchor="la"):
    d.text(xy, s, font=font(size, bold), fill=color, anchor=anchor)


def wrap(d, s, size, max_w, bold=False):
    words, lines, cur = s.split(), [], ""
    f = font(size, bold)
    for w in words:
        trial = (cur + " " + w).strip()
        if d.textlength(trial, font=f) <= max_w:
            cur = trial
        else:
            lines.append(cur)
            cur = w
    if cur:
        lines.append(cur)
    return lines


def logo(d, cx, cy, r):
    # Pin hijau tua
    d.pieslice([cx - r, cy - r, cx + r, cy + r], 180, 360, fill=GREEN)
    d.polygon([(cx - r, cy), (cx + r, cy), (cx, cy + r * 1.9)], fill=GREEN)
    d.ellipse([cx - r * 0.62, cy - r * 0.62, cx + r * 0.62, cy + r * 0.62], fill=CREAM)
    d.ellipse([cx + r * 0.05, cy - r * 0.5, cx + r * 0.45, cy - r * 0.1], fill=MUSTARD)
    d.polygon([(cx - r * 0.45, cy + r * 0.42), (cx - r * 0.05, cy - r * 0.25),
               (cx + r * 0.18, cy + r * 0.1), (cx + r * 0.32, cy - r * 0.05),
               (cx + r * 0.5, cy + r * 0.42)], fill=SAGE)
    d.polygon([(cx - r * 0.45, cy + r * 0.42), (cx - r * 0.05, cy - r * 0.25),
               (cx + r * 0.05, cy - r * 0.05), (cx - r * 0.15, cy + r * 0.42)], fill=GREEN)


def pill(d, x, y, s, bg, tx, size=21, pad=14, h=38):
    w = d.textlength(s, font=font(size, True)) + pad * 2
    rr(d, [x, y, x + w, y + h], 10, fill=bg)
    text(d, (x + pad, y + h / 2), s, size, tx, True, anchor="lm")
    return w


def chip(d, x, y, s, selected=False, h=52):
    w = d.textlength(s, font=font(26, selected)) + 40
    rr(d, [x, y, x + w, y + h], h // 2,
       fill=GREEN if selected else SURFACE,
       outline=GREEN if selected else OUTLINE, width=2)
    text(d, (x + w / 2, y + h / 2), s, 26,
         (255, 255, 255) if selected else INK, selected, anchor="mm")
    return w


def action_pill(d, x, y, s, active=False, h=52):
    w = d.textlength(s, font=font(24, active)) + 44
    rr(d, [x, y, x + w, y + h], h // 2,
       fill=SAGE_BG if active else SURFACE,
       outline=GREEN if active else OUTLINE, width=2)
    text(d, (x + w / 2, y + h / 2), s, 24, GREEN if active else INK, active, anchor="mm")
    return w


def photo_scene(d, box):
    x0, y0, x1, y1 = box
    # Langit
    for i in range(int(y1 - y0)):
        t = i / (y1 - y0)
        c = (int(190 - 60 * t), int(215 - 55 * t), int(225 - 60 * t))
        d.line([(x0, y0 + i), (x1, y0 + i)], fill=c)
    # Gunung
    d.polygon([(x0 + 60, y1), ((x0 + x1) / 2, y0 + 40), (x1 - 80, y1)], fill=(110, 145, 125))
    d.polygon([(x0, y1), (x0 + 190, y0 + 110), (x0 + 380, y1)], fill=(80, 120, 95))
    d.polygon([(x1 - 360, y1), (x1 - 150, y0 + 130), (x1, y1)], fill=(70, 110, 88))
    # Jalan
    d.polygon([(x0 + 150, y1), ((x0 + x1) / 2 - 30, y1 - 90),
               ((x0 + x1) / 2 + 60, y1 - 90), (x1 - 120, y1)], fill=(90, 92, 90))
    d.line([((x0 + x1) / 2 + 15, y1 - 88), ((x0 + x1) / 2 - 20, y1)],
           fill=(240, 240, 230), width=5)
    # Pohon tumbang melintang
    d.line([(x0 + 90, y1 - 70), (x1 - 160, y1 - 130)], fill=(95, 70, 45), width=16)
    for t in range(6):
        px = x0 + 130 + t * 70
        py = y1 - 78 - t * 9
        d.ellipse([px - 42, py - 52, px + 42, py + 30], fill=(60, 105, 70))


def bottom_nav(d, x, y, w, active):
    d.rectangle([x, y, x + w, y + 150], fill=CREAM)
    d.line([(x, y), (x + w, y)], fill=(221, 214, 194), width=2)
    labels = ["Beranda", "Peta", "Posting", "Notifikasi", "Profil"]
    slot = w / 5
    for i, label in enumerate(labels):
        cx = x + slot * i + slot / 2
        if label == "Posting":
            d.ellipse([cx - 52, y - 46, cx + 52, y + 58], fill=GREEN)
            d.line([(cx - 22, y + 6), (cx + 22, y + 6)], fill=(255, 255, 255), width=7)
            d.line([(cx, y - 16), (cx, y + 28)], fill=(255, 255, 255), width=7)
            text(d, (cx, y + 92), label, 24, MUTED, anchor="ma")
            continue
        sel = label == active
        if sel:
            rr(d, [cx - 56, y + 16, cx + 56, y + 66], 25, fill=SAGE_BG)
        col = GREEN if sel else MUTED
        # Ikon sederhana
        if label == "Beranda":
            d.polygon([(cx - 20, y + 44), (cx, y + 24), (cx + 20, y + 44)], outline=col, width=4)
            d.rectangle([cx - 14, y + 42, cx + 14, y + 60], outline=col, width=4)
        elif label == "Peta":
            d.ellipse([cx - 15, y + 22, cx + 15, y + 52], outline=col, width=4)
            d.polygon([(cx - 12, y + 46), (cx + 12, y + 46), (cx, y + 64)], fill=col)
            d.ellipse([cx - 5, y + 32, cx + 5, y + 42], fill=col)
        elif label == "Notifikasi":
            d.pieslice([cx - 17, y + 20, cx + 17, y + 54], 180, 360, outline=col, width=4)
            d.line([(cx - 17, y + 38), (cx - 17, y + 54)], fill=col, width=4)
            d.line([(cx + 17, y + 38), (cx + 17, y + 54)], fill=col, width=4)
            d.line([(cx - 21, y + 56), (cx + 21, y + 56)], fill=col, width=4)
            d.ellipse([cx - 5, y + 60, cx + 5, y + 70], fill=col)
            # Badge
            d.ellipse([cx + 12, y + 12, cx + 42, y + 42], fill=(179, 38, 30))
            text(d, (cx + 27, y + 27), "3", 20, (255, 255, 255), True, anchor="mm")
        else:
            d.ellipse([cx - 11, y + 22, cx + 11, y + 44], outline=col, width=4)
            d.arc([cx - 20, y + 42, cx + 20, y + 74], 180, 360, fill=col, width=4)
        text(d, (cx, y + 82), label, 24, col, sel, anchor="ma")


def phone(canvas, x, y, w=760, h=1560):
    d = ImageDraw.Draw(canvas)
    # Bayangan + bingkai
    rr(d, [x + 10, y + 16, x + w + 10, y + h + 16], 64, fill=(205, 205, 195))
    rr(d, [x, y, x + w, y + h], 64, fill=(35, 37, 35))
    rr(d, [x + 14, y + 14, x + w - 14, y + h - 14], 52, fill=CREAM)
    # Kamera punch-hole
    d.ellipse([x + w / 2 - 13, y + 34, x + w / 2 + 13, y + 60], fill=(20, 20, 20))
    text(d, (x + 52, y + 34), "9:20", 27, INK, True)
    return d, x + 14, y + 14, w - 28, h - 28


def header(d, x, y, w, title="Temanggung Kita", sub="Temanggung"):
    logo(d, x + 62, y + 96, 34)
    text(d, (x + 118, y + 66), title, 40, INK, True)
    d.ellipse([x + 120, y + 124, x + 138, y + 142], outline=MUTED, width=3)
    text(d, (x + 146, y + 118), sub, 26, MUTED)
    # Cari + lonceng
    cx = x + w - 150
    d.ellipse([cx - 20, y + 76, cx + 20, y + 116], outline=INK, width=5)
    d.line([(cx + 15, y + 111), (cx + 34, y + 130)], fill=INK, width=6)
    bx = x + w - 62
    d.pieslice([bx - 21, y + 72, bx + 21, y + 114], 180, 360, outline=INK, width=5)
    d.line([(bx - 21, y + 94), (bx - 21, y + 114)], fill=INK, width=5)
    d.line([(bx + 21, y + 94), (bx + 21, y + 114)], fill=INK, width=5)
    d.line([(bx - 26, y + 118), (bx + 26, y + 118)], fill=INK, width=5)
    d.ellipse([bx - 6, y + 122, bx + 6, y + 134], fill=INK)
    d.ellipse([bx + 8, y + 58, bx + 40, y + 90], fill=(179, 38, 30))
    text(d, (bx + 24, y + 74), "3", 21, (255, 255, 255), True, anchor="mm")


def screen_home(canvas, px, py):
    d, x, y, w, h = phone(canvas, px, py)
    header(d, x, y, w)
    cy = y + 176
    text(d, (x + 36, cy), "Kecamatan", 29, INK, True)
    cy += 48
    cx = x + 36
    for label, sel in [("Semua", True), ("Parakan", False), ("Kranggan", False),
                       ("Bulu", False)]:
        cx += chip(d, cx, cy, label, sel) + 14
    cy += 78
    text(d, (x + 36, cy), "Category", 29, INK, True)
    cy += 48
    cx = x + 36
    for label, sel in [("Semua", True), ("Kejadian", False), ("Info Warga", False),
                       ("Tanya Jawab", False)]:
        cx += chip(d, cx, cy, label, sel) + 14
    cy += 92
    # Kartu 1 darurat
    card_x, card_w = x + 32, w - 64
    rr(d, [card_x, cy + 6, card_x + card_w, cy + 660], 40, fill=(225, 220, 205))
    rr(d, [card_x, cy, card_x + card_w, cy + 654], 40, fill=SURFACE)
    ix = card_x + 32
    pill(d, ix, cy + 28, "DARURAT • BULU • 12 mnt lalu", RED_BG, RED_TX)
    ty = cy + 84
    for line in wrap(d, "Pohon Tumbang di Jalur Bulu - Parakan (Menutup Sebagian Jalan)",
                     35, card_w - 64, True):
        text(d, (ix, ty), line, 35, INK, True)
        ty += 46
    photo_scene(d, (ix, ty + 8, card_x + card_w - 32, ty + 200))
    # mask sudut foto (sederhana: garis krem)
    py2 = ty + 224
    pill(d, ix, py2, "AKTIF", YEL_BG, YEL_TX)
    py2 += 54
    for line in wrap(d, "Satu lajur tertutup pohon tumbang dekat tikungan Bulu. Warga gotong royong memotong dahan.",
                     27, card_w - 64)[:3]:
        text(d, (ix, py2), line, 27, INK)
        py2 += 38
    py2 += 12
    ax = ix
    ax += action_pill(d, ax, py2, "Masih Terjadi (14)", True) + 14
    ax += action_pill(d, ax, py2, "Sudah Beres") + 14
    action_pill(d, ax, py2, "6 Komentar")
    cy += 686
    # Kartu 2 info warga (terpotong nav)
    rr(d, [card_x, cy + 6, card_x + card_w, cy + 420], 40, fill=(225, 220, 205))
    rr(d, [card_x, cy, card_x + card_w, cy + 414], 40, fill=SURFACE)
    pill(d, ix, cy + 28, "INFO WARGA • PARAKAN • 1 jam lalu", BLUE_BG, BLUE_TX)
    ty = cy + 84
    for line in wrap(d, "Pasar Parakan Ramai Lancar & Update Harga Cabai",
                     35, card_w - 64, True):
        text(d, (ix, ty), line, 35, INK, True)
        ty += 46
    for line in wrap(d, "Cabai rawit turun ke 35rb/kg, antrean parkir normal. "
                        "Petugas Dishub berjaga.", 27, card_w - 64):
        text(d, (ix, ty), line, 27, INK)
        ty += 38
    pill(d, ix, ty + 10, "TERVERIFIKASI", GRN_BG, GRN_TX)
    bottom_nav(d, x, y + h - 150, w, "Beranda")


def screen_map(canvas, px, py):
    d, x, y, w, h = phone(canvas, px, py)
    header(d, x, y, w, "Peta & Fasilitas", "Kejadian & fasilitas warga")
    cy = y + 176
    cx = x + 36
    cx += chip(d, cx, cy, "Kejadian Aktif (5)", True) + 14
    chip(d, cx, cy, "Fasilitas (12)", True)
    cy += 76
    cx = x + 36
    for label, sel in [("Semua Jenis", True), ("Tempat Ibadah", False),
                       ("Air Minum Gratis", False)]:
        cx += chip(d, cx, cy, label, sel) + 14
    cy += 84
    # Peta skematik
    mx, mw, mh = x + 32, w - 64, 560
    rr(d, [mx, cy, mx + mw, cy + mh], 40, fill=(231, 238, 223))
    d.polygon([(mx + 20, cy + mh - 60), (mx + 170, cy + 180), (mx + 330, cy + mh - 60)],
              fill=(143, 174, 155, 120))
    d.polygon([(mx, cy + 260), (mx + 110, cy + 50), (mx + 260, cy + 260)],
              fill=(170, 195, 175))
    d.ellipse([mx + mw - 110, cy + 40, mx + mw - 50, cy + 100], fill=MUSTARD)
    roads = [((150, 300), (360, 320)), ((360, 320), (540, 400)), ((360, 320), (420, 180)),
             ((420, 180), (560, 230)), ((150, 300), (170, 170)), ((170, 170), (230, 90)),
             ((360, 320), (330, 460)), ((540, 400), (620, 450))]
    for (ax, ay), (bx, by) in roads:
        d.line([(mx + ax, cy + ay), (mx + bx, cy + by)], fill=(255, 255, 255), width=13)
        d.line([(mx + ax, cy + ay), (mx + bx, cy + by)], fill=OUTLINE, width=3)
    towns = [(150, 300), (360, 320), (540, 400), (420, 180), (170, 170), (230, 90),
             (330, 460), (620, 450), (560, 230), (250, 420)]
    for tx, ty in towns:
        d.ellipse([mx + tx - 10, cy + ty - 10, mx + tx + 10, cy + ty + 10],
                  fill=(255, 255, 255), outline=GREEN, width=4)
    for tx, ty, col in [(185, 285, (179, 38, 30)), (395, 300, MUSTARD), (455, 205, MUSTARD)]:
        d.ellipse([mx + tx - 20, cy + ty - 20, mx + tx + 20, cy + ty + 20],
                  fill=col, outline=(255, 255, 255), width=5)
        d.ellipse([mx + tx - 6, cy + ty - 6, mx + tx + 6, cy + ty + 6], fill=(255, 255, 255))
    for tx, ty in [(330, 350), (500, 260), (215, 200), (580, 420)]:
        d.ellipse([mx + tx - 17, cy + ty - 17, mx + tx + 17, cy + ty + 17],
                  fill=GREEN, outline=(255, 255, 255), width=5)
        d.ellipse([mx + tx - 5, cy + ty - 5, mx + tx + 5, cy + ty + 5], fill=CREAM)
    # Legenda
    lx, ly = mx + 24, cy + mh - 138
    rr(d, [lx, ly, lx + 250, ly + 114], 22, fill=(255, 255, 255))
    for i, (col, label) in enumerate([((179, 38, 30), "Darurat"),
                                      (MUSTARD, "Kejadian aktif"),
                                      (GREEN, "Fasilitas")]):
        yy = ly + 24 + i * 34
        d.ellipse([lx + 20, yy - 9, lx + 38, yy + 9], fill=col)
        text(d, (lx + 52, yy), label, 23, INK, anchor="lm")
    text(d, (mx + mw - 24, cy + 20), "Peta skematik", 22, (90, 107, 94), anchor="ra")
    cy += mh + 30
    text(d, (x + 36, cy), "Titik Fasilitas (12)", 31, INK, True)
    bw = d.textlength("+ Tambah Titik", font=font(25, True)) + 44
    rr(d, [x + w - 36 - bw, cy - 8, x + w - 36, cy + 48], 28, fill=GREEN)
    text(d, (x + w - 36 - bw / 2, cy + 20), "+ Tambah Titik", 25,
         (255, 255, 255), True, anchor="mm")
    cy += 76
    # Kartu fasilitas
    card_x, card_w = x + 32, w - 64
    rr(d, [card_x, cy + 6, card_x + card_w, cy + 330], 40, fill=(225, 220, 205))
    rr(d, [card_x, cy, card_x + card_w, cy + 324], 40, fill=SURFACE)
    ix = card_x + 32
    rr(d, [ix, cy + 30, ix + 84, cy + 114], 24, fill=SAGE_BG)
    d.ellipse([ix + 24, cy + 48, ix + 60, cy + 84], outline=GREEN, width=5)
    d.line([(ix + 42, cy + 84), (ix + 42, cy + 100)], fill=GREEN, width=5)
    text(d, (ix + 108, cy + 36), "Masjid Agung Temanggung", 31, INK, True)
    text(d, (ix + 108, cy + 82), "Tempat Ibadah • Temanggung", 25, MUTED)
    pill(d, ix, cy + 140, "TERVERIFIKASI", GRN_BG, GRN_TX)
    text(d, (ix, cy + 198), "Jl. Jend. Sudirman, dekat alun-alun", 26, INK)
    text(d, (ix, cy + 240), "Buka 24 jam • air minum gratis • toilet aksesibel", 25, MUTED)
    cy += 356
    rr(d, [card_x, cy, card_x + card_w, cy + 190], 40, fill=SURFACE)
    rr(d, [ix, cy + 30, ix + 84, cy + 114], 24, fill=SAGE_BG)
    d.polygon([(ix + 42, cy + 46), (ix + 62, cy + 84), (ix + 22, cy + 84)],
              outline=GREEN, width=5)
    text(d, (ix + 108, cy + 36), "Rest Area Kledung", 31, INK, True)
    text(d, (ix + 108, cy + 82), "Rest Area • Kledung", 25, MUTED)
    pill(d, ix, cy + 140, "Belum terverifikasi", (251, 227, 197), (122, 74, 8))
    bottom_nav(d, x, y + h - 150, w, "Peta")


def screen_profile(canvas, px, py):
    d, x, y, w, h = phone(canvas, px, py)
    header(d, x, y, w, "Profil", "Akun warga Temanggung")
    cy = y + 190
    card_x, card_w = x + 32, w - 64
    rr(d, [card_x, cy + 6, card_x + card_w, cy + 436], 44, fill=(20, 60, 48))
    rr(d, [card_x, cy, card_x + card_w, cy + 430], 44, fill=GREEN)
    ix = card_x + 36
    d.ellipse([ix, cy + 38, ix + 118, cy + 156], fill=CREAM)
    text(d, (ix + 59, cy + 97), "T", 56, GREEN, True, anchor="mm")
    text(d, (ix + 142, cy + 52), "Thoriq Ichsani", 38, (255, 255, 255), True)
    text(d, (ix + 142, cy + 106), "@thoriq • Temanggung", 26, (220, 232, 221))
    text(d, (ix, cy + 188), "Warga Temanggung, berbagi kabar",
         27, (255, 255, 255))
    text(d, (ix, cy + 224), "untuk sesama.", 27, (255, 255, 255))
    px2 = ix
    px2 += pill(d, px2, cy + 272, "WARGA PEDULI", MUSTARD, (74, 55, 3)) + 14
    pill(d, px2, cy + 272, "320 POIN", CREAM, GREEN)
    text(d, (ix, cy + 326), "Kecamatan favorit", 23, (220, 232, 221), True)
    cx = ix
    for fav in ["Temanggung", "Parakan", "Bulu"]:
        fw = d.textlength(fav, font=font(24)) + 36
        rr(d, [cx, cy + 362, cx + fw, cy + 410], 24, fill=(58, 117, 99))
        text(d, (cx + fw / 2, cy + 386), fav, 24, (255, 255, 255), anchor="mm")
        cx += fw + 12
    cy += 466
    # Tab postingan/bookmark
    rr(d, [card_x, cy, card_x + card_w, cy + 76], 38, fill=(236, 231, 216))
    rr(d, [card_x + 6, cy + 6, card_x + card_w / 2, cy + 70], 32, fill=GREEN)
    text(d, (card_x + card_w / 4, cy + 38), "Postingan Saya (4)", 25,
         (255, 255, 255), True, anchor="mm")
    text(d, (card_x + card_w * 3 / 4, cy + 38), "Bookmark (7)", 25, MUTED, True, anchor="mm")
    cy += 106
    # Menu
    rr(d, [card_x, cy + 6, card_x + card_w, cy + 586], 40, fill=(225, 220, 205))
    rr(d, [card_x, cy, card_x + card_w, cy + 580], 40, fill=SURFACE)
    items = [
        ("Ubah Profil", "Nama, kecamatan, bio, favorit"),
        ("Ganti Kata Sandi", None),
        ("Panel Moderasi Admin", "Setujui, sematkan, kelola pengguna"),
        ("Export Data Saya (JSON)", "Profil, postingan, dan bookmark"),
        ("Mode Hemat Data", "Foto tidak dimuat otomatis"),
        ("Keluar", None),
    ]
    my = cy + 26
    for title, sub in items:
        d.ellipse([ix, my + 8, ix + 44, my + 52], outline=GREEN, width=4)
        text(d, (ix + 72, my), title, 29, INK, True)
        if sub:
            text(d, (ix + 72, my + 42), sub, 23, MUTED)
        text(d, (card_x + card_w - 40, my + 22), "›", 40, MUTED, anchor="mm")
        my += 92
    cy += 620
    logo(d, x + w / 2, cy + 26, 30)
    text(d, (x + w / 2, cy + 86), "Temanggung Kita v1.1.0", 25, INK, True, anchor="ma")
    text(d, (x + w / 2, cy + 124),
         "Pengembang: Thoriq Ichsani — Temanggung, Jawa Tengah, Indonesia",
         21, MUTED, anchor="ma")
    bottom_nav(d, x, y + h - 150, w, "Profil")


def main():
    W, H = 2560, 1900
    canvas = Image.new("RGB", (W, H), (233, 238, 228))
    d = ImageDraw.Draw(canvas)
    # Dekorasi latar lembut
    for cx, cy, r, col in [(180, 240, 300, (220, 232, 221)), (2380, 300, 340, (220, 232, 221)),
                           (1280, 1780, 420, (226, 234, 223))]:
        d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=col)
    logo(d, 150, 110, 46)
    text(d, (230, 66), "Temanggung Kita v1.1.0", 58, INK, True)
    text(d, (232, 140),
         "Beranda • Peta & Fasilitas • Profil — backend online, siap digunakan",
         32, MUTED)
    # Palet warna
    px = W - 560
    for i, col in enumerate([GREEN, SAGE, MUSTARD, INK]):
        rr(d, [px + i * 92, 78, px + i * 92 + 72, 150], 16, fill=col)
    screen_home(canvas, 70, 250)
    screen_map(canvas, 900, 250)
    screen_profile(canvas, 1730, 250)
    d = ImageDraw.Draw(canvas)
    text(d, (W / 2, H - 62),
         "Mockup render tiruan UI — bukan screenshot perangkat",
         27, MUTED, anchor="ma")
    out = "/home/hatch/workspace/your_files/mockup-temanggung-kita-v11.png"
    canvas.save(out)
    print(out, canvas.size)


if __name__ == "__main__":
    main()
