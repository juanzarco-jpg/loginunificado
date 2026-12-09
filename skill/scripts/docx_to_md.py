#!/usr/bin/env python3
"""docx -> markdown con solo stdlib (headings, listas, tablas). Sin imágenes.

Uso: python docx_to_md.py <entrada.docx> [salida.md]   (sin salida -> stdout)
"""
import re
import sys
import zipfile
import xml.etree.ElementTree as ET

W = "{http://schemas.openxmlformats.org/wordprocessingml/2006/main}"


def heading_styles(z):
    """styleId -> nivel, leyendo styles.xml (funciona con Word en español/inglés)."""
    out = {}
    if "word/styles.xml" not in z.namelist():
        return out
    for s in ET.fromstring(z.read("word/styles.xml")).iter(W + "style"):
        name = s.find(W + "name")
        m = re.match(r"(heading|t[ií]tulo)\s*(\d)", (name.get(W + "val") if name is not None else "").lower())
        if m:
            out[s.get(W + "styleId")] = int(m.group(2))
    return out


def para_text(p):
    parts = []
    for n in p.iter():
        if n.tag == W + "t":
            parts.append(n.text or "")
        elif n.tag == W + "tab":
            parts.append(" ")
        elif n.tag == W + "br":
            parts.append("\n")
    return "".join(parts).strip()


def render_para(p, heads):
    txt = para_text(p)
    if not txt:
        return None
    ppr = p.find(W + "pPr")
    style = ppr.find(W + "pStyle").get(W + "val") if ppr is not None and ppr.find(W + "pStyle") is not None else ""
    if style in heads:
        return "#" * heads[style] + " " + txt
    if ppr is not None and ppr.find(W + "numPr") is not None:
        return "- " + txt
    return txt


def render_table(tbl, heads):
    rows = []
    for tr in tbl.iter(W + "tr"):
        cells = []
        for tc in tr.findall(W + "tc"):
            cell = " <br> ".join(filter(None, (render_para(p, {}) for p in tc.iter(W + "p"))))
            cells.append(cell.replace("|", "\\|") or " ")
        rows.append(cells)
    if not rows:
        return None
    width = max(len(r) for r in rows)
    rows = [r + [" "] * (width - len(r)) for r in rows]
    lines = ["| " + " | ".join(rows[0]) + " |", "|" + "---|" * width]
    lines += ["| " + " | ".join(r) + " |" for r in rows[1:]]
    return "\n".join(lines)


def convert(path):
    with zipfile.ZipFile(path) as z:
        heads = heading_styles(z)
        body = ET.fromstring(z.read("word/document.xml")).find(W + "body")
    blocks = []
    for el in body:
        if el.tag == W + "p":
            blocks.append(render_para(el, heads))
        elif el.tag == W + "tbl":
            blocks.append(render_table(el, heads))
    return "\n\n".join(b for b in blocks if b) + "\n"


if __name__ == "__main__":
    if len(sys.argv) < 2 or not sys.argv[1].lower().endswith(".docx"):
        sys.exit("Uso: python docx_to_md.py <entrada.docx> [salida.md]  (.doc legacy no soportado)")
    md = convert(sys.argv[1])
    if len(sys.argv) > 2:
        with open(sys.argv[2], "w", encoding="utf-8") as f:
            f.write(md)
    else:
        sys.stdout.reconfigure(encoding="utf-8")
        sys.stdout.write(md)
