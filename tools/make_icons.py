"""Build adaptive, legacy and preview icons from the supplied 手记 artwork.

Run from the repository root:  python tools/make_icons.py
Requires Pillow and numpy (scipy optional, used for flood fill speed).
"""
from __future__ import annotations

from collections import deque
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "design" / "icon-source.png"
RES = ROOT / "app" / "src" / "main" / "res"
DESIGN = ROOT / "design"

BG = np.array([251.0, 249.0, 246.0])  # measured dominant background of the attachment
DENSITIES = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}


def rounded_mask(size: int, radius_ratio: float = 0.232, ss: int = 4) -> Image.Image:
    """Anti-aliased super-sampled rounded-square alpha mask."""
    big = Image.new("L", (size * ss, size * ss), 0)
    d = ImageDraw.Draw(big)
    inset = int(size * ss * 0.012)
    r = int(size * ss * radius_ratio)
    d.rounded_rectangle(
        (inset, inset, size * ss - inset, size * ss - inset), radius=r, fill=255
    )
    return big.resize((size, size), Image.Resampling.LANCZOS)


def legacy_artwork(im: Image.Image, size: int) -> Image.Image:
    """Visually centered 1.18x crop inside a warm, liquid-oat rounded plate."""
    # The opaque illustration has bounding-box centre (653, 629), while the
    # soft shadow pulls visual weight down-left. (648, 636) balances both and
    # places the calendar + pen on the optical centre of the plate.
    # Refined after visual review: pull back a little (≈8% smaller artwork)
    # and nudge the notepad + pen toward the lower-right so the plate feels
    # settled rather than top-left heavy.
    side = 1150
    cx, cy = 626, 614
    crop = im.crop((cx - side // 2, cy - side // 2, cx + side // 2, cy + side // 2))
    crop = crop.resize((size, size), Image.Resampling.LANCZOS).convert("RGB")
    arr = np.asarray(crop).astype(np.float32)
    # Soft warm vignette: preserves the supplied ivory background in the centre
    # and gently deepens the rim so the plate reads on light wallpapers too.
    yy, xx = np.mgrid[0:size, 0:size].astype(np.float32)
    nx = (xx / max(1, size - 1) - 0.5) * 2
    ny = (yy / max(1, size - 1) - 0.5) * 2
    radial = np.clip((np.sqrt(nx * nx + ny * ny) - 0.42) / 0.86, 0.0, 1.0)
    radial = radial * radial * (3 - 2 * radial)
    # Bias the warm tint toward bottom-right for a subtle studio-light falloff.
    bias = 0.82 + 0.18 * np.clip((nx + ny) * 0.5 + 0.5, 0, 1)
    strength = (radial * bias * 0.33)[..., None]
    rim = np.array([239.0, 224.0, 207.0], dtype=np.float32)
    arr = arr * (1.0 - strength) + rim * strength
    out = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGB").convert("RGBA")
    out.putalpha(rounded_mask(size))
    return out


def key_illustration(im: Image.Image) -> tuple[Image.Image, tuple[int, int, int, int], float]:
    """Remove the uniform ivory backdrop connected to the image border.

    Keeps the shadow and all interior paper pixels, so the asset can be placed
    over the matching adaptive background (#FBF9F6) without visible seams.
    """
    arr = np.asarray(im.convert("RGB")).astype(np.float32)
    h, w, _ = arr.shape
    distance = np.sqrt(((arr - BG) ** 2).sum(axis=2))
    # The backdrop has a tiny sensor-like gradient (up to ~4.6 RGB distance
    # at the far corner), so 5.8 cleanly reaches every border pixel while
    # stopping at the soft shadow around the paper.
    similar = distance <= 5.8
    outside = np.zeros((h, w), dtype=bool)
    q: deque[tuple[int, int]] = deque()
    for x in range(w):
        for y in (0, h - 1):
            if similar[y, x] and not outside[y, x]:
                outside[y, x] = True
                q.append((y, x))
    for y in range(h):
        for x in (0, w - 1):
            if similar[y, x] and not outside[y, x]:
                outside[y, x] = True
                q.append((y, x))
    while q:
        y, x = q.popleft()
        if y > 0 and similar[y - 1, x] and not outside[y - 1, x]:
            outside[y - 1, x] = True
            q.append((y - 1, x))
        if y + 1 < h and similar[y + 1, x] and not outside[y + 1, x]:
            outside[y + 1, x] = True
            q.append((y + 1, x))
        if x > 0 and similar[y, x - 1] and not outside[y, x - 1]:
            outside[y, x - 1] = True
            q.append((y, x - 1))
        if x + 1 < w and similar[y, x + 1] and not outside[y, x + 1]:
            outside[y, x + 1] = True
            q.append((y, x + 1))
    alpha = np.where(outside, 0, 255).astype(np.uint8)
    alpha_im = Image.fromarray(alpha, "L").filter(ImageFilter.GaussianBlur(0.75))
    rgba = im.convert("RGBA")
    rgba.putalpha(alpha_im)
    ys, xs = np.where(alpha > 0)
    bbox = (int(xs.min()), int(ys.min()), int(xs.max() + 1), int(ys.max() + 1))
    # Fit radius is measured about the optical centre (646, 648). Faint shadow
    # is allowed to reach closer to the edge than the solid paper and pen.
    a = np.asarray(alpha_im).astype(np.float32) / 255.0
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    solid = a > 0.55
    r_solid = float(np.sqrt((xx - 646) ** 2 + (yy - 648) ** 2)[solid].max())
    r_any = float(np.sqrt((xx - 646) ** 2 + (yy - 648) ** 2)[a > 0.03].max())
    return rgba, bbox, max(r_solid, r_any * 0.94)


def adaptive_foreground(art: Image.Image, radius_px: float, canvas_px: int) -> Image.Image:
    """Place keyed artwork on a 108dp adaptive-icon layer.

    radius_px is the maximum visual radius measured in source pixels; it is
    scaled so the artwork's optical extent fits inside the launcher mask.
    """
    cx, cy = 646.0, 648.0
    scale = radius_px / art[2]
    target = canvas_px / 108.0  # px per dp
    # Leave a little more air around the artwork and settle its optical centre
    # 2.2dp toward the lower-right, as refined in visual review.
    desired_radius = 34.5 * target
    shift = 2.2 * target
    s = desired_radius / art[2]
    scaled_w = max(1, round(art[0].width * s))
    scaled_h = max(1, round(art[0].height * s))
    layer = Image.new("RGBA", (canvas_px, canvas_px), (0, 0, 0, 0))
    fg = art[0].resize((scaled_w, scaled_h), Image.Resampling.LANCZOS)
    ox = round(canvas_px / 2 - cx * s + shift)
    oy = round(canvas_px / 2 - cy * s + shift)
    layer.alpha_composite(fg, (ox, oy))
    return layer


def squircle_mask(size: int) -> Image.Image:
    """Squircle-like rounded square for previewing a typical launcher mask."""
    return rounded_mask(size, radius_ratio=0.46)


def circle_mask(size: int) -> Image.Image:
    ss = 4
    big = Image.new("L", (size * ss, size * ss), 0)
    ImageDraw.Draw(big).ellipse((0, 0, size * ss - 1, size * ss - 1), fill=255)
    return big.resize((size, size), Image.Resampling.LANCZOS)


def monochrome_layer(layer_px: int) -> Image.Image:
    """Clean single-colour notepad + pen glyph for Android 13+ themed icons.

    Uses the illustration's *idea* rather than its soft-shadow alpha (which made
    the former themed icon an unreadable blob). Drawn supersampled in a 108dp
    coordinate system inside the 72dp adaptive safe zone, then downsampled.
    """
    ss = 4
    size = 108 * ss
    im = Image.new("RGBA", (size, size), (255, 255, 255, 0))
    d = ImageDraw.Draw(im)
    k = size / 108.0

    def box(x1: float, y1: float, x2: float, y2: float):
        return (round(x1 * k), round(y1 * k), round(x2 * k), round(y2 * k))

    white = (255, 255, 255, 255)
    clear = (255, 255, 255, 0)
    # Page with two binder tabs.
    d.rounded_rectangle(box(28, 29, 73, 86), radius=round(10 * k), fill=white)
    d.rounded_rectangle(box(38, 18, 44, 35), radius=round(3 * k), fill=white)
    d.rounded_rectangle(box(58, 18, 64, 35), radius=round(3 * k), fill=white)
    # Writing lines punched out of the page.
    for x2, y in ((62, 49), (59, 61), (53, 73)):
        d.rounded_rectangle(box(38, y, x2, y + 4), radius=round(2 * k), fill=clear)
    # Diagonal pen, separated from the page by a transparent moat so the two
    # shapes stay legible when the launcher tints everything one colour.
    p1 = (round(67 * k), round(78 * k))
    p2 = (round(86 * k), round(27 * k))
    for width, colour in ((18 * k, clear), (9.5 * k, white)):
        w = round(width)
        d.line([p1, p2], fill=colour, width=w)
        r = w / 2
        for (px, py) in (p1, p2):
            d.ellipse((round(px - r), round(py - r), round(px + r), round(py + r)), fill=colour)
    # Pen clip accent: a short clear notch near the cap and a band near the tip.
    d.line([(round(79 * k), round(45 * k)), (round(87 * k), round(53 * k))], fill=clear, width=round(2.2 * k))
    d.line([(round(73 * k), round(61 * k)), (round(81 * k), round(69 * k))], fill=clear, width=round(2.2 * k))
    return im.resize((layer_px, layer_px), Image.Resampling.LANCZOS)


def main() -> None:
    im = Image.open(SRC).convert("RGB")
    assert im.size == (1254, 1254), f"unexpected source size: {im.size}"
    icon_bg = Image.new("RGB", im.size, tuple(int(v) for v in BG))
    art = key_illustration(im)
    print("keyed bbox:", art[1], "fit radius:", round(art[2], 1))

    # Legacy / round raster icons for launchers that ignore adaptive icons.
    for density, factor in DENSITIES.items():
        px = int(48 * factor)
        folder = RES / f"mipmap-{density}"
        folder.mkdir(parents=True, exist_ok=True)
        legacy = legacy_artwork(im, px)
        legacy.save(folder / "ic_launcher.png", optimize=True)
        legacy.save(folder / "ic_launcher_round.png", optimize=True)
        # Adaptive layers at 108dp for this density.
        layer_px = int(108 * factor)
        fg = adaptive_foreground(art, 0, layer_px)
        fg.save(folder / "ic_launcher_foreground.png", optimize=True)
        monochrome_layer(layer_px).save(folder / "ic_launcher_monochrome.png", optimize=True)

    # Play Store style 512px icon.
    legacy_artwork(im, 512).save(DESIGN / "icon-512.png", optimize=True)

    # Adaptive preview at 432px (xxxhdpi), circle + rounded-square masks.
    preview_size = 432
    bg = Image.new("RGBA", (preview_size, preview_size), (251, 249, 246, 255))
    fg = adaptive_foreground(art, 0, preview_size)
    comp = Image.alpha_composite(bg, fg)
    comp.save(DESIGN / "icon-adaptive-layer.png", optimize=True)
    circle = comp.copy()
    circle.putalpha(circle_mask(preview_size))
    squircle = comp.copy()
    squircle.putalpha(rounded_mask(preview_size, 0.42))
    legacy = legacy_artwork(im, preview_size)

    # Contact sheet: legacy rounded plate, adaptive circle, adaptive squircle,
    # adaptive on a dark wallpaper, and monochrome on a muted accent.
    cell = preview_size + 32
    sheet = Image.new("RGB", (cell * 5 + 32, cell + 104), (246, 242, 236))
    d = ImageDraw.Draw(sheet)
    samples = []
    for image, bgc in [(legacy, (246, 242, 236)), (circle, (246, 242, 236)), (squircle, (246, 242, 236)), (circle, (32, 34, 42))]:
        tile = Image.new("RGBA", image.size, bgc + (255,))
        tile.alpha_composite(image)
        samples.append(tile.convert("RGB"))
    mono = Image.new("RGBA", (preview_size, preview_size), (74, 91, 86, 255))
    mono_fg = monochrome_layer(preview_size)
    tinted = Image.new("RGBA", (preview_size, preview_size), (245, 243, 237, 255))
    tinted.putalpha(mono_fg.getchannel("A"))
    mono.alpha_composite(tinted)
    mono.putalpha(circle_mask(preview_size))
    samples.append(mono.convert("RGB"))
    labels = ["圆角主图标", "自适应 · 圆形", "自适应 · 圆角方形", "深色壁纸预览", "单色主题图标"]
    for i, (tile, label) in enumerate(zip(samples, labels)):
        x = 32 + i * cell
        sheet.paste(tile, (x, 32))
        try:
            font = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", 24)
            d.text((x + 4, cell + 48), label, fill=(55, 55, 58), font=font)
        except OSError:
            d.text((x + 4, cell + 54), label.replace("·", "-"), fill=(55, 55, 58))
    sheet.save(DESIGN / "icon-preview.png", optimize=True)

    # 192px in-app brand mark (same artwork as legacy icon).
    legacy_artwork(im, 192).save(DESIGN / "icon-mark.png")
    print("icons generated")


if __name__ == "__main__":
    main()
