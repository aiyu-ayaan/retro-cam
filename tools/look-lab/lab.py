#!/usr/bin/env python3
"""RetroCam look lab: renders photos through the app's own GLSL (core/gl/Shaders.kt) and filter modules
(filters/*/), so looks can be tuned and compared on a desktop GPU before a phone build.

    python lab.py photo.jpg [more.jpg] [--only ccd03,flash] [--out out/] [--width 1200]

Writes one JPEG per photo and camera, plus contact.jpg (every camera side by side). Needs moderngl, numpy and
pillow (see README.md). Headless EGL; on NVIDIA with glvnd set
__EGL_VENDOR_LIBRARY_FILENAMES=/usr/share/glvnd/egl_vendor.d/10_nvidia.json.
"""
import argparse, math, random, re, sys
from pathlib import Path

import moderngl
import numpy as np
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[2] / "apps/android"
SHADERS = ROOT / "core/src/main/java/com/aiyu/retrocam/core/gl/Shaders.kt"
STOCK = ROOT / "filters/api/src/main/kotlin/com/aiyu/retrocam/filter/FilmStock.kt"
BLOOM_LONG_SIDE = 448


# GLSL ES 1.00 section 3.6: reserved for future use. Desktop drivers accept some (half, flat); phone drivers do not.
ES_RESERVED = set("""asm class union enum typedef template this packed goto switch default inline noinline volatile
public static extern external interface flat long short double half fixed unsigned superp input output hvec2 hvec3
hvec4 dvec2 dvec3 dvec4 fvec2 fvec3 fvec4 sampler1D sampler3D sampler1DShadow sampler2DShadow sampler2DRect
sampler3DRect sampler2DRectShadow sizeof cast namespace using""".split())


def glsl(name):
    src = SHADERS.read_text()
    m = re.search(r'const val %s = """(.*?)"""' % name, src, re.S)
    if not m:
        sys.exit(f"{name} not found in {SHADERS}")
    code = re.sub(r"//[^\n]*", "", m.group(1))
    bad = ES_RESERVED & set(re.findall(r"[A-Za-z_]\w*", code))
    if bad:
        sys.exit(f"{name}: GLSL ES reserved word(s) {sorted(bad)}: phone drivers reject them")
    return m.group(1).replace("SAMPLER", "sampler2D")


# ---- Kotlin FilmStock values -> Python ---------------------------------------------------------------------------
CONST = {"IDENTITY": [1, 0, 0, 0, 1, 0, 0, 0, 1], "ZERO": [0, 0, 0], "ONE": [1, 1, 1], "ZERO6": [0] * 6}


def value(expr):
    expr = expr.strip()
    if expr in CONST:
        return CONST[expr]
    if expr in ("true", "false"):
        return expr == "true"
    if expr.startswith('"'):
        return expr.strip('"')
    if m := re.fullmatch(r"floatArrayOf\((.*)\)", expr, re.S):
        return [float(x.strip().rstrip("f")) for x in m.group(1).split(",") if x.strip()]
    if m := re.fullmatch(r"FloatArray\((\d+)\)", expr):
        return [0.0] * int(m.group(1))
    if m := re.fullmatch(r"FilmStock\.crosstalk\(([-\d.]+)f?\)", expr):
        k = float(m.group(1))
        return [1 - 2 * k, k, k, k, 1 - 2 * k, k, k, k, 1 - 2 * k]
    if " to " in expr:
        return None  # swatch, UI only
    return float(expr.rstrip("f"))


def split_args(body):
    """Top-level `name = expr` pairs of a Kotlin argument list."""
    body = re.sub(r"/\*.*?\*/", "", body, flags=re.S)
    body = re.sub(r"//[^\n]*", "", body)
    out, depth, cur = [], 0, ""
    for ch in body:
        depth += ch in "(["
        depth -= ch in ")]"
        if ch == "," and depth == 0:
            out.append(cur)
            cur = ""
        else:
            cur += ch
    out.append(cur)
    pairs = {}
    for part in out:
        part = re.sub(r"//[^\n]*", "", part).strip()
        if "=" in part:
            k, v = part.split("=", 1)
            k = k.replace("val ", "").split(":")[0].strip()
            pairs[k] = v.strip()
    return pairs


def defaults():
    src = STOCK.read_text()
    body = src[src.index("data class FilmStock(") + len("data class FilmStock("): src.index(") {\n    companion")]
    return {k: value(v) for k, v in split_args(body).items()}


def cameras():
    base = defaults()
    found = []
    for kt in sorted(ROOT.glob("filters/*/src/main/kotlin/**/*.kt")):
        src = kt.read_text()
        if "FilmStock(" not in src or "data class" in src:
            continue
        body = src[src.index("FilmStock(") + len("FilmStock("):]
        depth, end = 1, 0
        for i, ch in enumerate(body):
            depth += ch == "("
            depth -= ch == ")"
            if depth == 0:
                end = i
                break
        stock = dict(base)
        stock.update({k: value(v) for k, v in split_args(body[:end]).items()})
        order = re.search(r"override val order = (\d+)", src)
        stock["order"] = int(order.group(1)) if order else 1000
        found.append(stock)
    return sorted(found, key=lambda s: (s["order"], s["id"]))


# ---- The pipeline, mirrored from FilmPipeline.kt ----------------------------------------------------------------
class Pipeline:
    def __init__(self):
        self.ctx = moderngl.create_standalone_context(backend="egl")
        vert = "#version 100\n" + glsl("VERTEX")
        hdr = "#version 100\n"
        self.bright = self.ctx.program(vertex_shader=vert, fragment_shader=hdr + glsl("BRIGHT"))
        self.blur = self.ctx.program(vertex_shader=vert, fragment_shader=hdr + glsl("BLUR"))
        self.final = self.ctx.program(vertex_shader=vert, fragment_shader=hdr + glsl("FINAL"))
        quad = np.array([-1, -1, 0, 0, 1, -1, 1, 0, -1, 1, 0, 1, 1, 1, 1, 1], "f4")
        self.vbo = self.ctx.buffer(quad.tobytes())

    def vao(self, prog):
        return self.ctx.vertex_array(prog, [(self.vbo, "2f 2f", "aPos", "aUV")])

    @staticmethod
    def set(prog, name, val):
        if name in prog:
            prog[name].value = val

    def render(self, img: Image.Image, s: dict, seed=0.37, leak_seed=7):
        w, h = img.size
        ident = tuple(float(x) for x in np.eye(4).flatten())
        # Images are uploaded top row first; flip so vUV (0,0) is the bottom-left, as on the phone.
        tex = self.ctx.texture((w, h), 3, np.asarray(img.convert("RGB").transpose(Image.FLIP_TOP_BOTTOM)).tobytes())
        tex.filter = (moderngl.LINEAR, moderngl.LINEAR)
        tex.repeat_x = tex.repeat_y = False
        scale = BLOOM_LONG_SIDE / max(w, h)
        bw, bh = max(1, round(w * scale)), max(1, round(h * scale))
        btex = [self.ctx.texture((bw, bh), 4, dtype="f2") for _ in range(2)]
        for t in btex:
            t.filter = (moderngl.LINEAR, moderngl.LINEAR)
            t.repeat_x = t.repeat_y = False
        bfbo = [self.ctx.framebuffer([t]) for t in btex]

        bfbo[0].use(); tex.use(0)
        p = self.bright
        self.set(p, "uTex", 0); self.set(p, "uTexMatrix", ident)
        self.set(p, "uExposure", s["exposure"]); self.set(p, "uThreshold", min(max(s["bloomThreshold"], 0), 0.99))
        self.vao(p).render(moderngl.TRIANGLE_STRIP)
        for spacing in (1.0, 2.0):
            for src, dst, d in ((0, 1, (spacing / bw, 0.0)), (1, 0, (0.0, spacing / bh))):
                bfbo[dst].use(); btex[src].use(0)
                self.set(self.blur, "uTex", 0); self.set(self.blur, "uTexMatrix", ident); self.set(self.blur, "uDir", d)
                self.vao(self.blur).render(moderngl.TRIANGLE_STRIP)

        out = self.ctx.texture((w, h), 4)
        fbo = self.ctx.framebuffer([out]); fbo.use()
        tex.use(0); btex[0].use(1)
        p = self.final
        short = min(w, h)
        reach = max(1.0, short / 1500)
        m = s["channelMix"]
        rng = random.Random(leak_seed)
        along, side = rng.random(), rng.randrange(4)
        leak = [(along, 0.0), (along, 1.0), (0.0, along), (1.0, along)][side]
        u = {
            "uTex": 0, "uBloom": 1, "uTexMatrix": ident, "uRes": (float(w), float(h)),
            "uTexel": (reach / w, reach / h), "uStrength": 1.0, "uSeed": seed,
            "uExposure": s["exposure"], "uTemp": s["temperature"], "uTint": s["tint"],
            # Column-major upload of the row-major mix, like transpose3 + glUniformMatrix3fv(transpose=false).
            "uMix": (m[0], m[3], m[6], m[1], m[4], m[7], m[2], m[5], m[8]),
            "uRolloff": s["highlightRolloff"], "uBloomAmt": s["bloom"], "uHalation": s["halation"],
            "uHalColor": tuple(s["halationColor"]), "uContrast": s["contrast"], "uFade": s["fade"],
            "uSat": s["saturation"], "uShadowTint": tuple(s["shadowTint"]), "uHighTint": tuple(s["highlightTint"]),
            "uMono": 1.0 if s["mono"] else 0.0, "uSoftness": s["softness"],
            "uSlope": tuple(s["slope"]), "uOffset": tuple(s["offset"]), "uPower": tuple(s["power"]),
            "uHue": tuple(s["hueShift"]), "uHueSat": tuple(s["hueSat"]),
            "uHslOn": 1.0 if any(s["hueShift"]) or any(s["hueSat"]) else 0.0,
            "uJpeg": s["jpeg"], "uBlockPx": 8 * max(1.0, short / 1200), "uGrainColor": s["grainColor"],
            "uHotspot": s["hotspot"], "uDistortion": s["distortion"], "uSmear": s["smear"],
            "uSharpen": s["sharpen"], "uAberration": s["aberration"], "uVignette": s["vignette"],
            "uGrain": s["grain"], "uGrainPx": max(1.0, s["grainSize"] * short / 1080), "uChroma": s["chromaNoise"],
            "uLeak": s["lightLeak"], "uLeakPos": leak, "uDust": s["dust"],
        }
        missing = [k for k in p if k.startswith("u") and k not in u]
        if missing:
            sys.exit(f"lab.py does not set {missing}: mirror FilmPipeline.setLook")
        for k, v in u.items():
            self.set(p, k, v)
        self.vao(p).render(moderngl.TRIANGLE_STRIP)
        px = np.frombuffer(fbo.read(components=3), np.uint8).reshape(h, w, 3)[::-1]
        for o in (tex, out, fbo, *btex, *bfbo):
            o.release()
        return Image.fromarray(px.copy())


def date_stamp(img):
    """Orange '26 12 20 in the corner, like core/camera/DateStamp."""
    import datetime
    d = ImageDraw.Draw(img)
    size = max(12, img.width // 22)
    try:
        font = ImageFont.truetype("DejaVuSansMono-Bold.ttf", size)
    except OSError:
        font = ImageFont.load_default()
    text = datetime.date.today().strftime("'%y %m %d")
    d.text((img.width - size * 6.2, img.height - size * 2), text, fill=(255, 138, 30), font=font)
    return img


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("photos", nargs="+", type=Path)
    ap.add_argument("--only", help="comma-separated camera ids")
    ap.add_argument("--out", type=Path, default=Path("out"))
    ap.add_argument("--set", action="append", default=[], metavar="KEY=VALUE",
                    help="override a FilmStock value for this run, e.g. --set jpeg=0 (repeatable)")
    ap.add_argument("--width", type=int, default=1200, help="resize the long side (0 = keep)")
    a = ap.parse_args()
    cams = cameras()
    if a.only:
        keep = a.only.split(",")
        cams = [c for c in cams if c["id"] in keep]
    for kv in a.set:
        k, v = kv.split("=", 1)
        for c in cams:
            c[k] = value(v)
    a.out.mkdir(parents=True, exist_ok=True)
    pipe = Pipeline()
    for photo in a.photos:
        img = Image.open(photo).convert("RGB")
        if a.width and max(img.size) > a.width:
            img.thumbnail((a.width, a.width), Image.LANCZOS)
        tiles = [("Original", img)]
        for c in cams:
            res = pipe.render(img, c)
            if c["dateStamp"]:
                res = date_stamp(res)
            res.save(a.out / f"{photo.stem}_{c['id']}.jpg", quality=95)
            tiles.append((c["name"], res))
        cols = 4
        tw = 360
        th = round(tw * img.height / img.width)
        sheet = Image.new("RGB", (cols * tw, math.ceil(len(tiles) / cols) * (th + 28)), (20, 20, 20))
        d = ImageDraw.Draw(sheet)
        for i, (name, t) in enumerate(tiles):
            x, y = (i % cols) * tw, (i // cols) * (th + 28)
            sheet.paste(t.resize((tw, th), Image.LANCZOS), (x, y + 28))
            d.text((x + 8, y + 8), name, fill=(235, 235, 235))
        sheet.save(a.out / f"{photo.stem}_contact.jpg", quality=92)
        print(a.out / f"{photo.stem}_contact.jpg")


if __name__ == "__main__":
    main()
