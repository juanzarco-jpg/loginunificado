#!/usr/bin/env python3
"""Limpia el workspace DevSpace eliminando todo el contexto generado desde el requerimiento.

Uso: python cleanup.py <ruta/.devspace> [--dry-run]

Qué elimina/restaurar:
- *.md en .devspace/state/scratch/ (archivos temporales del docx_to_md)
- stories/US-0*/ (stories generadas por el skill, NO US-030 que es pre-existente)
- specs/product/spec.md, specs/architecture/spec.md, specs/modules/spec.md
  → se restauran a la plantilla "(pendiente)" de DevSpace
- project-spec.json → se restauran los campos al estado pre-contexto
  (requirements, decisions, notes, open_questions, agent_guidelines, summary, sources)
- assets/*.md → se eliminan las secciones de alineación añadidas por el skill

Qué NO toca:
- .devspace/skills/ (el skill mismo y sus scripts)
- .devspace/assets/* excepto las secciones añadidas por el skill
- .devspace/stories/US-030/ (historia pre-existente)
- .devspace/changes/ (historial de changes archivados)
- .devspace/traceability/, .devspace/mcp.json, etc.

--dry-run: imprime qué haría sin tocar nada.
"""
import glob
import json
import os
import re
import shutil
import sys


# ── Contenido de las plantillas "(pendiente)" ──────────────────────────────────

TEMPLATES = {
    "product": """\
# Product Spec

_Backlog estructurado (requisitos, historias, preguntas) en `project-spec.json`. Aquí va la narrativa de producto que no cabe ahí — no repitas el backlog._

## Visión y contexto
(pendiente)

## Experiencia y flujos clave
(pendiente)

## Decisiones de producto
(pendiente)
""",
    "architecture": """\
# Architecture Spec

_Tech stack, módulos y riesgos (resumen) en `project-spec.json`. Aquí va el DISEÑO técnico y el material de referencia para implementar — no repitas el resumen._

## Enfoque técnico
(pendiente)

## Datos y layouts de referencia
(pendiente — mapas, esquemas y tablas exactas provistas por el usuario, VERBATIM)

## Algoritmos y reglas clave
(pendiente)

## Decisiones técnicas
(pendiente)
""",
    "modules": """\
# Modules Spec

_Lista de módulos en `project-spec.json`. Aquí va el detalle de implementación por módulo._

## Detalle por módulo
(pendiente — por cada módulo: responsabilidad, contratos/interfaces, notas de implementación)
""",
}

# ── Patrones de archivos generados por el skill ───────────────────────────────

# Stories generadas: carpetas bajo stories/ cuyo id sea >= 31 y no sea US-030
def is_generated_story(folder_name):
    """True si la carpeta parece una story generada por el skill (no pre-existente)."""
    m = re.match(r"^US-(\d+)$", folder_name)
    if not m:
        return False
    num = int(m.group(1))
    return num >= 31  # US-030 es pre-existente (setup del proyecto)


def is_generated_story_json(path):
    """True si story.json tiene campos que el skill populó."""
    try:
        with open(path, encoding="utf-8") as f:
            d = json.load(f)
        # El skill llena linked_requirements, notes, acceptance_criteria con escenarios
        return bool(d.get("linked_requirements")) or bool(d.get("notes"))
    except Exception:
        return False


# ── Lógica de limpieza ────────────────────────────────────────────────────────

def clean(dev, dry_run=False):
    dev = os.path.abspath(dev)
    op = "DRY-RUN: " if dry_run else ""
    removed_files, removed_dirs, restored_files = [], [], []

    # ── 1. Archivos .md temporales en scratch ──────────────────────────────────
    scratch_dir = os.path.join(dev, "state", "scratch")
    if os.path.isdir(scratch_dir):
        for f in glob.glob(os.path.join(scratch_dir, "*.md")):
            print(f"{op}eliminar {f}")
            if not dry_run:
                os.remove(f)
            removed_files.append(f)

    # ── 2. Stories generadas (US-031, US-032, ...) ─────────────────────────────
    stories_dir = os.path.join(dev, "stories")
    if os.path.isdir(stories_dir):
        for folder in os.listdir(stories_dir):
            folder_path = os.path.join(stories_dir, folder)
            story_json = os.path.join(folder_path, "story.json")
            if os.path.isdir(folder_path) and is_generated_story(folder) and os.path.exists(story_json):
                print(f"{op}eliminar directorio {folder_path}/")
                if not dry_run:
                    shutil.rmtree(folder_path)
                removed_dirs.append(folder_path)

    # ── 3. Specs → restaurar plantilla "(pendiente)" ───────────────────────────
    for name, content in TEMPLATES.items():
        spec_path = os.path.join(dev, "specs", name, "spec.md")
        if os.path.isfile(spec_path):
            print(f"{op}restaurar {spec_path}")
            if not dry_run:
                with open(spec_path, "w", encoding="utf-8") as f:
                    f.write(content)
            restored_files.append(spec_path)

    # ── 4. project-spec.json → limpiar campos populados ───────────────────────
    spec_json = os.path.join(dev, "project-spec.json")
    if os.path.isfile(spec_json):
        with open(spec_json, encoding="utf-8") as f:
            spec = json.load(f)

        dirty = False
        fields_to_reset = {
            "summary": "",
            "tech_stack_detected": [],
            "modules": [],
            "risks": [],
            "requirements": {"functional": [], "non_functional": []},
            "suggested_requirements": {"functional": [], "non_functional": []},
            "decisions": [],
            "notes": [],
            "open_questions": [],
            "agent_guidelines": [],
            "sources": [],
        }
        for key, default in fields_to_reset.items():
            if key in spec and spec[key] != default:
                print(f"{op}project-spec.json: reset '{key}'")
                if not dry_run:
                    spec[key] = default
                dirty = True

        # user_stories: eliminar entradas generadas (dejar US-030 si existe)
        if "user_stories" in spec:
            original = [u for u in spec["user_stories"] if u.get("id") == "US-030"]
            if len(spec["user_stories"]) != len(original):
                print(f"{op}project-spec.json: reset 'user_stories' (conserva US-030)")
                if not dry_run:
                    spec["user_stories"] = original
                dirty = True

        if dirty and not dry_run:
            with open(spec_json, "w", encoding="utf-8") as f:
                json.dump(spec, f, ensure_ascii=False, indent=2)
                f.write("\n")

    # ── 5. assets/*.md → eliminar secciones de alineación añadidas ─────────────
    # Busca líneas que marquen inicio de sección de alineación del skill
    ALIGN_MARKER = "## 11. Alineación con el requerimiento docx"
    assets_dir = os.path.join(dev, "assets")
    if os.path.isdir(assets_dir):
        for fname in os.listdir(assets_dir):
            if not fname.endswith(".md"):
                continue
            fpath = os.path.join(assets_dir, fname)
            with open(fpath, encoding="utf-8") as f:
                lines = f.readlines()
            marker_idx = None
            for i, line in enumerate(lines):
                if ALIGN_MARKER in line:
                    marker_idx = i
                    break
            if marker_idx is not None:
                # Eliminar desde marker hasta el final del archivo
                trimmed = lines[:marker_idx]
                # Eliminar líneas vacías finales que queden antes del marker
                while trimmed and trimmed[-1].strip() == "":
                    trimmed.pop()
                print(f"{op}assets/{fname}: eliminar líneas {marker_idx + 1}-{len(lines)}")
                if not dry_run:
                    with open(fpath, "w", encoding="utf-8") as f:
                        f.write("".join(trimmed).rstrip() + "\n")
                restored_files.append(fpath)

    # ── Resumen ────────────────────────────────────────────────────────────────
    print()
    if dry_run:
        print("DRY-RUN terminado: no se hizo ningún cambio.")
    else:
        print("Limpieza completada.")
    print(f"  Archivos eliminados: {len(removed_files)}")
    print(f"  Directorios eliminados: {len(removed_dirs)}")
    print(f"  Archivos restaurados: {len(restored_files)}")


def main():
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    dev = sys.argv[1]
    dry_run = "--dry-run" in sys.argv
    if dry_run:
        print("=== DRY RUN — ningún archivo será modificado ===\n")
    sys.stdout.reconfigure(encoding="utf-8")
    clean(dev, dry_run=dry_run)


if __name__ == "__main__":
    main()
