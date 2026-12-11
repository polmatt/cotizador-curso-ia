"""Tests de scripts/jira.py sin red. Correr con: python -m unittest discover -s scripts"""

import argparse
import json
import os
import tempfile
import unittest
from pathlib import Path
from unittest import mock

import jira


class FakeJira(jira.Jira):
    """Responde desde un diccionario {(método, ruta): respuesta} y registra las llamadas."""

    def __init__(self, responses: dict, files: dict | None = None) -> None:
        super().__init__("https://demo.atlassian.net", "yo@demo.test", "secreto")
        self.responses = responses
        self.files = files or {}
        self.calls: list[tuple[str, str, object]] = []

    def api(self, path, method="GET", body=None):
        self.calls.append((method, path, body))
        return self.responses[(method, path)]

    def download(self, url):
        return self.files[url]


class JiraTest(unittest.TestCase):
    def test_from_env_reports_missing_variables(self) -> None:
        with mock.patch.dict(os.environ, {"JIRA_BASE_URL": "https://demo.atlassian.net"}, clear=True):
            with self.assertRaises(jira.ConfigError) as ctx:
                jira.Jira.from_env()
        self.assertIn("JIRA_EMAIL", str(ctx.exception))
        self.assertIn("JIRA_API_TOKEN", str(ctx.exception))

    def test_base_url_must_be_https(self) -> None:
        with self.assertRaises(jira.ConfigError):
            jira.Jira("http://demo.atlassian.net", "a", "b")

    def test_never_sends_credentials_to_other_host(self) -> None:
        client = jira.Jira("https://demo.atlassian.net", "a", "b")
        with self.assertRaises(jira.JiraError):
            client.download("https://evil.example.com/robar")

    def test_redirect_to_other_host_drops_authorization(self) -> None:
        handler = jira._StripAuthOnForeignRedirect("demo.atlassian.net")
        request = jira.Request("https://demo.atlassian.net/rest/api/2/attachment/content/1",
                               headers={"Authorization": "Basic x"})
        new = handler.redirect_request(request, None, 302, "Found", {}, "https://api.media.atlassian.com/file/1")
        self.assertFalse(new.has_header("Authorization"))
        same = handler.redirect_request(request, None, 302, "Found", {}, "https://demo.atlassian.net/otra")
        self.assertTrue(same.has_header("Authorization"))

    def test_key_is_normalized_and_validated(self) -> None:
        self.assertEqual(jira._key(" cot-12 "), "COT-12")
        with self.assertRaises(argparse.ArgumentTypeError):
            jira._key("no es clave")

    def test_pick_markdown_takes_most_recent(self) -> None:
        attachments = [
            {"filename": "captura.png", "created": "2026-12-11T10:00:00"},
            {"filename": "viejo.md", "created": "2026-12-10T10:00:00"},
            {"filename": "nuevo.MD", "created": "2026-12-11T09:00:00"},
        ]
        chosen, count = jira.pick_markdown(attachments)
        self.assertEqual((chosen["filename"], count), ("nuevo.MD", 2))
        self.assertEqual(jira.pick_markdown([{"filename": "a.png"}]), (None, 0))

    def test_safe_filename_strips_paths(self) -> None:
        self.assertEqual(jira.safe_filename("../../etc/pass wd.md"), "pass wd.md")
        self.assertEqual(jira.safe_filename("a:b?.md"), "a_b_.md")

    def test_get_downloads_markdown(self) -> None:
        fake = FakeJira(
            {("GET", "/issue/COT-1?fields=summary,status,description,attachment"): {"fields": {
                "summary": "Probar", "status": {"name": "To Do"}, "description": None,
                "attachment": [{"filename": "instrucciones.md", "created": "x", "content": "https://demo.atlassian.net/c/1"}],
            }}},
            {"https://demo.atlassian.net/c/1": "# Hacer algo\n".encode()},
        )
        with tempfile.TemporaryDirectory() as tmp:
            result = jira.cmd_get(fake, argparse.Namespace(key="COT-1", out=tmp))
            self.assertEqual(Path(result["markdown"]).read_text(encoding="utf-8"), "# Hacer algo\n")
        self.assertEqual((result["summary"], result["status"]), ("Probar", "To Do"))

    def test_get_without_markdown_fails(self) -> None:
        fake = FakeJira({("GET", "/issue/COT-1?fields=summary,status,description,attachment"):
                         {"fields": {"summary": "x", "attachment": []}}})
        with self.assertRaises(jira.JiraError):
            jira.cmd_get(fake, argparse.Namespace(key="COT-1", out=None))

    def test_transition_uses_first_available_status(self) -> None:
        fake = FakeJira({
            ("GET", "/issue/COT-1?fields=status"): {"fields": {"status": {"name": "To Do"}}},
            ("GET", "/issue/COT-1/transitions"): {"transitions": [
                {"id": "21", "to": {"name": "En curso"}}, {"id": "31", "to": {"name": "Done"}}]},
            ("POST", "/issue/COT-1/transitions"): None,
        })
        result = jira.cmd_transition(fake, argparse.Namespace(key="COT-1", statuses=["In Progress", "en curso"]))
        self.assertEqual((result["to"], result["changed"]), ("En curso", True))
        self.assertIn(("POST", "/issue/COT-1/transitions", {"transition": {"id": "21"}}), fake.calls)

    def test_transition_without_match_does_not_fail(self) -> None:
        fake = FakeJira({
            ("GET", "/issue/COT-1?fields=status"): {"fields": {"status": {"name": "To Do"}}},
            ("GET", "/issue/COT-1/transitions"): {"transitions": [{"id": "31", "to": {"name": "Done"}}]},
        })
        result = jira.cmd_transition(fake, argparse.Namespace(key="COT-1", statuses=["En revisión"]))
        self.assertFalse(result["changed"])
        self.assertNotIn("POST", [c[0] for c in fake.calls])

    def test_transition_already_there_is_noop(self) -> None:
        fake = FakeJira({("GET", "/issue/COT-1?fields=status"): {"fields": {"status": {"name": "En curso"}}}})
        result = jira.cmd_transition(fake, argparse.Namespace(key="COT-1", statuses=["En Curso"]))
        self.assertFalse(result["changed"])

    def test_main_returns_2_without_configuration(self) -> None:
        with mock.patch.dict(os.environ, {}, clear=True):
            self.assertEqual(jira.main(["check"]), 2)

    def test_comment_posts_file_text(self) -> None:
        fake = FakeJira({("POST", "/issue/COT-1/comment"): {"id": "100"}})
        with tempfile.TemporaryDirectory() as tmp:
            body = Path(tmp) / "c.md"
            body.write_text("Resumen del cierre\n", encoding="utf-8")
            result = jira.cmd_comment(fake, argparse.Namespace(key="COT-1", file=str(body)))
        self.assertEqual(result["commentId"], "100")
        self.assertEqual(fake.calls[0][2], {"body": "Resumen del cierre"})

    def test_time_spent_accepts_jira_format(self) -> None:
        self.assertEqual(jira._time_spent("2h"), "2h")
        self.assertEqual(jira._time_spent(" 1H   30m "), "1h 30m")
        self.assertEqual(jira._time_spent("1.5h"), "1.5h")
        for bad in ("", "2", "dos horas", "1h30", "-1h"):
            with self.assertRaises(argparse.ArgumentTypeError):
                jira._time_spent(bad)

    def test_worklog_posts_time_and_comment(self) -> None:
        fake = FakeJira({("POST", "/issue/COT-1/worklog"): {"id": "200"}})
        result = jira.cmd_worklog(fake, argparse.Namespace(key="COT-1", time="1h 30m", comment=" Implementación "))
        self.assertEqual(result, {"key": "COT-1", "timeSpent": "1h 30m", "worklogId": "200"})
        self.assertEqual(fake.calls[0][2], {"timeSpent": "1h 30m", "comment": "Implementación"})

    def test_worklog_without_comment_sends_only_time(self) -> None:
        fake = FakeJira({("POST", "/issue/COT-1/worklog"): {"id": "201"}})
        jira.cmd_worklog(fake, argparse.Namespace(key="COT-1", time="30m", comment=None))
        self.assertEqual(fake.calls[0][2], {"timeSpent": "30m"})


if __name__ == "__main__":
    unittest.main()
