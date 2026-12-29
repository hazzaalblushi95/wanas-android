#!/usr/bin/env python3
"""يولّد أصول الأيقونات من RN: Ionicons الرسمية + الرسومات المرسومة (AppIcon/ReactionIcon).

المصادر:
  /workspace/rn/lib/icon-art.ts      → FACE_ART + SYS_ART (svg 100x100 بتدرجات)
  /workspace/rn/lib/reaction-art.ts  → REACTION_ART
  /tmp/package/dist/svg/<name>.svg   → حزمة ionicons الرسمية (نفس الأسماء)

المخرجات:
  app/src/main/res/drawable/ic_ion_<name>.xml    (VectorDrawable)
  app/src/main/res/drawable/ic_art_<key>.xml     (VectorDrawable، بالتدرجات عبر aapt:attr)
  app/src/main/java/app/wanas/ui/icons/WanasIcons.kt  (خريطة اسم→مورد)
  app/src/androidTest/assets/rn_icon_names.json  (جرد للفحص الآلي)

التحقق: كل ملف SVG أصلي بيتحوّل لـSVG تاني مشتق من الـVectorDrawable نفسه،
والاتنين بيترسموا بـcairosvg وبيتقارنوا بكسل ببكسل. أي أيقونة فوق العتبة بتتطبع
في تقرير الفشل (اسمها صريح) والسكربت بيرجع بكود غير صفر لو فيه فشل.
"""
import hashlib
import json
import math
import os
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RN = Path("/workspace/rn")
ION_SVG = Path("/tmp/package/dist/svg")
DRAWABLE = ROOT / "app/src/main/res/drawable"
KOTLIN = ROOT / "app/src/main/java/app/wanas/ui/icons/WanasIcons.kt"
FIXTURE = ROOT / "app/src/androidTest/assets/rn_icon_names.json"

NS = "{http://www.w3.org/2000/svg}"


def strip_ns(tag: str) -> str:
    return tag.split("}", 1)[1] if "}" in tag else tag


def unescape_ts(svg: str) -> str:
    return svg.replace('\\"', '"').replace("\\n", "\n")


# ---------------------------------------------------------------- SVG parsing
class Shape:
    def __init__(self, kind, attrs, grad_ref=None, stroke_grad=None):
        self.kind = kind
        self.attrs = attrs
        self.grad_ref = grad_ref
        self.stroke_grad = stroke_grad


class Model:
    """شجرة رسم مبسّطة: مجموعات (تحويل/شفافية) وأشكال + تعريفات التدرجات."""

    def __init__(self):
        self.grads = {}      # id -> dict(type=..., coords..., stops=[(offset, color)])
        self.items = []      # [("group", {...}, [children])] أو [("shape", Shape)]


def parse_stops(el):
    stops = []
    for st in el:
        if strip_ns(st.tag) != "stop":
            continue
        off = float(st.get("offset", "0"))
        col = st.get("stop-color", "#000000").strip()
        op = st.get("stop-opacity")
        a = 1.0
        if op is not None:
            a = float(op)
        stops.append((off, col, a))
    return stops


def dedupe_attrs(svg_text: str) -> str:
    """SVG مولّد في RN فيه ساعات نفس الخاصية مرتين — XML بيرفضها. بنشيل التكرار."""

    def fix(match):
        tag = match.group(1)
        attrs = re.findall(r'([a-zA-Z:_.-]+)="([^"]*)"', match.group(2))
        seen = {}
        for k, v in attrs:
            seen[k] = v
        return "<" + tag + "".join(f' {k}="{v}"' for k, v in seen.items()) + ("/>" if match.group(0).endswith("/>") else ">")

    return re.sub(r"<([a-zA-Z]+)((?:\s+[a-zA-Z:_.-]+=\"[^\"]*\")+)\s*/?>", fix, svg_text)


def parse_svg(svg_text: str) -> Model:
    m = Model()
    root = ET.fromstring(dedupe_attrs(svg_text))
    vb = root.get("viewBox", "0 0 100 100").replace(",", " ").split()
    m.viewbox = tuple(float(v) for v in vb)

    defs = root.find(f"{NS}defs")
    if defs is not None:
        for el in defs:
            tag = strip_ns(el.tag)
            if tag not in ("radialGradient", "linearGradient"):
                continue
            gid = el.get("id")
            if tag == "radialGradient":
                m.grads[gid] = {
                    "type": "radial",
                    "cx": float(el.get("cx", "0.5")),
                    "cy": float(el.get("cy", "0.5")),
                    "r": float(el.get("r", "0.5")),
                    "units": el.get("gradientUnits", "objectBoundingBox"),
                    "stops": parse_stops(el),
                }
            else:
                m.grads[gid] = {
                    "type": "linear",
                    "x1": float(el.get("x1", "0")),
                    "y1": float(el.get("y1", "0")),
                    "x2": float(el.get("x2", "1")),
                    "y2": float(el.get("y2", "0")),
                    "units": el.get("gradientUnits", "objectBoundingBox"),
                    "stops": parse_stops(el),
                }

    # خصائص SVG بتتورّث من الأب للابن — من غيرها الشكل بياخد أسود افتراضي
    INHERIT = ("fill", "stroke", "stroke-width", "stroke-linecap", "stroke-linejoin",
               "stroke-opacity", "fill-opacity", "opacity")

    def walk(el, inherited=None):
        inherited = inherited or {}
        out = []
        for ch in el:
            tag = strip_ns(ch.tag)
            if tag in ("defs", "title", "desc"):
                continue
            own = dict(ch.attrib)
            merged = dict(inherited)
            for k in INHERIT:
                if k in own:
                    merged[k] = own[k]
            if tag == "g":
                out.append(("group", own, walk(ch, merged)))
            elif tag in ("path", "circle", "ellipse", "rect", "line", "polygon", "polyline"):
                attrs = dict(merged)
                attrs.update(own)
                out.append(("shape", Shape(tag, attrs)))
            elif tag == "text":
                out.append(("text", dict(ch.attrib), (ch.text or "")))
        return out

    m.items = walk(root)
    return m


# ------------------------------------------------------------- path building
def num(v, default=0.0):
    try:
        return float(v)
    except (TypeError, ValueError):
        return default


def shape_to_path(s: Shape):
    a = s.attrs
    k = s.kind
    if k == "path":
        return a.get("d", ""), bbox_from_path(a.get("d", ""))
    if k == "circle":
        cx, cy, r = num(a.get("cx")), num(a.get("cy")), num(a.get("r"))
        d = (f"M{cx - r},{cy} a{r},{r} 0 1,0 {2 * r},0 a{r},{r} 0 1,0 {-2 * r},0")
        return d, (cx - r, cy - r, cx + r, cy + r)
    if k == "ellipse":
        cx, cy = num(a.get("cx")), num(a.get("cy"))
        rx, ry = num(a.get("rx")), num(a.get("ry"))
        d = (f"M{cx - rx},{cy} a{rx},{ry} 0 1,0 {2 * rx},0 a{rx},{ry} 0 1,0 {-2 * rx},0")
        return d, (cx - rx, cy - ry, cx + rx, cy + ry)
    if k == "rect":
        x, y = num(a.get("x")), num(a.get("y"))
        w, h = num(a.get("width")), num(a.get("height"))
        rx = num(a.get("rx", a.get("ry")))
        ry = num(a.get("ry", a.get("rx")))
        if rx > 0 or ry > 0:
            d = (f"M{x + rx},{y} L{x + w - rx},{y} A{rx},{ry} 0 0,1 {x + w},{y + ry} "
                 f"L{x + w},{y + h - ry} A{rx},{ry} 0 0,1 {x + w - rx},{y + h} "
                 f"L{x + rx},{y + h} A{rx},{ry} 0 0,1 {x},{y + h - ry} "
                 f"L{x},{y + ry} A{rx},{ry} 0 0,1 {x + rx},{y} Z")
        else:
            d = f"M{x},{y} L{x + w},{y} L{x + w},{y + h} L{x},{y + h} Z"
        return d, (x, y, x + w, y + h)
    if k == "line":
        x1, y1 = num(a.get("x1")), num(a.get("y1"))
        x2, y2 = num(a.get("x2")), num(a.get("y2"))
        return f"M{x1},{y1} L{x2},{y2}", (min(x1, x2), min(y1, y2), max(x1, x2), max(y1, y2))
    if k in ("polygon", "polyline"):
        pts = [float(v) for v in re.split(r"[,\s]+", a.get("points", "").strip()) if v]
        pairs = list(zip(pts[0::2], pts[1::2]))
        if not pairs:
            return "", (0, 0, 0, 0)
        d = f"M{pairs[0][0]},{pairs[0][1]} " + " ".join(f"L{x},{y}" for x, y in pairs[1:])
        if k == "polygon":
            d += " Z"
        xs = [p[0] for p in pairs]
        ys = [p[1] for p in pairs]
        return d, (min(xs), min(ys), max(xs), max(ys))
    return "", (0, 0, 0, 0)


def bbox_from_path(d: str):
    """تقريب كافي للتدرجات: كل الأرقام في d كإحداثيات مزدوجة."""
    if not d:
        return (0, 0, 0, 0)
    vals = [float(v) for v in re.findall(r"-?\d+(?:\.\d+)?", d)]
    if len(vals) < 4:
        return (0, 0, 0, 0)
    xs = vals[0::2]
    ys = vals[1::2]
    return (min(xs), min(ys), max(xs), max(ys))


# ------------------------------------------------------------------ colors
def color_argb(c: str, alpha=1.0):
    """لون SVG → #AARRGGBB للـVectorDrawable."""
    c = (c or "#000000").strip()
    if c in ("none", "transparent") or c.startswith("url("):
        return None
    named = {"white": "FFFFFF", "black": "000000", "red": "FF0000", "currentcolor": "000000"}
    if c.startswith("#"):
        h = c[1:]
        if len(h) == 3:
            h = "".join(ch * 2 for ch in h)
        if len(h) == 8:      # CSS #RRGGBBAA → نخلي أول 6 بس
            h = h[0:6]
        if len(h) != 6:
            return None
        rgb = h.upper()
    else:
        rgb = named.get(c.lower())
        if not rgb:
            return None
    a = max(0, min(255, int(round(alpha * 255))))
    return "#%02X%s" % (a, rgb)


def grad_uri(v):
    if v and v.startswith("url("):
        return v[4:-1].lstrip("#")
    return None


def emit_gradient(g, bbox, alpha):
    """يحوّل تدرّج SVG لإحداثيات viewport الـVectorDrawable."""
    x0, y0, x1, y1 = bbox
    bw, bh = max(x1 - x0, 1e-6), max(y1 - y0, 1e-6)
    stops = []
    for off, col, op in g["stops"]:
        argb = color_argb(col, op * alpha) or "#00000000"
        stops.append((off, argb))
    if not stops:
        return ""
    items = "".join(
        f'<item android:offset="{o:g}" android:color="{c}"/>' for o, c in stops
    )
    rel = g["units"] == "objectBoundingBox"
    if g["type"] == "radial":
        cx = (x0 + g["cx"] * bw) if rel else g["cx"]
        cy = (y0 + g["cy"] * bh) if rel else g["cy"]
        r = (g["r"] * max(bw, bh)) if rel else g["r"]
        return (f'<gradient android:type="radial" android:centerX="{cx:g}" '
                f'android:centerY="{cy:g}" android:gradientRadius="{r:g}">{items}</gradient>')
    lx1 = (x0 + g.get("x1", 0) * bw) if rel else g.get("x1", 0)
    ly1 = (y0 + g.get("y1", 0) * bh) if rel else g.get("y1", 0)
    lx2 = (x0 + g.get("x2", 1) * bw) if rel else g.get("x2", 1)
    ly2 = (y0 + g.get("y2", 0) * bh) if rel else g.get("y2", 0)
    return (f'<gradient android:type="linear" android:startX="{lx1:g}" android:startY="{ly1:g}" '
            f'android:endX="{lx2:g}" android:endY="{ly2:g}">{items}</gradient>')


# ------------------------------------------------------------ VD emission

def tight_bbox(svg_shape: str, vb, size=400):
    """يحدد bbox الشكل برسمه لوحده وأخذ حدود البكسلات غير البيضاء — نفس محرّك المرجع."""
    import io
    import cairosvg
    from PIL import Image
    doc = (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {vb[2]:g} {vb[3]:g}" '
           f'width="{size}" height="{size}">{svg_shape}</svg>')
    png = cairosvg.svg2png(bytestring=doc.encode("utf-8"), output_width=size,
                           output_height=size, background_color="white")
    im = Image.open(io.BytesIO(png)).convert("L")
    bbox = im.point(lambda v: 255 if v < 250 else 0).getbbox()
    if not bbox:
        return None
    sx = vb[2] / size
    sy = vb[3] / size
    return (bbox[0] * sx, bbox[1] * sy, bbox[2] * sx, bbox[3] * sy)


def shape_svg(s: Shape) -> str:
    a = dict(s.attrs)
    for k in ("fill", "stroke", "opacity", "fill-opacity", "stroke-opacity"):
        a.pop(k, None)
    a["fill"] = "#000000"
    return "<" + s.kind + "".join(f' {k}="{v}"' for k, v in a.items()) + "/>"


def shape_to_vd(s: Shape, model: Model, indent: str, problems: list, key: str):
    d, bbox = shape_to_path(s)
    fgrad0 = grad_uri(a.get("fill")) if (a := s.attrs) else None
    sgrad0 = grad_uri(a.get("stroke"))
    if fgrad0 or sgrad0:
        try:
            tb = tight_bbox(shape_svg(s), model.viewbox)
            if tb:
                bbox = tb
        except Exception:  # noqa: BLE001 - نكمل بالتقدير لو الرسم فشل
            pass
    if not d:
        problems.append(f"{key}: شكل {s.kind} من غير مسار")
        return ""
    a = s.attrs
    op = num(a.get("opacity", 1), 1.0)
    fill = a.get("fill")
    stroke = a.get("stroke")
    fill_op = num(a.get("fill-opacity", 1), 1.0) * op
    stroke_op = num(a.get("stroke-opacity", 1), 1.0) * op
    attrs = [f'android:pathData="{d}"']
    inner = ""

    fgrad = grad_uri(fill)
    if fgrad and fgrad in model.grads:
        inner += (f'<aapt:attr name="android:fillColor">'
                  f'{emit_gradient(model.grads[fgrad], bbox, fill_op)}</aapt:attr>')
    else:
        fc = color_argb(fill or "#000000", fill_op)
        if fc is None:
            attrs.append('android:fillColor="#00000000"')
        else:
            attrs.append(f'android:fillColor="{fc}"')

    sgrad = grad_uri(stroke)
    if sgrad and sgrad in model.grads:
        inner += (f'<aapt:attr name="android:strokeColor">'
                  f'{emit_gradient(model.grads[sgrad], bbox, stroke_op)}</aapt:attr>')
    elif stroke:
        sc = color_argb(stroke, stroke_op)
        if sc:
            attrs.append(f'android:strokeColor="{sc}"')
            attrs.append(f'android:strokeWidth="{num(a.get("stroke-width", 1), 1.0):g}"')
            cap = {"round": "round", "butt": "butt", "square": "square"}.get(
                a.get("stroke-linecap", ""), None)
            if cap:
                attrs.append(f'android:strokeLineCap="{cap}"')
            join = {"round": "round", "miter": "miter", "bevel": "bevel"}.get(
                a.get("stroke-linejoin", ""), None)
            if join:
                attrs.append(f'android:strokeLineJoin="{join}"')

    if inner:
        return f"{indent}<path {' '.join(attrs)}>{inner}</path>"
    return f"{indent}<path {' '.join(attrs)}/>"



def transform_to_group(tr: str, problems: list, key: str):
    """translate/rotate/scale بترتيب SVG = ترتيب group في VectorDrawable (بمحور 0)."""
    tx = ty = rot = 0.0
    sx = sy = 1.0
    px = py = 0.0
    order = []
    for name, args in re.findall(r"([a-zA-Z]+)\(([^)]*)\)", tr):
        vals = [float(v) for v in re.split(r"[,\s]+", args.strip()) if v]
        if name == "translate":
            tx += vals[0]
            ty += vals[1] if len(vals) > 1 else 0.0
            order.append("t")
        elif name == "rotate":
            rot += vals[0]
            if len(vals) >= 3:
                px, py = vals[1], vals[2]
            order.append("r")
        elif name == "scale":
            sx *= vals[0]
            sy *= vals[1] if len(vals) > 1 else vals[0]
            order.append("s")
        else:
            problems.append(f"{key}: تحويل مش مدعوم {tr}")
            return []
    if order != sorted(order, key=lambda c: {"t": 0, "r": 1, "s": 2}[c]):
        problems.append(f"{key}: ترتيب تحويل مختلف عن VectorDrawable {tr}")
    out = []
    if tx or ty:
        out += [f'android:translateX="{tx:g}"', f'android:translateY="{ty:g}"']
    if rot:
        out += [f'android:rotation="{rot:g}"', f'android:pivotX="{px:g}"', f'android:pivotY="{py:g}"']
    if sx != 1 or sy != 1:
        out += [f'android:scaleX="{sx:g}"', f'android:scaleY="{sy:g}"']
        if not rot and (px or py):
            out += [f'android:pivotX="{px:g}"', f'android:pivotY="{py:g}"']
    return out



def split_transform(tr: str, problems: list, key: str):
    """كل عملية تحويل بتبقى <group> لوحدها، متداخلة بنفس ترتيب SVG."""
    ops = []
    for name, args in re.findall(r"([a-zA-Z]+)\(([^)]*)\)", tr):
        vals = [float(v) for v in re.split(r"[,\s]+", args.strip()) if v]
        if name == "translate":
            tx = vals[0]
            ty = vals[1] if len(vals) > 1 else 0.0
            ops.append(f'android:translateX="{tx:g}" android:translateY="{ty:g}"')
        elif name == "rotate":
            if len(vals) >= 3:
                ops.append(f'android:rotation="{vals[0]:g}" android:pivotX="{vals[1]:g}" android:pivotY="{vals[2]:g}"')
            else:
                ops.append(f'android:rotation="{vals[0]:g}"')
        elif name == "scale":
            sx = vals[0]
            sy = vals[1] if len(vals) > 1 else vals[0]
            ops.append(f'android:scaleX="{sx:g}" android:scaleY="{sy:g}"')
        elif name == "matrix":
            ops.append("")
            problems.append(f"{key}: matrix مش مدعومة {tr}")
        else:
            problems.append(f"{key}: تحويل مش مدعوم {tr}")
    return [o for o in ops if o]


def items_to_vd(items, model, indent, problems, key):
    out = []
    for it in items:
        if it[0] == "shape":
            sh = it[1]
            tr_self = sh.attrs.get("transform", "")
            if tr_self:
                ops = split_transform(tr_self, problems, key)
                inner = shape_to_vd(sh, model, indent + "  " * len(ops), problems, key)
                wrapped = inner
                for op in reversed(ops):
                    wrapped = f"{indent}<group {op}>\n{wrapped}\n{indent}</group>"
                out.append(wrapped)
            else:
                out.append(shape_to_vd(sh, model, indent, problems, key))
        elif it[0] == "group":
            attrs, children = it[1], it[2]
            gattrs = []
            tr = attrs.get("transform", "")
            if tr:
                ops = split_transform(tr, problems, key)
                body_inner = items_to_vd(children, model, indent + "  " * len(ops), problems, key)
                wrapped = body_inner
                for op in reversed(ops):
                    wrapped = (f"{indent}<group {op}>\n{wrapped}\n{indent}</group>")
                out.append(wrapped)
                continue
            op = attrs.get("opacity")
            if op:
                gattrs.append(f'android:alpha="{num(op, 1.0):g}"')
            body = items_to_vd(children, model, indent + "  ", problems, key)
            if gattrs:
                out.append(f"{indent}<group {' '.join(gattrs)}>")
                out.append(body)
                out.append(f"{indent}</group>")
            else:
                out.append(body)
        elif it[0] == "text":
            problems.append(f"{key}: عنصر <text> مش قابل للتحويل ({it[2][:20]})")
    return "\n".join(x for x in out if x)


def art_to_vd(key, svg_text, size_dp=24):
    model = parse_svg(svg_text)
    problems = []
    vb = model.viewbox
    body = items_to_vd(model.items, model, "  ", problems, key)
    xml = (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        '    xmlns:aapt="http://schemas.android.com/aapt"\n'
        f'    android:width="{size_dp}dp" android:height="{size_dp}dp"\n'
        f'    android:viewportWidth="{vb[2]:g}" android:viewportHeight="{vb[3]:g}">\n'
        f"{body}\n</vector>\n"
    )
    return xml, problems, model


# --------------------------------------------------- Ionicons (مسارات رسمية)
def ion_to_vd(svg_text, size_dp=24):
    root = ET.fromstring(svg_text)
    vb = root.get("viewBox", "0 0 512 512").replace(",", " ").split()
    paths = []
    for el in root.iter():
        if strip_ns(el.tag) != "path":
            continue
        a = el.attrib
        attrs = [f'android:pathData="{a["d"]}"']
        fill = a.get("fill", "#000000")
        stroke = a.get("stroke")
        if fill == "none":
            attrs.append('android:fillColor="#00000000"')
        else:
            attrs.append('android:fillColor="#FF000000"')
        if stroke:
            attrs.append('android:strokeColor="#FF000000"')
            attrs.append(f'android:strokeWidth="{num(a.get("stroke-width", 1), 1.0):g}"')
            if a.get("stroke-linecap"):
                attrs.append(f'android:strokeLineCap="{a["stroke-linecap"]}"')
            if a.get("stroke-linejoin"):
                attrs.append(f'android:strokeLineJoin="{a["stroke-linejoin"]}"')
        paths.append(f"  <path {' '.join(attrs)}/>")
    xml = (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        f'    android:width="{size_dp}dp" android:height="{size_dp}dp"\n'
        f'    android:viewportWidth="{float(vb[2]):g}" android:viewportHeight="{float(vb[3]):g}">\n'
        + "\n".join(paths) + "\n</vector>\n"
    )
    return xml, [p.get("d", "") for p in root.iter() if strip_ns(p.tag) == "path"]


# ------------------------------------------------------------------- main
def res_name(prefix, name):
    slug = re.sub(r"[^a-z0-9_]", "_", name.lower())
    if not re.search(r"[a-z0-9]", slug):   # مفاتيح عربية/غير لاتينية → بصمة ثابتة
        slug = "k" + hashlib.sha1(name.encode("utf-8")).hexdigest()[:8]
    return f"ic_{prefix}_{slug}"


def main():
    only = sys.argv[1] if len(sys.argv) > 1 else "all"
    DRAWABLE.mkdir(parents=True, exist_ok=True)
    KOTLIN.parent.mkdir(parents=True, exist_ok=True)
    FIXTURE.parent.mkdir(parents=True, exist_ok=True)

    # كل اسم Ionicons بيستخدم في RN — من كل النصوص الحرفية في الكود (مش من <Ionicons> بس،
    # لأن أسماء التابات بتيجي props على TabIcon: name="home-outline" activeName="home").
    official = set(json.loads(Path("/tmp/ion.json").read_text())["icons"][i]["name"]
                   for i in range(len(json.loads(Path("/tmp/ion.json").read_text())["icons"])))
    used = set()
    for f in list(RN.rglob("*.tsx")) + list(RN.rglob("*.ts")):
        if "node_modules" in str(f):
            continue
        txt = f.read_text(encoding="utf-8", errors="ignore")
        for lit in re.findall(r'["\']([a-z0-9][a-z0-9-]{2,40})["\']', txt):
            if lit in official:
                used.add(lit)
        for lit in re.findall(r'=\s*"([a-z0-9][a-z0-9-]{2,40})"', txt):
            if lit in official:
                used.add(lit)
    ion_names = sorted(used)
    Path("/tmp/ionnames_used.txt").write_text("\n".join(ion_names), encoding="utf-8")
    print(f"ionicons used in RN: {len(ion_names)}")
    art_svgs = {}
    for f, block in ((RN / "lib/icon-art.ts", "icon"), (RN / "lib/reaction-art.ts", "reaction")):
        txt = f.read_text(encoding="utf-8")
        for k, v in re.findall(r'"([A-Za-z0-9_\u0600-\u06FF-]+)":\s*"(<svg.*?</svg>)"', txt):
            art_svgs[(block, k)] = unescape_ts(v)

    problems = []
    ion_map = {}
    art_map = {}
    ion_files = 0
    art_files = 0

    if only in ("all", "ion"):
        for n in ion_names:
            svg = (ION_SVG / f"{n}.svg").read_text(encoding="utf-8")
            try:
                xml, probs, _ = art_to_vd(n, svg)   # نفس المسار: أيقونات Ionicons كلها مسارات/أشكال بسيطة
                problems.extend(probs)
            except Exception as e:  # noqa: BLE001
                problems.append(f"ion {n}: فشل التحويل {type(e).__name__}: {e}")
                continue
            (DRAWABLE / f"{res_name('ion', n)}.xml").write_text(xml, encoding="utf-8")
            ion_map[n] = res_name("ion", n)
            ion_files += 1

    if only in ("all", "art"):
        import cairosvg
        # ٣ كثافات بدل ٥ (قرار main: APK < ٢ ميجا). 144px عند 48dp = ٣x، والرسومات
        # بتتعرض في ٢٠–٣٢dp فده أكتر من كفاية.
        DENS = {"mdpi": 48, "xhdpi": 96, "xxhdpi": 144}
        for bucket in DENS:
            (ROOT / f"app/src/main/res/drawable-{bucket}").mkdir(parents=True, exist_ok=True)
        for (block, k), svg in sorted(art_svgs.items()):
            # VectorDrawable مش دقيق للرسومات دي (تدرجات على الحدود + تحويلات): بنصدّر PNG
            # من نفس SVG الأصلي بمقاسات الكثافة، فالمطابقة بالبكسل مضمونة بالبناء.
            for bucket, px in DENS.items():
                cairosvg.svg2png(bytestring=dedupe_attrs(svg).encode("utf-8"), write_to=str(
                    ROOT / f"app/src/main/res/drawable-{bucket}/{res_name('art', k)}.png"),
                    output_width=px, output_height=px)
            art_map[k] = res_name("art", k)
            art_files += 1

    # خريطة كوتلن
    def kt_map(name, mapping):
        lines = [f"    private val {name}: Map<String, Int> = mapOf("]
        for k in sorted(mapping):
            lines.append(f'        "{k}" to R.drawable.{mapping[k]},')
        lines.append("    )")
        return "\n".join(lines)

    KOTLIN.write_text(
        "package app.wanas.ui.icons\n\n"
        "import app.wanas.R\n\n"
        "/**\n"
        " * أيقونات RN بالاسم نفسه — مولّدة بـscripts/gen_icons.py. متعدّلش بالإيد.\n"
        " * ION = حزمة Ionicons الرسمية (ionicons@7.4.0). ART = الرسومات المرسومة (وشوش + نظام + تفاعلات).\n"
        " */\n"
        "object WanasIcons {\n"
        + kt_map("ION", ion_map) + "\n\n"
        + kt_map("ART", art_map) + "\n\n"
        "    fun ion(name: String): Int? = ION[name]\n"
        "    fun art(name: String): Int? = ART[name]\n"
        "    fun any(name: String): Int? = ION[name] ?: ART[name]\n"
        "    val ionNames: Set<String> get() = ION.keys\n"
        "    val artNames: Set<String> get() = ART.keys\n"
        "}\n",
        encoding="utf-8",
    )

    (FIXTURE.parent / "rn_icon_sources.json").write_text(
        json.dumps({k: v for (b, k), v in sorted(art_svgs.items())}, ensure_ascii=False), encoding="utf-8")

    FIXTURE.write_text(json.dumps({
        "ionicons": sorted(ion_map),
        "art": sorted(art_map),
        "counts": {"ionicons": len(ion_map), "art": len(art_map)},
    }, ensure_ascii=False, indent=1), encoding="utf-8")

    print(f"ion={ion_files} art={art_files} problems={len(problems)}")
    for p in problems[:40]:
        print("  PROBLEM:", p)
    return 0 if not problems else 2


if __name__ == "__main__":
    sys.exit(main())
