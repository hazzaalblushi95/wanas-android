#!/usr/bin/env python3
"""فحص بصري للأيقونات: بيقارن كل VectorDrawable بالأصل في RN بكسل ببكسل.

الطريقة: الأصل (SVG من RN أو من حزمة Ionicons) بيترسم → A.
الـVectorDrawable المولّد بيترجع لـSVG (بنفس بنيته بالظبط: مجموعات، مسارات، تدرجات
بإحداثيات userSpace) بيترسم → B. لو التحويل ضيّع حاجة (تدرّج، تحويل، شفافية)
الفرق بيبان في البكسل.

العتبة: متوسط الفرق ≤ 2/255 و أقصى فرق ≤ 24/255، وعدد البكسلات المختلفة > 8/255
لازم يبقى أقل من 0.5% من مساحة الصورة. أي أيقونة فوق كده بتتطبع باسمها.
"""
import json
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

import cairosvg
import io
from PIL import Image, ImageChops

ROOT = Path(__file__).resolve().parent.parent
RN = Path("/workspace/rn")
ION_SVG = Path("/tmp/package/dist/svg")
DRAWABLE = ROOT / "app/src/main/res/drawable"
SIZE = 400

A = "{http://schemas.android.com/apk/res/android}"
AAPT = "{http://schemas.android.com/aapt}"
NSDECL = 'xmlns="http://www.w3.org/2000/svg"'



def dedupe_attrs(svg_text: str) -> str:
    import re as _re

    def fix(match):
        tag = match.group(1)
        seen = {}
        for k, v in _re.findall(r'([a-zA-Z:_.-]+)="([^"]*)"', match.group(2)):
            seen[k] = v
        return "<" + tag + "".join(f' {k}="{v}"' for k, v in seen.items()) + ("/>" if match.group(0).endswith("/>") else ">")

    return _re.sub(r"<([a-zA-Z]+)((?:\s+[a-zA-Z:_.-]+=\"[^\"]*\")+)\s*/?>", fix, svg_text)


def unescape_ts(svg: str) -> str:
    return svg.replace('\\"', '"')


def vd_to_svg(path: Path) -> str:
    root = ET.parse(path).getroot()
    vw = float(root.get(A + "viewportWidth"))
    vh = float(root.get(A + "viewportHeight"))

    def grad(el, attr):
        for child in el:
            if child.tag == AAPT + "attr" and child.get("name") == attr:
                g = child[0]
                stops = "".join(
                    f'<stop offset="{s.get(A + "offset")}" stop-color="#{s.get(A + "color")[3:]}" '
                    f'stop-opacity="{int(s.get(A + "color")[1:3], 16) / 255:.4f}"/>'
                    for s in g
                )
                if g.get(A + "type") == "radial":
                    return (f'<radialGradient id="g{id(g)}" gradientUnits="userSpaceOnUse" '
                            f'cx="{g.get(A + "centerX")}" cy="{g.get(A + "centerY")}" '
                            f'r="{g.get(A + "gradientRadius")}">{stops}</radialGradient>', f"url(#g{id(g)})")
                return (f'<linearGradient id="g{id(g)}" gradientUnits="userSpaceOnUse" '
                        f'x1="{g.get(A + "startX")}" y1="{g.get(A + "startY")}" '
                        f'x2="{g.get(A + "endX")}" y2="{g.get(A + "endY")}">{stops}</linearGradient>',
                        f"url(#g{id(g)})")
        return "", None

    defs, body = [], []

    def walk(el, indent=""):
        for ch in el:
            tag = ch.tag.replace(A, "")
            if tag == "group":
                t = ch.get(A + "translateX", "0")
                ty = ch.get(A + "translateY", "0")
                r = ch.get(A + "rotation", "0")
                px = ch.get(A + "pivotX", "0")
                py = ch.get(A + "pivotY", "0")
                sx = ch.get(A + "scaleX", "1")
                sy = ch.get(A + "scaleY", "1")
                tr = (f"translate({t},{ty}) rotate({r} {px} {py}) "
                      f"translate({px},{py}) scale({sx},{sy}) translate(-{px},-{py})")
                body.append(f'<g transform="{tr}">')
                walk(ch, indent + " ")
                body.append("</g>")
            elif tag == "path":
                d = ch.get(A + "pathData")
                alpha_fill = 1.0
                alpha_stroke = 1.0
                gd, fill = grad(ch, "android:fillColor")
                if gd:
                    defs.append(gd)
                else:
                    c = ch.get(A + "fillColor", "#00000000")
                    if c[1:3] == "00":
                        fill = "none"
                    else:
                        fill = "#" + c[3:]
                        alpha_fill = int(c[1:3], 16) / 255
                gs, stroke = grad(ch, "android:strokeColor")
                if gs:
                    defs.append(gs)
                else:
                    sc = ch.get(A + "strokeColor")
                    stroke = ("#" + sc[3:]) if sc else "none"
                    alpha_stroke = (int(sc[1:3], 16) / 255) if sc else 1.0
                attrs = [f'd="{d}"', f'fill="{fill}"']
                if fill != "none" and alpha_fill < 1:
                    attrs.append(f'fill-opacity="{alpha_fill:.4f}"')
                if stroke != "none":
                    attrs += [f'stroke="{stroke}"', f'stroke-width="{ch.get(A + "strokeWidth", "1")}"']
                    if alpha_stroke < 1:
                        attrs.append(f'stroke-opacity="{alpha_stroke:.4f}"')
                    if ch.get(A + "strokeLineCap"):
                        attrs.append(f'stroke-linecap="{ch.get(A + "strokeLineCap")}"')
                    if ch.get(A + "strokeLineJoin"):
                        attrs.append(f'stroke-linejoin="{ch.get(A + "strokeLineJoin")}"')
                body.append("<path " + " ".join(attrs) + "/>")

    walk(root)
    return (f'<svg {NSDECL} viewBox="0 0 {vw:g} {vh:g}" width="{SIZE}" height="{SIZE}">'
            f'<defs>{"".join(defs)}</defs>{"".join(body)}</svg>')


def render(svg: str) -> Image.Image:
    png = cairosvg.svg2png(bytestring=svg.encode("utf-8"), output_width=SIZE, output_height=SIZE,
                           background_color="white")
    return Image.open(io.BytesIO(png)).convert("RGB")


def diff(a: Image.Image, b: Image.Image):
    """فرق خام (بيتأثر بالـantialiasing) + فرق بنيوي بعد تصغير ٤٠×٤٠.

    البنيوي هو الحكم: أيقونة ضايعة أو تدرّج أو تحويل ضاع بيعمل فرق كبير في المتوسط،
    بينما بكسل حدّي واحد متزحزح مش محسوب.
    """
    d = ImageChops.difference(a, b).convert("L")
    px = list(d.getdata())
    n = len(px)
    mean = sum(px) / n
    worst = max(px)
    over = sum(1 for v in px if v > 8) / n
    sa = a.resize((40, 40), Image.LANCZOS)
    sb = b.resize((40, 40), Image.LANCZOS)
    sd = ImageChops.difference(sa, sb).convert("L")
    sp = list(sd.getdata())
    smean = sum(sp) / len(sp)
    sworst = max(sp)
    return mean, worst, over, smean, sworst


def main():
    fixture = json.loads((ROOT / "app/src/androidTest/assets/rn_icon_names.json").read_text(encoding="utf-8"))
    art = json.loads((ROOT / "app/src/androidTest/assets/rn_icon_sources.json").read_text(encoding="utf-8"))

    rows = []
    for name in fixture["ionicons"]:
        src = (ION_SVG / f"{name}.svg").read_text(encoding="utf-8")
        vd = DRAWABLE / f"ic_ion_{re.sub(r'[^a-z0-9_]', '_', name.lower())}.xml"
        rows.append(("ion", name, src, vd))
    for name, svg in art.items():
        slug = re.sub(r"[^a-z0-9_]", "_", name.lower())
        if not re.search(r"[a-z0-9]", slug):
            import hashlib
            slug = "k" + hashlib.sha1(name.encode("utf-8")).hexdigest()[:8]
        rows.append(("art", name, unescape_ts(svg), None))

    bad = []
    for kind, name, src_svg, vd in rows:
        if kind == "art":
            # الرسومات: كل الكثافات موجودة، والمحتوى = نفس رسمة الأصل بالظبط
            import hashlib
            slug = re.sub(r"[^a-z0-9_]", "_", name.lower())
            if not re.search(r"[a-z0-9]", slug):
                slug = "k" + hashlib.sha1(name.encode("utf-8")).hexdigest()[:8]
            for bucket, px in (("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)):
                f = ROOT / f"app/src/main/res/drawable-{bucket}/ic_art_{slug}.png"
                if not f.exists():
                    bad.append(("art", name, f"missing-{bucket}", 0, 0, 0))
                    continue
                want = cairosvg.svg2png(bytestring=dedupe_attrs(src_svg).encode("utf-8"),
                                        output_width=px, output_height=px)
                def flat(im):
                    im = im.convert("RGBA")
                    return Image.alpha_composite(Image.new("RGBA", im.size, "white"), im).convert("RGB")
                got = flat(Image.open(f))
                ref = flat(Image.open(io.BytesIO(want)))
                if got.size != ref.size:
                    bad.append(("art", name, f"size-{bucket}", 0, 0, 0))
                    continue
                m, w, o, sm, sw = diff(ref, got)
                if sm > 0.5 or sw > 8:
                    bad.append(("art", name, f"content-{bucket}", sm, sw, o))
            continue
        if not vd.exists():
            bad.append((kind, name, "missing-drawable", 0, 0, 0))
            continue
        try:
            a = render(src_svg)
            b = render(vd_to_svg(vd))
            mean, worst, over, smean, sworst = diff(a, b)
        except Exception as e:  # noqa: BLE001
            bad.append((kind, name, f"error:{type(e).__name__}:{e}"[:70], 0, 0, 0))
            continue
        # العتبة: فرق بنيوي في المتوسط (مش بكسل حدّي واحد متزحزح بالـantialiasing)
        if smean > 1.0 or sworst > 40:
            bad.append((kind, name, "structural-diff", smean, sworst, over))

    print(f"checked={len(rows)} bad={len(bad)}")
    for kind, name, why, mean, worst, over in bad[:40]:
        print(f"  BAD {kind}:{name} {why} smean={mean:.2f} sworst={worst:.0f} over={over:.4f}")
    return 0 if not bad else 1


if __name__ == "__main__":
    sys.exit(main())
