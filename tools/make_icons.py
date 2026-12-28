"""Build adaptive, legacy and preview icons from the supplied Marble artwork.

Run from the repository root:  python tools/make_icons.py
Requires Pillow. The 1254x1254 illustration is cropped to a focused square
around the jar mouth and its colourful marbles, then masked for launchers.
"""
from __future__ import annotations

from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "design" / "icon-source.png"
RES = ROOT / "app" / "src" / "main" / "res"
DESIGN = ROOT / "design"

DENSITIES = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}

# Focused square crop of the 1254x1254 artwork. It keeps the jar mouth, the
# colourful glass marbles, the star tag and the sparkles while trimming the
# empty top / left / right margins so the jar reads at launcher sizes.
CROP = (120, 250, 1124, 1254)
BG_HEX = "#FDE9A8"

# Adaptive layers are 108dp; only the centred 72dp viewport is shown by the
# launcher. Scaling the full crop to that viewport (instead of bleeding the
# crop across all 108dp) keeps the desktop icon looking exactly like the
# in-app Marble mark instead of a 1.5x zoomed crop.
ADAPTIVE_VIEWPORT_DP = 72.0
ADAPTIVE_LAYER_DP = 108.0


def adaptive_foreground(im: Image.Image, layer_px: int) -> Image.Image:
    """Full artwork centred in the 108dp layer, sized to the 72dp visible viewport."""
    layer = Image.new("RGBA", (layer_px, layer_px), (0, 0, 0, 0))
    visible_px = round(layer_px * ADAPTIVE_VIEWPORT_DP / ADAPTIVE_LAYER_DP)
    art = cropped_artwork(im, visible_px, None)
    offset = (layer_px - visible_px) // 2
    layer.alpha_composite(art, (offset, offset))
    return layer


def adaptive_icon_view(layer: Image.Image, mask: Image.Image) -> Image.Image:
    """Crop the 108dp layer to the 72dp viewport a launcher actually shows, then mask it."""
    size = layer.width
    inner = round(size * ADAPTIVE_VIEWPORT_DP / ADAPTIVE_LAYER_DP)
    offset = (size - inner) // 2
    view = layer.crop((offset, offset, offset + inner, offset + inner)).copy()
    view.putalpha(mask)
    return view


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


def circle_mask(size: int, ss: int = 4) -> Image.Image:
    big = Image.new("L", (size * ss, size * ss), 0)
    ImageDraw.Draw(big).ellipse((0, 0, size * ss - 1, size * ss - 1), fill=255)
    return big.resize((size, size), Image.Resampling.LANCZOS)


def squircle_mask(size: int) -> Image.Image:
    return rounded_mask(size, radius_ratio=0.46)


def cropped_artwork(im: Image.Image, size: int, mask: Image.Image | None) -> Image.Image:
    """Square crop of the illustration, resized and optionally rounded."""
    art = im.crop(CROP).resize((size, size), Image.Resampling.LANCZOS).convert("RGBA")
    if mask is not None:
        art.putalpha(mask)
    return art


def monochrome_layer(layer_px: int) -> Image.Image:
    """Single-colour jar-of-marbles glyph for Android 13+ themed icons.

    Marbles are punched out of the jar silhouette so the shape stays readable
    when the launcher tints the whole layer.
    """
    ss = 4
    size = 108 * ss
    im = Image.new("RGBA", (size, size), (255, 255, 255, 0))
    d = ImageDraw.Draw(im)
    k = size / 108.0
    white = (255, 255, 255, 255)
    clear = (255, 255, 255, 0)

    def box(x1: float, y1: float, x2: float, y2: float):
        return (round(x1 * k), round(y1 * k), round(x2 * k), round(y2 * k))

    # Jar body with a rounded base and two shoulders.
    d.rounded_rectangle(box(30, 42, 78, 93), radius=round(15 * k), fill=white)
    d.rounded_rectangle(box(36, 28, 72, 44), radius=round(6 * k), fill=white)
    d.rounded_rectangle(box(33, 38, 75, 47), radius=round(4.5 * k), fill=white)
    # Five marbles cut out of the body, kept inside the 72dp safe zone.
    for cx, cy, r in ((44.5, 62, 5.6), (59, 56, 6.6), (65.5, 69, 5.2), (48, 77, 5.0), (61, 81, 4.4)):
        d.ellipse(box(cx - r, cy - r, cx + r, cy + r), fill=clear)
    # Small sparkle dashes near the upper-left corner.
    for x1, y1, x2, y2 in ((25, 37, 29, 33), (19, 47, 24, 45), (29, 28, 31, 22)):
        d.line(
            [(round(x1 * k), round(y1 * k)), (round(x2 * k), round(y2 * k))],
            fill=white,
            width=round(3 * k),
        )
    return im.resize((layer_px, layer_px), Image.Resampling.LANCZOS)


def main() -> None:
    im = Image.open(SRC).convert("RGB")
    assert im.size == (1254, 1254), f"unexpected source size: {im.size}"

    # Legacy / round raster icons for launchers that ignore adaptive icons.
    for density, factor in DENSITIES.items():
        px = int(48 * factor)
        folder = RES / f"mipmap-{density}"
        folder.mkdir(parents=True, exist_ok=True)
        cropped_artwork(im, px, rounded_mask(px)).save(folder / "ic_launcher.png", optimize=True)
        cropped_artwork(im, px, circle_mask(px)).save(folder / "ic_launcher_round.png", optimize=True)
        # Adaptive layers are 108dp; the artwork is scaled into the centred 72dp
        # viewport a launcher shows, matching the in-app mark's composition.
        layer_px = int(108 * factor)
        adaptive_foreground(im, layer_px).save(folder / "ic_launcher_foreground.png", optimize=True)
        monochrome_layer(layer_px).save(folder / "ic_launcher_monochrome.png", optimize=True)

    # Play Store style 512px icon and the in-app brand mark.
    cropped_artwork(im, 512, rounded_mask(512)).save(DESIGN / "icon-512.png", optimize=True)
    cropped_artwork(im, 192, rounded_mask(192)).save(DESIGN / "icon-mark.png", optimize=True)
    cropped_artwork(im, 192, rounded_mask(192)).save(RES / "drawable-nodpi" / "ic_app_mark.png", optimize=True)

    # Adaptive preview at 432px (xxxhdpi), circle + rounded-square masks.
    preview_size = 432
    bg_color = Image.new("RGB", (1, 1), tuple(int(BG_HEX[i:i + 2], 16) for i in (1, 3, 5))).getpixel((0, 0))
    fg = adaptive_foreground(im, preview_size)
    layer = Image.alpha_composite(Image.new("RGBA", (preview_size, preview_size), bg_color + (255,)), fg)
    layer.save(DESIGN / "icon-adaptive-layer.png", optimize=True)
    viewport = round(preview_size * ADAPTIVE_VIEWPORT_DP / ADAPTIVE_LAYER_DP)
    circle = adaptive_icon_view(layer, circle_mask(viewport)).resize(
        (preview_size, preview_size), Image.Resampling.LANCZOS
    )
    squircle = adaptive_icon_view(layer, squircle_mask(viewport)).resize(
        (preview_size, preview_size), Image.Resampling.LANCZOS
    )
    legacy = cropped_artwork(im, preview_size, rounded_mask(preview_size))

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
    print("icons generated from crop", CROP, "background", BG_HEX)


if __name__ == "__main__":
    main()
