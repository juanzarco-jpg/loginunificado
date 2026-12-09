#!/usr/bin/env python3
"""Verifica el contexto DevSpace generado contra el requerimiento (markdown).

Uso: python verify.py <ruta/.devspace> <requerimiento.md>
Sale con código 1 si algún chequeo FALLA. Los avisos (WARN) no fallan.
"""
import glob
import json
import os
import re
import sys

ID = re.compile(r"\b(?:RF|RNF|DEC|OQ|NOTE|SUG)-\d{3}\b")
fails, warns = [], []


def check(ok, msg, warn=False):
    if ok:
        print("PASS", msg)
    else:
        print("WARN" if warn else "FAIL", msg)
        (warns if warn else fails).append(msg)


def load(p):
    with open(p, encoding="utf8") as f:
        return json.load(f)


def read(p):
    with open(p, encoding="utf8") as f:
        return f.read()


def norm(s):
    # Normaliza texto para comparación: elimina formato markdown (negrita, cursiva)
    # y colapsa espacios/tabs en un solo espacio. Ej: "**Escenario 1:** título" → "Escenario 1: título"
    s = re.sub(r"\*\*(.+?)\*\*", r"\1", s)
    s = re.sub(r"\*(.+?)\*", r"\1", s)
    s = re.sub(r"__(.+?)__", r"\1", s)
    s = re.sub(r"_(.+?)_", r"\1", s)
    return re.sub(r"\s+", " ", s).strip()


def doc_scenarios(md):
    """Extrae bloques de escenario del documento convertido a markdown.

    El documento puede tener títulos de escenario en negrita markdown
    (p. ej. "**Escenario 1:** reserva válida") u otros formatos.
    El parser acepta el patrón en cualquier posición del párrafo, no solo
    al inicio. Cada escenario incluye su título y todas las líneas siguientes
    que no sean un encabezado de sección.

    Retorna: lista de listas de strings (cada string = un párrafo del bloque).
    """
    out, cur = [], None
    ESCENARIO_RX = re.compile(r"Escenario \d+:")
    for p in (p.strip() for p in md.split("\n\n")):
        if not p:
            continue
        if ESCENARIO_RX.search(p):
            cur = [p]
            out.append(cur)
        elif p.startswith("#"):
            cur = None
        elif cur is not None:
            cur.append(p)
    return out


def main(dev, docpath):
    md = read(docpath)
    spec = load(os.path.join(dev, "project-spec.json"))

    # 1. contrato
    try:
        import jsonschema
        jsonschema.validate(spec, load(os.path.join(dev, "project-spec.schema.json")))
        check(True, "project-spec.json valida contra su schema")
    except ImportError:
        check(False, "jsonschema no instalado: schema NO validado (pip install jsonschema)", warn=True)
    except Exception as e:  # noqa: PGH003
        check(False, f"project-spec.json no valida: {str(e).splitlines()[0]}")

    stories = {}
    for p in sorted(glob.glob(os.path.join(dev, "stories", "*", "story.json"))):
        s = load(p)
        stories[s["id"]] = s
        if os.path.basename(os.path.dirname(p)) != s["id"]:
            check(False, f"{p}: id {s['id']} no coincide con la carpeta")
    try:
        import jsonschema
        sch = load(os.path.join(dev, "story.schema.json"))
        for s in stories.values():
            jsonschema.validate(s, sch)
        check(True, f"{len(stories)} stories validan contra su schema")
    except ImportError:
        pass
    except Exception as e:  # noqa: PGH003
        check(False, f"story no valida: {str(e).splitlines()[0]}")

    # 2. ids
    ids = [x["id"] for k in ("functional", "non_functional") for x in spec["requirements"][k]]
    ids += [x["id"] for k in ("decisions", "notes", "open_questions") for x in spec.get(k, [])]
    ids += [
        x["id"]
        for k in ("functional", "non_functional")
        for x in spec.get("suggested_requirements", {}).get(k, [])
    ]
    check(len(ids) == len(set(ids)), f"{len(ids)} ids únicos (RF/RNF/DEC/NOTE/OQ/SUG)")

    # 3. reglas de negocio: en product spec y referenciadas por alguna HU
    product_p = os.path.join(dev, "specs", "product", "spec.md")
    product = read(product_p) if os.path.exists(product_p) else ""
    story_text = " ".join(
        s.get("notes", "") + " " + s.get("description", "") + " ".join(s.get("acceptance_criteria", []))
        for s in stories.values()
    )
    rns = sorted(set(re.findall(r"\bRN-\d+\b", md)))
    miss_p = [r for r in rns if r not in product]
    miss_s = [r for r in rns if r not in story_text]
    check(not miss_p, f"{len(rns)} RN del doc presentes en product spec" + (f" (faltan {miss_p})" if miss_p else ""))
    check(not miss_s, f"{len(rns)} RN del doc referenciadas por alguna HU" + (f" (faltan {miss_s})" if miss_s else ""))

    # 4. escenarios verbatim (usa norm() para ignorar negrita markdown)
    blocks = doc_scenarios(md)
    crit = [c for s in stories.values() for c in s.get("acceptance_criteria", []) if c.startswith("Escenario")]
    check(len(blocks) == len(crit), f"escenarios: doc={len(blocks)} stories={len(crit)}")
    ncrit = [norm(c.replace(" | ", " ")) for c in crit]
    bad = [b[0] for b in blocks if not any(all(norm(l) in c for l in b) for c in ncrit)]
    check(not bad, "cada escenario del doc está verbatim en un acceptance_criteria" + (f" (sin match: {bad})" if bad else ""))

    # 5. referencias
    known = set(ids)
    broken = [(i, r) for i, s in stories.items() for r in s.get("linked_requirements", []) if r not in known]
    check(not broken, "linked_requirements de las stories existen" + (f" ({broken})" if broken else ""))
    cited = set()
    for f in glob.glob(os.path.join(dev, "specs", "*", "spec.md")):
        cited |= set(ID.findall(read(f)))
    check(cited <= known, "ids citados en specs existen" + (f" (inexistentes: {sorted(cited - known)})" if cited - known else ""))

    # 6. decisiones de stack citan el doc
    arch = [d for d in spec.get("decisions", []) if d.get("type") == "arquitectura"]
    uncited = [d["id"] for d in arch if "§" not in d["text"] and "doc" not in d["text"].lower()]
    check(not uncited, "decisiones de arquitectura citan su sección del doc" + (f" (sin cita: {uncited})" if uncited else ""), warn=True)

    # 6b. pilares: secciones mandatorias (references/especificacion-ia.md) y sin historias en product
    pillars = {
        "product": {
            "Objetivo de negocio": r"objetivo de negocio",
            "Criterios de éxito": r"criterios de [eé]xito",
            "In Scope": r"in scope",
            "Out of Scope": r"out of scope",
            "Casos de borde": r"casos de borde",
            "Always": r"\balways\b",
            "Ask first": r"ask first",
            "Never": r"\bnever\b",
        },
        "architecture": {
            "Stack": r"tech stack|stack",
            "Estructura": r"estructura",
            "Arranque": r"arranque|bootstrap",
            "Comandos": r"comandos",
            "Pruebas": r"pruebas",
            "Estilo": r"estilo",
            "Git": r"\bgit\b",
            "Boundaries": r"boundaries|l[ií]mites",
            "Esquema de datos": r"esquema de datos|data schema",
            "Observabilidad": r"observabilidad",
        },
        "modules": {
            "Módulo 0": r"m[oó]dulo 0|\bM0\b",
            "Catálogo": r"cat[aá]logo",
            "SoC": r"separaci[oó]n de conceptos|\bsoc\b",
            "Contratos": r"contratos",
            "Secuencial": r"secuencial",
        },
    }
    for name, req in pillars.items():
        p = os.path.join(dev, "specs", name, "spec.md")
        txt = read(p) if os.path.exists(p) else ""
        if len(txt.strip().splitlines()) < 5:
            check(False, f"specs/{name}/spec.md vacío o stub", warn=True)
            continue
        heads = " ".join(l.lower() for l in txt.splitlines() if l.startswith("#"))
        body = txt.lower()
        missing = [k for k, rx in req.items() if not re.search(rx, heads if k not in ("Always", "Ask first", "Never") else body, re.I)]
        check(not missing, f"specs/{name}: secciones mandatorias" + (f" (faltan {missing})" if missing else ""))
    if re.search(r"^#+ .*historias? de usuario", product, re.I | re.M):
        check(False, "specs/product no debe incluir sección de Historias de Usuario (viven en stories/)")
    else:
        check(True, "specs/product sin sección de Historias de Usuario")

    # 6c. assets: cada uno enlazado (link relativo válido) en el spec correcto
    import importlib.util
    here = os.path.dirname(os.path.abspath(__file__))
    mod = importlib.util.spec_from_file_location("assets_vs_doc", os.path.join(here, "assets_vs_doc.py"))
    avd = importlib.util.module_from_spec(mod)
    mod.loader.exec_module(avd)
    assets = sorted(glob.glob(os.path.join(dev, "assets", "*.md")))
    link = re.compile(r"\]\(([^)\s#]+)(?:#[^)]*)?\)")
    links = {}  # spec -> {ruta absoluta de asset enlazado}
    under = {}  # (spec, ruta) -> lista de pilas de encabezados bajo las que aparece el link
    broken = []
    for name in ("product", "architecture", "modules"):
        p = os.path.join(dev, "specs", name, "spec.md")
        got, stack = set(), []
        if os.path.exists(p):
            for ln in read(p).splitlines():
                h = re.match(r"(#+)\s+(.*)", ln)
                if h:
                    stack = [(lv, t) for lv, t in stack if lv < len(h.group(1))] + [(len(h.group(1)), h.group(2))]
                for href in link.findall(ln):
                    if "assets/" not in href.replace("\\", "/"):
                        continue
                    target = os.path.normpath(os.path.join(os.path.dirname(p), href))
                    if os.path.exists(target):
                        got.add(target)
                        under.setdefault((name, target), []).append([t for _, t in stack])
                    else:
                        broken.append(f"{name}: {href}")
        links[name] = got
    if assets:
        check(not broken, "links a assets resuelven" + (f" (rotos: {broken})" if broken else ""))
        for a in assets:
            n = os.path.basename(a)
            spec, section, sure = avd.destination(n)
            ab = os.path.normpath(a)
            if len(read(a).strip().splitlines()) < 5:
                check(False, f"asset {n} casi vacío: verificar contenido", warn=True)
            if ab in links.get(spec, set()):
                rx = avd.SECTION_RX.get(section, "")
                in_section = any(re.search(rx, " ".join(st), re.I) for st in under.get((spec, ab), []))
                if in_section:
                    check(True, f"asset {n} enlazado en specs/{spec} § {section}")
                else:
                    check(False, f"asset {n} enlazado en specs/{spec} fuera de § {section} (sugerida por nombre; confirmar)", warn=True)
            elif any(ab in v for v in links.values()):
                where = [k for k, v in links.items() if ab in v]
                check(False, f"asset {n} enlazado en {where}; por nombre se sugería specs/{spec} § {section} (confirmar)", warn=True)
            else:
                check(False, f"asset {n} sin enlazar; corresponde a specs/{spec} § {section}")

    # 7. campos derivados no vacíos por error
    for k in ("user_stories", "changes_index"):
        check(k in spec, f"{k} presente (derivado, no editar a mano)", warn=True)

    print(f"\nRESULTADO: {len(fails)} FAIL, {len(warns)} WARN")
    return 1 if fails else 0


if __name__ == "__main__":
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    sys.stdout.reconfigure(encoding="utf-8")
    sys.exit(main(sys.argv[1], sys.argv[2]))
