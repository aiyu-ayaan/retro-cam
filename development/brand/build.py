#!/usr/bin/env python3
"""Builds every RetroCam logo SVG from one set of constants. Run: python3 development/brand/build.py

The Instant mark: an instant print (gold card, thick bottom border) whose window holds a lens disc (film red).
Geometry is on a 256 grid; the Android drawables reuse the same path data at scale 0.25.
"""
from pathlib import Path

from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.ttLib import TTFont

OUT = Path(__file__).parent / "logo"
FONT = "/usr/share/fonts/opentype/montserrat/Montserrat-Bold.otf"  # SIL OFL 1.1: logo use allowed

GOLD, RED, DARKROOM, PAPER = "#F2B84B", "#E8553A", "#2B1A12", "#F6EBDD"

# Master geometry (256 grid). Card 176x200 r20; window 136x124 r10 (bottom border 56 = the print's chin);
# disc r42 centred in the window.
CARD = "M60,28H196A20,20 0 0 1 216,48V208A20,20 0 0 1 196,228H60A20,20 0 0 1 40,208V48A20,20 0 0 1 60,28Z"
WINDOW = "M70,48H186A10,10 0 0 1 196,58V162A10,10 0 0 1 186,172H70A10,10 0 0 1 60,162V58A10,10 0 0 1 70,48Z"
DISC = "M128,68A42,42 0 1 0 128,152A42,42 0 1 0 128,68Z"
# Small-size cut (<= 24 px): wider borders and gaps so the window and disc stay open at 16 px.
WINDOW_SM = "M72,52H184A8,8 0 0 1 192,60V156A8,8 0 0 1 184,164H72A8,8 0 0 1 64,156V60A8,8 0 0 1 72,52Z"
DISC_SM = "M128,74A34,34 0 1 0 128,142A34,34 0 1 0 128,74Z"


def svg(body, w=256, h=256, title="RetroCam"):
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {w} {h}" width="{w}" height="{h}"><title>{title}</title>{body}</svg>\n'


def mark(card, disc, window=WINDOW, d=DISC):
    """Card with a real window hole, disc on top: works on any background."""
    if card == disc:
        return f'<path fill="{card}" fill-rule="evenodd" d="{CARD}{window}{d}"/>'
    return f'<path fill="{card}" fill-rule="evenodd" d="{CARD}{window}"/><path fill="{disc}" d="{d}"/>'


def wordmark(height):
    """'RetroCam' outlined from Montserrat Bold; cap height scaled to `height`. Returns (path_d, width)."""
    font = TTFont(FONT)
    cmap, glyphs, hmtx = font.getBestCmap(), font.getGlyphSet(), font["hmtx"]
    s = height / font["OS/2"].sCapHeight
    track = 0.01 * font["head"].unitsPerEm  # slight tracking; the logo is read small
    # Optical kerning (font units) for the pairs that open up in this word.
    kern = {("R", "e"): -20, ("t", "r"): -10, ("r", "o"): -10, ("o", "C"): 20, ("C", "a"): -10}
    x, parts, prev = 0.0, [], None
    for ch in "RetroCam":
        if prev:
            x += kern.get((prev, ch), 0)
        g = cmap[ord(ch)]
        pen = SVGPathPen(glyphs)
        glyphs[g].draw(TransformPen(pen, (s, 0, 0, -s, x * s, height)))
        parts.append(pen.getCommands())
        x += hmtx[g][0] + track
        prev = ch
    return "".join(parts), (x - track) * s


def animated():
    """Web twin of the splash, element by element: print ejects, window opens, disc develops paper to red.
    Reduced motion shows the final mark."""
    css = f"""
    .card,.win,.disc{{transform-box:fill-box;transform-origin:center}}
    .card{{fill:{GOLD};animation:eject .4s cubic-bezier(.2,0,0,1) both}}
    .win{{fill:{DARKROOM};animation:open .36s cubic-bezier(.2,0,0,1) .16s both}}
    .disc{{fill:{RED};animation:pop .42s cubic-bezier(.34,1.56,.64,1) .32s both,develop .36s linear .5s both}}
    @keyframes eject{{from{{opacity:0;transform:translateY(28px) scale(.8)}}}}
    @keyframes open{{from{{transform:scale(0)}}}}
    @keyframes pop{{from{{opacity:0;transform:scale(.3)}}}}
    @keyframes develop{{from{{fill:{PAPER}}}}}
    @media (prefers-reduced-motion:reduce){{.card,.win,.disc{{animation:none}}}}"""
    # The window is painted in the background colour (a hole cannot be animated), so this file carries its tile.
    return svg(f'<style>{css}</style><rect width="256" height="256" fill="{DARKROOM}"/>'
               f'<path class="card" d="{CARD}"/><path class="win" d="{WINDOW}"/><path class="disc" d="{DISC}"/>',
               title="RetroCam (animated)")


def main():
    OUT.mkdir(exist_ok=True)
    files = {
        "instant.svg": svg(mark("#000", "#000")),
        "instant-color.svg": svg(mark(GOLD, RED)),             # on darkroom / dark photos
        "instant-color-light.svg": svg(mark(DARKROOM, RED)),  # on paper / white
        "instant-small.svg": svg(mark("#000", "#000", WINDOW_SM, DISC_SM)),
        "instant-small-color.svg": svg(mark(GOLD, RED, WINDOW_SM, DISC_SM)),
    }
    # Lockups: cap height = window height (124), so the word lines up with the print's image area.
    wd, ww = wordmark(124)
    files["wordmark.svg"] = svg(f'<path d="{wd}"/>', round(ww) + 1, 124)
    gap = 56  # = the print's chin: clear space and lockup gap share one unit
    hw = 176 + gap + round(ww)

    def horiz(c, dsc, t):
        return svg(f'<g transform="translate(-40 0)">{mark(c, dsc)}</g>'
                   f'<path fill="{t}" transform="translate({176 + gap} 48)" d="{wd}"/>', hw, 256)

    files["lockup-horizontal.svg"] = horiz("#000", "#000", "#000")
    files["lockup-horizontal-color.svg"] = horiz(GOLD, RED, PAPER)
    files["lockup-horizontal-color-light.svg"] = horiz(DARKROOM, RED, DARKROOM)
    ws = 0.6 * ww  # stacked: word at 0.6 so it sits under the card's width
    sw = round(max(ws, 176))
    sh = round(200 + gap * 0.6 + 124 * 0.6)

    def stacked(c, dsc, t):
        return svg(f'<g transform="translate({(sw - 176) / 2 - 40} -28)">{mark(c, dsc)}</g>'
                   f'<g transform="translate({(sw - ws) / 2} {200 + gap * 0.6}) scale(0.6)"><path fill="{t}" d="{wd}"/></g>', sw, sh)

    files["lockup-stacked.svg"] = stacked("#000", "#000", "#000")
    files["lockup-stacked-color.svg"] = stacked(GOLD, RED, PAPER)
    # Store / launcher tile: darkroom square, mark at the adaptive-icon scale (66/108 safe zone).
    files["app-icon.svg"] = svg(f'<rect width="256" height="256" fill="{DARKROOM}"/>'
                                f'<g transform="translate(128 128) scale(0.6) translate(-128 -128)">{mark(GOLD, RED)}</g>')
    files["instant-animated.svg"] = animated()
    for name, text in files.items():
        (OUT / name).write_text(text)
    print(f"wrote {len(files)} files to {OUT}")


if __name__ == "__main__":
    main()
