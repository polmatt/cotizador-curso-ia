#!/usr/bin/env python3
"""Matriz de trazabilidad criterio -> test (06-criterios-de-aceptacion §12, punto 1).

Lee los criterios CA-* definidos en docs/spec/06-criterios-de-aceptacion.md y busca su ID en
el nombre de los tests:

- backend:  @DisplayName("CA-XXX-NN — …") en backend/src/test/**/*.java
- frontend: it('CA-XXX-NN — …') en frontend/src/**/*.spec.ts

Imprime la matriz y termina con código 1 si algún criterio no tiene test o si algún test
cita un ID que no existe en 06. Solo usa la biblioteca estándar.

Uso: python scripts/trazabilidad.py [--root RUTA] [--quiet]
"""

from __future__ import annotations

import argparse
import re
import sys
from dataclasses import dataclass, field
from pathlib import Path

CRITERIA_FILE = Path("docs/spec/06-criterios-de-aceptacion.md")
ID_PATTERN = re.compile(r"\bCA-[A-Z]+-\d{2}\b")
# Un criterio se define en una fila de tabla ("| CA-AUTH-01 | …") o en un título ("### CA-CALC-01 — …").
DEFINITION_PATTERN = re.compile(r"^(?:\|\s*|#{2,4}\s+)(CA-[A-Z]+-\d{2})\b")
# Nombres de test: @DisplayName("…") en Java; it('…'), it("…") o it(`…`) en TypeScript.
JAVA_TEST_NAME = re.compile(r"@DisplayName\(\s*\"((?:[^\"\\]|\\.)*)\"")
TS_TEST_NAME = re.compile(r"\bit\(\s*(['\"`])((?:(?!\1)[^\\]|\\.)*)\1")


@dataclass
class Report:
    criteria: list[str]
    tests: dict[str, list[str]] = field(default_factory=dict)  # ID -> ["archivo:línea", …]
    unknown: dict[str, list[str]] = field(default_factory=dict)  # ID citado que no está en 06

    @property
    def missing(self) -> list[str]:
        return [c for c in self.criteria if not self.tests.get(c)]

    @property
    def ok(self) -> bool:
        return not self.missing and not self.unknown


def read_criteria(root: Path) -> list[str]:
    """IDs definidos en 06, en el orden del archivo y sin repetir."""
    path = root / CRITERIA_FILE
    seen: dict[str, None] = {}
    for line in path.read_text(encoding="utf-8").splitlines():
        match = DEFINITION_PATTERN.match(line.strip())
        if match:
            seen.setdefault(match.group(1), None)
    return list(seen)


def test_files(root: Path) -> list[tuple[Path, re.Pattern[str], int]]:
    """(archivo, patrón del nombre del test, grupo que tiene el nombre)."""
    files: list[tuple[Path, re.Pattern[str], int]] = []
    backend = root / "backend" / "src" / "test"
    frontend = root / "frontend" / "src"
    if backend.is_dir():
        files += [(p, JAVA_TEST_NAME, 1) for p in sorted(backend.rglob("*.java"))]
    if frontend.is_dir():
        files += [
            (p, TS_TEST_NAME, 2)
            for p in sorted(frontend.rglob("*.spec.ts"))
            if "node_modules" not in p.parts
        ]
    return files


def build_report(root: Path) -> Report:
    criteria = read_criteria(root)
    defined = set(criteria)
    report = Report(criteria=criteria)
    for path, pattern, group in test_files(root):
        text = path.read_text(encoding="utf-8")
        rel = path.relative_to(root).as_posix()
        for match in pattern.finditer(text):
            line = text.count("\n", 0, match.start()) + 1
            for test_id in ID_PATTERN.findall(match.group(group)):
                target = report.tests if test_id in defined else report.unknown
                target.setdefault(test_id, []).append(f"{rel}:{line}")
    return report


def print_report(report: Report, quiet: bool) -> None:
    if not quiet:
        width = max((len(c) for c in report.criteria), default=10)
        for criterion in report.criteria:
            places = report.tests.get(criterion, [])
            shown = ", ".join(places) if places else "SIN TEST"
            print(f"{criterion:<{width}}  {shown}")
        print()
    covered = len(report.criteria) - len(report.missing)
    print(f"{covered}/{len(report.criteria)} criterios con test.")
    if report.missing:
        print("Criterios sin test: " + ", ".join(report.missing))
    for test_id, places in sorted(report.unknown.items()):
        print(f"ID inexistente en 06: {test_id} ({', '.join(places)})")


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--root", type=Path, default=Path(__file__).resolve().parent.parent,
                        help="raíz del repo (por defecto, la carpeta padre de scripts/)")
    parser.add_argument("--quiet", action="store_true", help="solo el resumen y los errores")
    args = parser.parse_args(argv)
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8")
    report = build_report(args.root)
    if not report.criteria:
        print(f"No se encontraron criterios en {CRITERIA_FILE}.")
        return 1
    print_report(report, args.quiet)
    return 0 if report.ok else 1


if __name__ == "__main__":
    sys.exit(main())
