#!/usr/bin/env python3
"""Generates Go-Flow Studio's built-in artwork: one image per built-in video style and a
general sky image. Everything is drawn from code (gradients, noise and shapes), so the images
are original and reproducible: the same seed gives the same pixels.

Usage: python3 -I tools/artwork/generate_art.py <output directory>
Writes art_sky.webp, art_melody.webp, art_calm.webp and art_cinematic.webp (800 x 1000).
"""
import math
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

W, H = 800, 1000


def hexc(h):
    h = h.lstrip('#')
    return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], dtype=np.float32) / 255.0


def vgrad(stops):
    """Vertical gradient from (position, colour) stops."""
    y = np.linspace(0, 1, H)
    pos = [p for p, _ in stops]
    out = np.zeros((H, W, 3), np.float32)
    for c in range(3):
        col = np.interp(y, pos, [hexc(h)[c] for _, h in stops])
        out[:, :, c] = col[:, None]
    return out


def glow(img, cx, cy, r, color, alpha, power=1.6):
    yy, xx = np.mgrid[0:H, 0:W]
    d = np.sqrt((xx - cx) ** 2 + (yy - cy) ** 2) / r
    a = alpha * np.clip(1 - d, 0, 1) ** power
    return img * (1 - a[..., None]) + hexc(color) * a[..., None]


def blend(img, color, mask):
    mask = np.clip(mask, 0, 1)[..., None]
    col = color if isinstance(color, np.ndarray) and color.ndim == 3 else hexc(color) if isinstance(color, str) else color
    return img * (1 - mask) + col * mask


def value_noise(rng, cell):
    gh, gw = H // cell + 3, W // cell + 3
    grid = rng.random((gh, gw)).astype(np.float32)
    im = Image.fromarray((grid * 255).astype(np.uint8)).resize((gw * cell, gh * cell), Image.BICUBIC)
    return np.asarray(im, np.float32)[:H, :W] / 255.0


def fbm(rng, base=220, octaves=5):
    total, amp, norm = np.zeros((H, W), np.float32), 1.0, 0.0
    cell = base
    for _ in range(octaves):
        total += amp * value_noise(rng, max(cell, 2))
        norm += amp
        amp *= 0.5
        cell //= 2
    return total / norm


def smooth(e0, e1, x):
    t = np.clip((x - e0) / (e1 - e0), 0, 1)
    return t * t * (3 - 2 * t)


def layer(draw_fn, blur=0.0, scale=2):
    """Draws RGBA shapes at [scale]x for anti-aliasing; returns (rgb, alpha) float arrays."""
    im = Image.new('RGBA', (W * scale, H * scale), (0, 0, 0, 0))
    draw_fn(ImageDraw.Draw(im), scale)
    im = im.resize((W, H), Image.LANCZOS)
    if blur:
        im = im.filter(ImageFilter.GaussianBlur(blur))
    a = np.asarray(im, np.float32) / 255.0
    return a[..., :3], a[..., 3]


def paint(img, draw_fn, blur=0.0, opacity=1.0):
    rgb, a = layer(draw_fn, blur)
    a = a * opacity
    return img * (1 - a[..., None]) + rgb * a[..., None]


def grain(img, rng, amount=0.018):
    n = rng.normal(0, amount, (H, W, 1)).astype(np.float32)
    return img + n


def vignette(img, strength=0.35):
    yy, xx = np.mgrid[0:H, 0:W]
    d = np.sqrt(((xx - W / 2) / (W / 2)) ** 2 + ((yy - H / 2) / (H / 2)) ** 2) / math.sqrt(2)
    return img * (1 - strength * smooth(0.45, 1.0, d))[..., None]


def save(img, path):
    Image.fromarray((np.clip(img, 0, 1) * 255).astype(np.uint8)).save(path, 'WEBP', quality=86, method=6)


def rgba(h, a=255):
    c = (hexc(h) * 255).astype(int)
    return (int(c[0]), int(c[1]), int(c[2]), a)


def sparkle(d, s, x, y, r, color):
    """Four-point star."""
    pts = []
    for i in range(8):
        ang = math.pi / 4 * i - math.pi / 2
        rad = r if i % 2 == 0 else r * 0.28
        pts.append(((x + math.cos(ang) * rad) * s, (y + math.sin(ang) * rad) * s))
    d.polygon(pts, fill=color)


def cloud_puff(d, s, cx, cy, w, h, top, bottom):
    """A cartoon cloud from overlapping circles: light on top, a cooler shade underneath."""
    circles = [(-0.32, 0.12, 0.30), (-0.08, -0.12, 0.38), (0.22, -0.02, 0.32), (0.40, 0.16, 0.22), (0.02, 0.18, 0.30)]
    for dx, dy, rr in circles:
        r = rr * w
        d.ellipse(((cx + dx * w - r) * s, (cy + dy * h * 1.4 - r * 0.86 + 6) * s, (cx + dx * w + r) * s, (cy + dy * h * 1.4 + r * 0.86 + 6) * s), fill=bottom)
    for dx, dy, rr in circles:
        r = rr * w * 0.93
        d.ellipse(((cx + dx * w - r) * s, (cy + dy * h * 1.4 - r * 0.86 - 4) * s, (cx + dx * w + r) * s, (cy + dy * h * 1.4 + r * 0.86 - 4) * s), fill=top)


# ---------------------------------------------------------------------------------------------
def art_sky(rng):
    img = vgrad([(0, '#0E4E86'), (0.38, '#2F8FDA'), (0.72, '#79C9F6'), (1, '#CDEEFF')])
    img = glow(img, W * 0.68, H * 0.30, 520, '#E6F7FF', 0.55)
    n = fbm(rng, 260, 6)
    yy = np.linspace(0, 1, H)[:, None]
    clouds = smooth(0.50, 0.78, n + 0.10 * (yy - 0.5))
    img = blend(img, '#F4FBFF', clouds * 0.62)
    img = blend(img, '#9ED6F7', smooth(0.40, 0.55, n) * (1 - clouds) * 0.25)

    def ribbons(d, s):
        for k, (amp, off, wdt, col) in enumerate([(70, 520, 7, rgba('#FFFFFF', 210)), (54, 585, 4, rgba('#BDF0FF', 190)), (88, 650, 3, rgba('#FFFFFF', 150))]):
            pts = [(x * s, (off + amp * math.sin(x / 140 + k * 1.3) + 0.12 * x) * s) for x in range(-20, W + 21, 8)]
            d.line(pts, fill=col, width=int(wdt * s), joint='curve')
    img = paint(img, ribbons, blur=6, opacity=0.8)
    img = paint(img, ribbons, blur=0.6, opacity=0.9)

    def stars(d, s):
        for _ in range(16):
            x, y, r = rng.uniform(40, W - 40), rng.uniform(40, H * 0.5), rng.uniform(3, 9)
            sparkle(d, s, x, y, r, rgba('#FFFFFF', 230))
    img = paint(img, stars, blur=0.4)
    img = glow(img, W * 0.68, H * 0.30, 160, '#FFFFFF', 0.5, power=2.2)
    return vignette(grain(img, rng), 0.28)


def art_melody(rng):
    img = vgrad([(0, '#1C4FAE'), (0.35, '#3D8FE6'), (0.66, '#8ECFFA'), (0.88, '#D8EEFF'), (1, '#FFE4F0')])
    img = glow(img, W * 0.62, H * 0.27, 420, '#FFF4C9', 0.45)

    def stars(d, s):
        for _ in range(26):
            x, y, r = rng.uniform(30, W - 30), rng.uniform(30, H * 0.55), rng.uniform(3, 10)
            col = rgba('#FFFFFF', 235) if rng.random() < 0.7 else rgba('#FFF1A8', 235)
            sparkle(d, s, x, y, r, col)
    img = paint(img, stars, blur=0.5)

    mx, my, mr = W * 0.60, H * 0.28, 150

    def moon(d, s):
        d.ellipse(((mx - mr) * s, (my - mr) * s, (mx + mr) * s, (my + mr) * s), fill=rgba('#FFF0B0'))
    def moon_cut(d, s):
        d.ellipse(((mx - mr + 92) * s, (my - mr - 46) * s, (mx + mr + 92) * s, (my + mr - 46) * s), fill=(0, 0, 0, 255))
    m_rgb, m_a = layer(moon)
    _, cut = layer(moon_cut)
    crescent = np.clip(m_a - cut, 0, 1)
    halo = np.asarray(Image.fromarray((crescent * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(34)), np.float32) / 255
    img = blend(img, '#FFF3C4', halo * 0.8)
    yy, xx = np.mgrid[0:H, 0:W]
    shade = np.clip((xx - (mx - mr)) / (2 * mr), 0, 1)[..., None]
    moon_col = hexc('#FFF6CF') * (1 - shade * 0.5) + hexc('#F6CF6E') * shade * 0.5
    img = img * (1 - crescent[..., None]) + moon_col * crescent[..., None]

    def face(d, s):
        ex, ey = mx - 78, my + 4
        d.arc(((ex - 15) * s, (ey - 10) * s, (ex + 15) * s, (ey + 12) * s), 200, 340, fill=rgba('#7A4A1E'), width=int(5 * s))
        d.arc(((mx - 112) * s, (my + 36) * s, (mx - 68) * s, (my + 72) * s), 20, 150, fill=rgba('#7A4A1E'), width=int(5 * s))
        d.ellipse(((mx - 120) * s, (my + 22) * s, (mx - 94) * s, (my + 40) * s), fill=rgba('#FF9FB8', 150))
    img = paint(img, face, blur=0.3)

    def notes(d, s):
        for (x, y, sc) in [(150, 330, 1.0), (215, 250, 0.75), (650, 560, 0.85)]:
            r = 20 * sc
            d.ellipse(((x - r) * s, (y - r * 0.75) * s, (x + r) * s, (y + r * 0.75) * s), fill=rgba('#FFFFFF', 240))
            d.line(((x + r - 3) * s, y * s, (x + r - 3) * s, (y - 78 * sc) * s), fill=rgba('#FFFFFF', 240), width=int(6 * sc * s))
            d.line(((x + r - 3) * s, (y - 78 * sc) * s, (x + r + 30 * sc) * s, (y - 58 * sc) * s), fill=rgba('#FFFFFF', 240), width=int(7 * sc * s))
    img = paint(img, notes, blur=8, opacity=0.6)
    img = paint(img, notes, blur=0.4)

    def clouds(d, s):
        cloud_puff(d, s, 160, 860, 330, 120, rgba('#FFFFFF'), rgba('#BFD9F7'))
        cloud_puff(d, s, 640, 900, 380, 130, rgba('#FFFFFF'), rgba('#C6D7F5'))
        cloud_puff(d, s, 420, 980, 460, 140, rgba('#FFFFFF'), rgba('#B9D2F2'))
        cloud_puff(d, s, 700, 640, 200, 70, rgba('#FFFFFF', 230), rgba('#CFE3FA', 230))
    img = paint(img, clouds, blur=1.2)
    img = glow(img, W * 0.5, H * 0.98, 520, '#FFFFFF', 0.35)
    return vignette(grain(img, rng, 0.012), 0.22)


def art_calm(rng):
    img = vgrad([(0, '#071B36'), (0.30, '#123F73'), (0.56, '#3C7DB8'), (0.74, '#A9C9DF'), (0.82, '#F2D3A0'), (1, '#E7B77D')])
    img = glow(img, W * 0.50, H * 0.80, 560, '#FFE6B8', 0.55)

    def lattice(d, s):
        step = 92
        for gy in range(-1, 7):
            for gx in range(-1, 10):
                cx, cy = gx * step + (step / 2 if gy % 2 else 0), gy * step + 20
                r = step * 0.42
                for rot in (0, math.pi / 4):
                    pts = [((cx + r * math.cos(rot + k * math.pi / 2)) * s, (cy + r * math.sin(rot + k * math.pi / 2)) * s) for k in range(4)]
                    d.polygon(pts, outline=rgba('#FFFFFF', 255), width=int(1.4 * s))
    rgb, a = layer(lattice)
    yy = np.linspace(0, 1, H)[:, None]
    a = a * 0.10 * (1 - smooth(0.05, 0.48, yy))
    img = img * (1 - a[..., None]) + rgb * a[..., None]

    mx, my, mr = W * 0.72, H * 0.17, 74

    def moon(d, s):
        d.ellipse(((mx - mr) * s, (my - mr) * s, (mx + mr) * s, (my + mr) * s), fill=rgba('#FFF4DA'))
    def cut(d, s):
        d.ellipse(((mx - mr + 34) * s, (my - mr - 16) * s, (mx + mr + 34) * s, (my + mr - 16) * s), fill=(0, 0, 0, 255))
    _, ma = layer(moon)
    _, ca = layer(cut)
    crescent = np.clip(ma - ca, 0, 1)
    halo = np.asarray(Image.fromarray((crescent * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(26)), np.float32) / 255
    img = blend(img, '#FFF0CF', halo * 0.7)
    img = blend(img, '#FFF6E2', crescent)

    def star(d, s):
        x, y, r = mx + 40, my - 6, 16
        pts = []
        for i in range(10):
            ang = -math.pi / 2 + i * math.pi / 5
            rad = r if i % 2 == 0 else r * 0.45
            pts.append(((x + math.cos(ang) * rad) * s, (y + math.sin(ang) * rad) * s))
        d.polygon(pts, fill=rgba('#FFF4DA'))
    img = paint(img, star, blur=0.4)

    haze = smooth(0.70, 0.84, yy) * (1 - smooth(0.86, 0.95, yy))
    img = blend(img, '#FFE9C4', np.broadcast_to(haze * 0.35, (H, W)))

    def skyline(d, s):
        col = rgba('#0B2140')
        base = 900
        d.rectangle((0, base * s, W * s, H * s), fill=col)
        # central dome on a drum
        d.rectangle((250 * s, 760 * s, 550 * s, base * s), fill=col)
        d.chord((262 * s, 620 * s, 538 * s, 900 * s), 180, 360, fill=col)
        d.polygon([(392 * s, 626 * s), (400 * s, 560 * s), (408 * s, 626 * s)], fill=col)
        d.ellipse((394 * s, 548 * s, 406 * s, 560 * s), fill=col)
        # side domes
        for cx, w in ((180, 150), (620, 150)):
            d.rectangle(((cx - w / 2) * s, 820 * s, (cx + w / 2) * s, base * s), fill=col)
            d.chord(((cx - w / 2 + 8) * s, 760 * s, (cx + w / 2 - 8) * s, 880 * s), 180, 360, fill=col)
        # minarets
        for mxp in (92, 708):
            d.rectangle(((mxp - 14) * s, 560 * s, (mxp + 14) * s, base * s), fill=col)
            d.rectangle(((mxp - 22) * s, 640 * s, (mxp + 22) * s, 652 * s), fill=col)
            d.rectangle(((mxp - 20) * s, 720 * s, (mxp + 20) * s, 730 * s), fill=col)
            d.polygon([((mxp - 16) * s, 562 * s), (mxp * s, 492 * s), ((mxp + 16) * s, 562 * s)], fill=col)
        # arched windows, lit
        for wx in range(290, 520, 44):
            d.rounded_rectangle((wx * s, 800 * s, (wx + 20) * s, 850 * s), radius=10 * s, fill=rgba('#F6CE8A', 200))
    img = paint(img, skyline, blur=0.5)
    return vignette(grain(img, rng, 0.012), 0.3)


def art_cinematic(rng):
    img = vgrad([(0, '#041A2E'), (0.35, '#0C3F63'), (0.58, '#2F7FAE'), (0.68, '#A8DDF2'), (0.75, '#2C6E95'), (1, '#04192B')])
    sx, sy = W * 0.62, H * 0.64
    img = glow(img, sx, sy, 640, '#BFE9FF', 0.55, power=2.0)
    img = glow(img, sx, sy, 200, '#FFF4DC', 0.9, power=1.4)

    yy, xx = np.mgrid[0:H, 0:W]
    ang = np.arctan2(yy - sy, xx - sx)
    ray_noise = np.interp(ang, np.linspace(-math.pi, math.pi, 90), rng.random(90))
    dist = np.sqrt((xx - sx) ** 2 + (yy - sy) ** 2)
    rays = smooth(0.55, 0.95, ray_noise) * np.clip(1 - dist / 900, 0, 1) * (yy < sy)
    img = blend(img, '#DFF5FF', rays * 0.22)

    n = fbm(rng, 240, 6)
    yn = np.linspace(0, 1, H)[:, None]
    cloud = smooth(0.52, 0.72, n + 0.18 * (0.55 - yn)) * (yn < 0.62)
    lit = np.clip(1 - dist / 700, 0, 1)
    cloud_col = hexc('#16496E')[None, None, :] * (1 - lit[..., None]) + hexc('#F3E3C6')[None, None, :] * lit[..., None]
    img = img * (1 - (cloud * 0.75)[..., None]) + cloud_col * (cloud * 0.75)[..., None]

    def ridge(base, amp, freq, seed_shift):
        xs = np.arange(W)
        r = np.zeros(W)
        for k, f in enumerate((freq, freq * 2.3, freq * 5.1)):
            r += amp / (k + 1) * np.sin(xs * f + seed_shift * (k + 1) + rng.uniform(0, 6))
        return base + r
    for base, amp, col, fade in ((700, 34, '#5E9EC2', 0.9), (760, 46, '#2C6487', 1.0), (835, 52, '#123C5A', 1.0), (915, 40, '#061E33', 1.0)):
        top = ridge(base, amp, 0.007, base)
        mask = (yy >= top[None, :]).astype(np.float32)
        img = blend(img, col, mask * fade)

    # anamorphic flare
    flare = np.exp(-((yy - sy) / 3.5) ** 2) * np.clip(1 - np.abs(xx - sx) / 760, 0, 1)
    img = blend(img, '#9FE3FF', flare * 0.85)
    img = glow(img, sx, sy, 90, '#FFFFFF', 0.85, power=1.2)
    for gx, gr, ga in ((0.42, 26, 0.18), (0.30, 14, 0.15), (0.20, 40, 0.10)):
        img = glow(img, W * gx, sy + (sy - H * 0.5) * 0.2, gr, '#9FE3FF', ga, power=0.8)
    return vignette(grain(img, rng, 0.02), 0.45)


def main():
    out = Path(sys.argv[1] if len(sys.argv) > 1 else '.')
    out.mkdir(parents=True, exist_ok=True)
    for name, fn, seed in (('art_sky', art_sky, 11), ('art_melody', art_melody, 23), ('art_calm', art_calm, 37), ('art_cinematic', art_cinematic, 41)):
        save(fn(np.random.default_rng(seed)), out / f'{name}.webp')
        print('wrote', out / f'{name}.webp')


if __name__ == '__main__':
    main()
