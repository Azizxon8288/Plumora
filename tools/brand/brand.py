#!/usr/bin/env python3
"""Plumora's icon, drawn once and written out for every place that needs it.

The icon is a plum (the game's own plum piece: same colours, leaf and seam) on a glazed-tile
rosette. Its geometry lives only here, on the 108 x 108 dp canvas of an Android adaptive icon,
and is written as:

  * Android vector drawables: adaptive background, foreground and monochrome layers, a framed
    icon for Android 7 (no adaptive icons there) and the Android 12+ splash icon;
  * a JSON scene list that render.swift turns into PNGs: the iOS app icon, the iOS launch
    logo, the Google Play icon and the Play feature graphic.

Run from the repository root:  python3 tools/brand/brand.py
"""

import json
import math
import os
import subprocess
import sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
RES = os.path.join(ROOT, "androidApp", "src", "main", "res")
ASSETS = os.path.join(ROOT, "iosApp", "iosApp", "Assets.xcassets")
STORE = os.path.join(ROOT, "store")

CANVAS = 108.0
CENTER = CANVAS / 2

# Colours (#AARRGGBB). Tile and ivory match the app theme; the plum matches the plum piece.
TEAL = "#FF1F6F6B"
TEAL_LIGHT = "#FF2A8079"
TEAL_GLOW = "#FF35918A"
SAFFRON = "#FFE0A526"
PLUM_LIGHT = "#FFA9C1FF"
PLUM = "#FF4B6CD6"
PLUM_DARK = "#FF1F3479"
SEAM = "#731F3479"
SHINE = "#D9FFFFFF"
GLOW = "#8CA9C1FF"
LEAF = "#FF4E9A3C"
LEAF_DARK = "#FF2B5E20"
STEM = "#FF6B4423"
MONO = "#FFFFFFFF"


# ---- geometry -------------------------------------------------------------------------------

def fmt(v):
    text = f"{v:.2f}".rstrip("0").rstrip(".")
    return "0" if text == "-0" else text


def smooth_closed(points):
    """A closed Catmull-Rom curve through the points, as cubic Bezier path data."""
    n = len(points)
    parts = [f"M {fmt(points[0][0])} {fmt(points[0][1])}"]
    for i in range(n):
        p0, p1, p2, p3 = points[i - 1], points[i], points[(i + 1) % n], points[(i + 2) % n]
        c1 = (p1[0] + (p2[0] - p0[0]) / 6, p1[1] + (p2[1] - p0[1]) / 6)
        c2 = (p2[0] - (p3[0] - p1[0]) / 6, p2[1] - (p3[1] - p1[1]) / 6)
        parts.append("C " + " ".join(fmt(v) for v in (*c1, *c2, *p2)))
    parts.append("Z")
    return " ".join(parts)


def polar_shape(cx, cy, radius, samples=96, rotate_deg=0.0):
    """Points of a closed shape around (cx, cy); radius(theta) gives its outline."""
    rot = math.radians(rotate_deg)
    pts = []
    for i in range(samples):
        t = 2 * math.pi * i / samples
        r = radius(t)
        x, y = r[0] * math.cos(t), r[1] * math.sin(t)
        pts.append((cx + x * math.cos(rot) - y * math.sin(rot), cy + x * math.sin(rot) + y * math.cos(rot)))
    return pts


def ellipse(cx, cy, rx, ry, rotate_deg=0.0, samples=32):
    return polar_shape(cx, cy, lambda t: (rx, ry), samples, rotate_deg)


def transform(points, scale=1.0, dx=0.0, dy=0.0, pivot=(CENTER, CENTER)):
    px, py = pivot
    return [(px + (x - px) * scale + dx, py + (y - py) * scale + dy) for x, y in points]


def polyline(points):
    head, *rest = points
    return f"M {fmt(head[0])} {fmt(head[1])} " + " ".join(f"L {fmt(x)} {fmt(y)}" for x, y in rest)


def curve(p0, c1, c2, p1):
    return f"M {fmt(p0[0])} {fmt(p0[1])} C " + " ".join(fmt(v) for v in (*c1, *c2, *p1))


def rect(x, y, w, h):
    return f"M {fmt(x)} {fmt(y)} L {fmt(x + w)} {fmt(y)} L {fmt(x + w)} {fmt(y + h)} L {fmt(x)} {fmt(y + h)} Z"


def rounded_rect(x, y, w, h, r):
    k = r * 0.5523  # cubic approximation of a quarter circle
    return (
        f"M {fmt(x + r)} {fmt(y)} L {fmt(x + w - r)} {fmt(y)} "
        f"C {fmt(x + w - r + k)} {fmt(y)} {fmt(x + w)} {fmt(y + r - k)} {fmt(x + w)} {fmt(y + r)} "
        f"L {fmt(x + w)} {fmt(y + h - r)} "
        f"C {fmt(x + w)} {fmt(y + h - r + k)} {fmt(x + w - r + k)} {fmt(y + h)} {fmt(x + w - r)} {fmt(y + h)} "
        f"L {fmt(x + r)} {fmt(y + h)} "
        f"C {fmt(x + r - k)} {fmt(y + h)} {fmt(x)} {fmt(y + h - r + k)} {fmt(x)} {fmt(y + h - r)} "
        f"L {fmt(x)} {fmt(y + r)} "
        f"C {fmt(x)} {fmt(y + r - k)} {fmt(x + r - k)} {fmt(y)} {fmt(x + r)} {fmt(y)} Z"
    )


def fill(d, color):
    return {"d": d, "fill": color}


def stroke(d, color, width):
    return {"d": d, "stroke": color, "width": width}


# ---- the picture ----------------------------------------------------------------------------

def rosette(cx, cy, radius, lobes=12, depth=1.8):
    return polar_shape(cx, cy, lambda t: (radius + depth * math.cos(lobes * t),) * 2, samples=lobes * 12)


def background_layers(cx=CENTER, cy=CENTER, scale=1.0):
    """The tile behind the plum: a twelve-lobed rosette, a saffron ring and a soft centre."""
    return [
        fill(smooth_closed(rosette(cx, cy, 33 * scale, depth=1.8 * scale)), TEAL_LIGHT),
        stroke(smooth_closed(ellipse(cx, cy, 29.5 * scale, 29.5 * scale, samples=48)), SAFFRON, 1.1 * scale),
        fill(smooth_closed(ellipse(cx, cy, 27.5 * scale, 27.5 * scale, samples=48)), TEAL_GLOW),
    ]


# The plum, kept inside the 66 dp circle that no launcher mask cuts.
BODY_CX, BODY_CY, BODY_RX, BODY_RY = 53.5, 59.0, 19.5, 21.5


def plum_body():
    top = -math.pi / 2

    def outline(t):
        # A small dimple where the stem meets the fruit, and a slightly fuller bottom.
        dent = 1 - 0.05 * math.exp(-(((t - top + math.pi) % (2 * math.pi) - math.pi) / 0.2) ** 2)
        full = 1 + 0.03 * math.sin(t)
        return BODY_RX * dent * full, BODY_RY * dent

    return polar_shape(BODY_CX, BODY_CY, outline, samples=72)


def body_point(u, v):
    """A point in the body's bounding box, (0, 0) top left to (1, 1) bottom right."""
    return (BODY_CX - BODY_RX + 2 * BODY_RX * u, BODY_CY - BODY_RY + 2 * BODY_RY * v)


STEM_FROM, STEM_TO = (54.4, 39.6), (56.8, 30.6)
LEAF_BASE, LEAF_TIP = (56.2, 34.0), (70.5, 28.5)
LEAF_UPPER = ((59.5, 27.5), (65.5, 25.5))
LEAF_LOWER = ((66.0, 33.5), (60.0, 35.5))


def leaf_outline(points):
    return (
        f"M {fmt(points[0][0])} {fmt(points[0][1])} "
        f"C {fmt(points[1][0])} {fmt(points[1][1])} {fmt(points[2][0])} {fmt(points[2][1])} {fmt(points[3][0])} {fmt(points[3][1])} "
        f"C {fmt(points[4][0])} {fmt(points[4][1])} {fmt(points[5][0])} {fmt(points[5][1])} {fmt(points[0][0])} {fmt(points[0][1])} Z"
    )


def plum_layers(scale=1.0, dx=0.0, dy=0.0, pivot=(CENTER, CENTER)):
    t = lambda pts: transform(pts, scale, dx, dy, pivot)
    body = plum_body()
    leaf = t([LEAF_BASE, *LEAF_UPPER, LEAF_TIP, *LEAF_LOWER])
    midrib = t([LEAF_BASE, (61.0, 31.2), (66.0, 29.6), LEAF_TIP])
    seam = t([body_point(0.55, 0.06), body_point(0.71, 0.36), body_point(0.70, 0.70), body_point(0.56, 0.95)])
    stem = t([STEM_FROM, (55.4, 35.0), (56.2, 32.6), STEM_TO])
    return [
        stroke(curve(*stem), STEM, 2.4 * scale),
        fill(smooth_closed(t(body)), PLUM_DARK),
        fill(smooth_closed(t(transform(body, 0.9, -1.3, -1.6, pivot=(BODY_CX, BODY_CY)))), PLUM),
        fill(smooth_closed(t(ellipse(47.0, 51.5, 8.5, 11.0, rotate_deg=18))), GLOW),
        stroke(curve(*seam), SEAM, 1.7 * scale),
        fill(smooth_closed(t(ellipse(45.2, 49.0, 2.7, 5.6, rotate_deg=18))), SHINE),
        fill(leaf_outline(leaf), LEAF),
        stroke(curve(*midrib), LEAF_DARK, 0.9 * scale),
    ]


def plum_silhouette():
    """The monochrome layer: one colour, the shape alone."""
    leaf = [LEAF_BASE, *LEAF_UPPER, LEAF_TIP, *LEAF_LOWER]
    return [
        stroke(curve(STEM_FROM, (55.4, 35.0), (56.2, 32.6), STEM_TO), MONO, 2.4),
        fill(smooth_closed(plum_body()), MONO),
        fill(leaf_outline(leaf), MONO),
    ]


# ---- Android --------------------------------------------------------------------------------

VECTOR_HEADER = (
    '<?xml version="1.0" encoding="utf-8"?>\n'
    "<!-- Generated by tools/brand/brand.py: change the drawing there, not here. -->\n"
    '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
    '    android:width="{size}dp"\n'
    '    android:height="{size}dp"\n'
    '    android:viewportWidth="108"\n'
    '    android:viewportHeight="108">\n'
)


def vector_path(layer, indent="    "):
    if "fill" in layer:
        return f'{indent}<path\n{indent}    android:fillColor="{layer["fill"]}"\n{indent}    android:pathData="{layer["d"]}" />\n'
    return (
        f'{indent}<path\n{indent}    android:strokeColor="{layer["stroke"]}"\n'
        f'{indent}    android:strokeWidth="{fmt(layer["width"])}"\n'
        f'{indent}    android:strokeLineCap="round"\n'
        f'{indent}    android:pathData="{layer["d"]}" />\n'
    )


def write_vector(name, layers, size=108, clip=None, folder="drawable"):
    body = "".join(vector_path(layer, "        " if clip else "    ") for layer in layers)
    if clip:
        body = f'    <group>\n        <clip-path android:pathData="{clip}" />\n{body}    </group>\n'
    write(os.path.join(RES, folder, name + ".xml"), VECTOR_HEADER.format(size=size) + body + "</vector>\n")


def write_android():
    tile = [fill(rect(0, 0, CANVAS, CANVAS), TEAL), *background_layers()]
    write_vector("ic_launcher_background", tile)
    write_vector("ic_launcher_foreground", plum_layers())
    write_vector("ic_launcher_monochrome", plum_silhouette())
    # Android 7 has no adaptive icons (they start with Android 8, the -v26 folder): it gets a
    # framed tile, with the plum a little larger.
    inset, corner, zoom = 6.0, 20.0, 1.22
    framed = [fill(rect(0, 0, CANVAS, CANVAS), TEAL), *background_layers(scale=zoom), *plum_layers(scale=zoom)]
    frame = rounded_rect(inset, inset, CANVAS - 2 * inset, CANVAS - 2 * inset, corner)
    write_vector("ic_launcher", framed, size=48, clip=frame, folder="mipmap-anydpi")
    write(
        os.path.join(RES, "mipmap-anydpi-v26", "ic_launcher.xml"),
        '<?xml version="1.0" encoding="utf-8"?>\n'
        "<!-- Generated by tools/brand/brand.py. -->\n"
        '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
        '    <background android:drawable="@drawable/ic_launcher_background" />\n'
        '    <foreground android:drawable="@drawable/ic_launcher_foreground" />\n'
        '    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />\n'
        "</adaptive-icon>\n",
    )


# ---- PNG scenes (render.swift) --------------------------------------------------------------

def scene(path, width, height, window, layers, opaque):
    return {"file": path, "width": width, "height": height, "window": window, "opaque": opaque, "layers": layers}


def write_png_scenes(scene_file):
    tile = lambda window: [fill(rect(*window), TEAL), *background_layers()]
    icon_window = [14.0, 14.0, 80.0, 80.0]  # the icon without the margin launchers keep for masks
    logo_window = [25.0, 25.0, 58.0, 58.0]  # the plum alone, for the launch screen
    feature_h = CANVAS
    feature_w = feature_h * 1024 / 500
    feature_window = [CENTER - feature_w / 2, 0.0, feature_w, feature_h]
    # A wall of small tiles behind the medallion.
    tiles = []
    step = 27.0
    columns = int(feature_w / step) + 2
    for row in range(-1, int(feature_h / step) + 2):
        for column in range(-columns // 2, columns // 2 + 1):
            cx = CENTER + column * step + (step / 2 if row % 2 else 0.0)
            cy = CENTER + row * step - step / 2
            tiles.append(fill(smooth_closed(rosette(cx, cy, 8.5, lobes=8, depth=1.1)), TEAL_LIGHT))
    scenes = [
        scene(os.path.join(ASSETS, "AppIcon.appiconset", "AppIcon-1024.png"), 1024, 1024, icon_window,
              tile(icon_window) + plum_layers(), opaque=True),
        scene(os.path.join(STORE, "play", "icon-512.png"), 512, 512, icon_window,
              tile(icon_window) + plum_layers(), opaque=True),
        scene(os.path.join(STORE, "play", "feature-graphic.png"), 1024, 500, feature_window,
              [fill(rect(*feature_window), TEAL)] + tiles + background_layers() + plum_layers(), opaque=True),
    ]
    logo_points = 120
    for scale_suffix, factor in (("", 1), ("@2x", 2), ("@3x", 3)):
        scenes.append(scene(
            os.path.join(ASSETS, "LaunchLogo.imageset", f"LaunchLogo{scale_suffix}.png"),
            logo_points * factor, round(logo_points * factor * logo_window[3] / logo_window[2]), logo_window,
            plum_layers(), opaque=False,
        ))
    write(scene_file, json.dumps(scenes, indent=1))


def write_asset_catalog_json():
    write(os.path.join(ASSETS, "AppIcon.appiconset", "Contents.json"), json.dumps({
        "images": [{"filename": "AppIcon-1024.png", "idiom": "universal", "platform": "ios", "size": "1024x1024"}],
        "info": {"author": "xcode", "version": 1},
    }, indent=2) + "\n")
    write(os.path.join(ASSETS, "LaunchLogo.imageset", "Contents.json"), json.dumps({
        "images": [
            {"filename": "LaunchLogo.png", "idiom": "universal", "scale": "1x"},
            {"filename": "LaunchLogo@2x.png", "idiom": "universal", "scale": "2x"},
            {"filename": "LaunchLogo@3x.png", "idiom": "universal", "scale": "3x"},
        ],
        "info": {"author": "xcode", "version": 1},
    }, indent=2) + "\n")


def write(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as out:
        out.write(text)


def main():
    write_android()
    write_asset_catalog_json()
    scene_file = os.path.join(ROOT, "build", "brand", "scenes.json")
    write_png_scenes(scene_file)
    renderer = os.path.join(os.path.dirname(__file__), "render.swift")
    subprocess.run(["swift", renderer, scene_file], check=True)


if __name__ == "__main__":
    sys.exit(main())
