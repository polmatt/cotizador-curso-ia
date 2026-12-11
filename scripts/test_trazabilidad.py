"""Tests de scripts/trazabilidad.py. Correr con: python -m unittest discover -s scripts"""

import tempfile
import unittest
from pathlib import Path

import trazabilidad

CRITERIA = """# 06
| ID | Regla |
| --- | --- |
| CA-AUTH-01 | 5.1 | API | … |
| CA-UI-01 | 5.1 | Ingreso | … |

### CA-CALC-01 — Ejemplo 1 del manual · API
Se menciona CA-AUTH-01 en el texto, pero eso no es una definición: CA-XXX-99.
"""

JAVA = """class AuthApiTest {
    @Test
    @DisplayName("CA-AUTH-01 — login correcto")
    void login() {}

    @Test
    @DisplayName("Sin ID de criterio")
    void other() {}
}
"""

TS = """describe('Login', () => {
  it('CA-UI-01 — (a) credenciales incorrectas', () => {});
  it("CA-UI-01 — (b) login correcto", () => {});
  // CA-CALC-01 en un comentario no cuenta
});
"""


class TrazabilidadTest(unittest.TestCase):
    def setUp(self) -> None:
        self.tmp = tempfile.TemporaryDirectory()
        self.root = Path(self.tmp.name)
        self.write("docs/spec/06-criterios-de-aceptacion.md", CRITERIA)
        self.write("backend/src/test/java/a/AuthApiTest.java", JAVA)
        self.write("frontend/src/app/login/login.spec.ts", TS)

    def tearDown(self) -> None:
        self.tmp.cleanup()

    def write(self, rel: str, text: str) -> None:
        path = self.root / rel
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text, encoding="utf-8")

    def test_reads_table_rows_and_headings_only(self) -> None:
        self.assertEqual(trazabilidad.read_criteria(self.root), ["CA-AUTH-01", "CA-UI-01", "CA-CALC-01"])

    def test_maps_java_and_ts_test_names(self) -> None:
        report = trazabilidad.build_report(self.root)
        self.assertEqual(report.tests["CA-AUTH-01"], ["backend/src/test/java/a/AuthApiTest.java:3"])
        self.assertEqual(report.tests["CA-UI-01"], [
            "frontend/src/app/login/login.spec.ts:2",
            "frontend/src/app/login/login.spec.ts:3",
        ])

    def test_comment_does_not_count_and_missing_fails(self) -> None:
        report = trazabilidad.build_report(self.root)
        self.assertEqual(report.missing, ["CA-CALC-01"])
        self.assertFalse(report.ok)
        self.assertEqual(trazabilidad.main(["--root", str(self.root), "--quiet"]), 1)

    def test_all_covered_passes(self) -> None:
        self.write("backend/src/test/java/a/CalcTest.java",
                   '@DisplayName("CA-CALC-01 — Ejemplo 1")\nvoid calc() {}\n')
        self.assertTrue(trazabilidad.build_report(self.root).ok)
        self.assertEqual(trazabilidad.main(["--root", str(self.root), "--quiet"]), 0)

    def test_unknown_id_in_a_test_fails(self) -> None:
        self.write("backend/src/test/java/a/CalcTest.java",
                   '@DisplayName("CA-CALC-01 — ok")\n@DisplayName("CA-CALC-99 — typo")\n')
        report = trazabilidad.build_report(self.root)
        self.assertEqual(list(report.unknown), ["CA-CALC-99"])
        self.assertFalse(report.ok)


if __name__ == "__main__":
    unittest.main()
