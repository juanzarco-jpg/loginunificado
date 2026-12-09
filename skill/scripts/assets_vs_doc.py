#!/usr/bin/env python3
"""Detecta conflictos entre los assets existentes y el requerimiento (markdown).

Uso: python assets_vs_doc.py <ruta/.devspace/assets> <requerimiento.md>

Heurística por vocabulario (no entiende semántica): para cada término
tecnológico/funcional muestra si los assets lo usan y el documento lo
EXCLUYE (sección 'Fuera de alcance') o ni lo menciona. Cada línea es un
candidato a open_question; confirmar leyendo ambos textos.
"""
import glob
import os
import re
import sys

TERMS = {
    "PostgreSQL": r"postgres",
    "MySQL/SQLite/Mongo": r"mysql|sqlite|mongo",
    "Redis": r"redis",
    "ORM (Prisma/Drizzle)": r"prisma|drizzle|typeorm|sequelize",
    "Base de datos / persistencia": r"base de datos|migraci[oó]n|\bsql\b",
    "Docker Compose / varios contenedores": r"docker[- ]compose|dos contenedores|2 contenedores",
    "Autenticación / sesión / usuarios": r"inicio de sesi|login|autentic|\bjwt\b|oauth|cookie",
    "Roles / permisos": r"\broles?\b|permisos|admin",
    "Cancelar / editar": r"cancelar|editar|modificar reserva",
    "Notificaciones / correo": r"notificaci|correo",
    "Recurrentes": r"recurrent",
}


# Asset (por nombre de archivo) -> spec y sección donde debe enlazarse. Primer match gana.
ASSET_DEST = [
    (r"esquema|datos|schema|modelo", "architecture", "Esquema de datos"),
    (r"git|rama|commit", "architecture", "Flujo de Git"),
    (r"estilo|convenci|nomenclatura|codigo|código", "architecture", "Estilo de código"),
    (r"design|identidad|visual|marca|\bux\b|\bui\b", "product", "Identidad visual y Design System"),
    (r"negocio|reglas|glosario|dominio|requisit", "product", "Reglas de negocio"),
    (r"m[oó]dulo", "modules", "Catálogo de módulos"),
]


# Sección -> regex que debe cumplir algún encabezado (el propio o un ancestro) bajo el que va el link.
SECTION_RX = {
    "Esquema de datos": r"esquema de datos|data schema",
    "Flujo de Git": r"\bgit\b",
    "Estilo de código": r"estilo",
    "Identidad visual y Design System": r"identidad|design system",
    "Reglas de negocio": r"reglas de negocio",
    "Catálogo de módulos": r"cat[aá]logo",
    "Referencias (clasificar a mano)": r"referencias",
}


def destination(name):
    """(spec, sección, certero) para un asset según su nombre de archivo."""
    for rx, spec, section in ASSET_DEST:
        if re.search(rx, name.lower()):
            return spec, section, True
    return "architecture", "Referencias (clasificar a mano)", False


def read(p):
    with open(p, encoding="utf8") as f:
        return f.read()


def out_of_scope(md):
    lines, grab, buf = md.splitlines(), False, []
    for ln in lines:
        if re.match(r"#+ .*fuera de alcance", ln, re.I):
            grab = True
            continue
        if grab and ln.startswith("#"):
            break
        if grab:
            buf.append(ln)
    return "\n".join(buf)


def main(assets_dir, docpath):
    doc = read(docpath).lower()
    oos = out_of_scope(read(docpath)).lower()
    files = sorted(glob.glob(os.path.join(assets_dir, "**", "*.md"), recursive=True))
    if not files:
        print("Sin assets: nada que contrastar.")
        return 0
    print("Inventario de assets -> destino SUGERIDO por nombre (el agente decide leyendo el contenido):")
    for f in files:
        n = os.path.basename(f)
        lines = len(read(f).splitlines())
        spec, section, sure = destination(n)
        note = "" if sure and lines >= 5 else "  [!] " + ("clasificar a mano" if not sure else "casi vacío")
        print(f"- {n} ({lines} líneas) -> specs/{spec} § {section}{note}")
    print()
    found = 0
    for label, rx in TERMS.items():
        hits = [os.path.basename(f) for f in files if re.search(rx, read(f).lower())]
        if not hits:
            continue
        if re.search(rx, oos):
            state = "CONFLICTO: los assets lo usan y el doc lo EXCLUYE (Fuera de alcance)"
        elif not re.search(rx, doc):
            state = "SIN RESPALDO: los assets lo usan y el doc no lo menciona"
        else:
            continue
        found += 1
        print(f"- {label}: {state}\n    assets: {', '.join(hits)}")
    print(f"\n{found} candidato(s) a open_question" if found else "Sin conflictos detectados por vocabulario.")
    return 0


if __name__ == "__main__":
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    sys.stdout.reconfigure(encoding="utf-8")
    sys.exit(main(sys.argv[1], sys.argv[2]))
