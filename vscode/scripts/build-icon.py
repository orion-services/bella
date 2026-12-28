"""Rebuild media/orion-bella-favicon.woff from bella-icon.svg (requires fonttools)."""

from pathlib import Path
from xml.etree import ElementTree

from fontTools.fontBuilder import FontBuilder
from fontTools.misc.timeTools import timestampSinceEpoch
from fontTools.pens.cu2quPen import Cu2QuPen
from fontTools.pens.transformPen import TransformPen
from fontTools.pens.ttGlyphPen import TTGlyphPen
from fontTools.svgLib.path import parse_path


def main():
    media = Path(__file__).resolve().parents[1] / "media"
    svg = ElementTree.parse(media / "bella-icon.svg").getroot()
    left, top, width, height = map(float, svg.attrib["viewBox"].split())
    em = 1024
    glyph_name = "orionBella"
    pen = TTGlyphPen(None)
    # Map the full viewBox to the em square, with SVG's top at the font ascent.
    sx, sy = em / width, em / height
    transform = (sx, 0, 0, -sy, -left * sx, em + top * sy)
    svg_pen = TransformPen(Cu2QuPen(pen, max_err=0.5), transform)
    for path in svg.findall("{http://www.w3.org/2000/svg}path"):
        parse_path(path.attrib["d"], svg_pen)

    builder = FontBuilder(em, isTTF=True)
    builder.setupGlyphOrder([".notdef", glyph_name])
    builder.setupCharacterMap({0xE001: glyph_name})
    builder.setupGlyf({".notdef": TTGlyphPen(None).glyph(), glyph_name: pen.glyph()})
    x_min = builder.font["glyf"][glyph_name].xMin
    builder.setupHorizontalMetrics({".notdef": (em, 0), glyph_name: (em, x_min)})
    builder.setupHorizontalHeader(ascent=em, descent=0)
    builder.setupOS2(sTypoAscender=em, sTypoDescender=0, usWinAscent=em, usWinDescent=0)
    builder.setupNameTable({
        "familyName": "Orion Bella Icons",
        "styleName": "Regular",
        "fullName": "Orion Bella Icons Regular",
        "psName": "OrionBellaIcons-Regular",
    })
    builder.setupPost()
    builder.font["head"].flags |= 2  # Each glyph's left side bearing equals its xMin.
    builder.font.recalcTimestamp = False
    builder.font["head"].created = builder.font["head"].modified = timestampSinceEpoch(0)
    builder.font.flavor = "woff"
    builder.save(media / "orion-bella-favicon.woff")


if __name__ == "__main__":
    main()
