#!/usr/bin/env python3
"""Cliente mínimo de Jira para /implementar-ticket. Solo biblioteca estándar.

Es permisivo a propósito: no exige sprint, versión, tipo de issue ni ningún campo además de la
clave. Las credenciales salen de variables de entorno (nunca de archivos):

    JIRA_BASE_URL   https://<sitio>.atlassian.net
    JIRA_EMAIL      email de la cuenta
    JIRA_API_TOKEN  token de https://id.atlassian.com/manage-profile/security/api-tokens

Comandos:

    python scripts/jira.py check
        Verifica las credenciales (GET /myself). No cambia nada.
    python scripts/jira.py get CLAVE [--out DIR]
        Trae resumen, estado y descripción, y descarga el .md adjunto en DIR
        (por defecto .tickets/CLAVE/). Si hay más de uno, toma el más reciente y lo avisa.
    python scripts/jira.py comment CLAVE --file ARCHIVO
        Agrega como comentario el texto del archivo.
    python scripts/jira.py worklog CLAVE TIEMPO [--comment TEXTO]
        Carga horas trabajadas (TIEMPO en formato Jira: 30m, 2h, "1h 30m", 1d). Hay flujos que
        no habilitan el paso a revisión hasta que el ticket tiene horas cargadas.
    python scripts/jira.py transition CLAVE "Estado 1" ["Estado 2" …]
        Mueve el ticket al primer estado de la lista que esté disponible. Si ya está en uno de
        ellos, o si ninguno está disponible, no hace nada y termina bien (no bloquea el flujo).

Salida: JSON en stdout; mensajes en stderr. Código de salida: 0 bien, 1 falla, 2 configuración.
El token nunca se imprime.
"""

from __future__ import annotations

import argparse
import base64
import json
import os
import re
import sys
from pathlib import Path
from typing import Any
from urllib.error import HTTPError, URLError
from urllib.parse import quote, urlparse
from urllib.request import HTTPRedirectHandler, Request, build_opener

ENV_VARS = ("JIRA_BASE_URL", "JIRA_EMAIL", "JIRA_API_TOKEN")
KEY_PATTERN = re.compile(r"^[A-Z][A-Z0-9_]*-\d+$")
TIME_PATTERN = re.compile(r"^\d+(\.\d+)?[wdhm](\s\d+(\.\d+)?[wdhm])*$")
TIMEOUT = 30
ROOT = Path(__file__).resolve().parent.parent


class JiraError(Exception):
    pass


class ConfigError(Exception):
    pass


class _StripAuthOnForeignRedirect(HTTPRedirectHandler):
    """Las descargas de adjuntos redirigen a otro host (media de Atlassian) con una URL firmada.
    Nunca mandar el token de Jira a un host que no sea el de Jira."""

    def __init__(self, jira_host: str) -> None:
        self.jira_host = jira_host

    def redirect_request(self, req, fp, code, msg, headers, newurl):  # noqa: N802 (firma de urllib)
        new = super().redirect_request(req, fp, code, msg, headers, newurl)
        if new is not None and urlparse(newurl).hostname != self.jira_host:
            new.remove_header("Authorization")
        return new


class Jira:
    def __init__(self, base_url: str, email: str, token: str) -> None:
        parsed = urlparse(base_url)
        if parsed.scheme != "https" or not parsed.hostname:
            raise ConfigError("JIRA_BASE_URL tiene que ser una URL https, por ejemplo https://sitio.atlassian.net")
        self.base_url = base_url.rstrip("/")
        self.host = parsed.hostname
        self._auth = "Basic " + base64.b64encode(f"{email}:{token}".encode()).decode("ascii")
        self._opener = build_opener(_StripAuthOnForeignRedirect(self.host))

    @classmethod
    def from_env(cls) -> "Jira":
        missing = [name for name in ENV_VARS if not os.environ.get(name)]
        if missing:
            raise ConfigError("Faltan variables de entorno: " + ", ".join(missing))
        return cls(*(os.environ[name] for name in ENV_VARS))

    def _open(self, url: str, method: str = "GET", body: Any = None, accept: str = "application/json") -> bytes:
        if urlparse(url).hostname != self.host:
            raise JiraError(f"No se mandan credenciales a {urlparse(url).hostname} (no es {self.host}).")
        data = json.dumps(body).encode("utf-8") if body is not None else None
        request = Request(url, data=data, method=method, headers={"Accept": accept, "Authorization": self._auth})
        if data is not None:
            request.add_header("Content-Type", "application/json")
        try:
            with self._opener.open(request, timeout=TIMEOUT) as response:
                return response.read()
        except HTTPError as error:
            hint = {401: " (credenciales inválidas o token vencido)", 403: " (sin permiso)", 404: " (no existe o no tenés acceso)"}
            raise JiraError(f"Jira respondió HTTP {error.code} en {method} {urlparse(url).path}{hint.get(error.code, '')}.") from None
        except (URLError, TimeoutError) as error:
            raise JiraError(f"No se pudo conectar con Jira: {getattr(error, 'reason', error)}.") from None

    def api(self, path: str, method: str = "GET", body: Any = None) -> Any:
        raw = self._open(f"{self.base_url}/rest/api/2{path}", method, body)
        return json.loads(raw) if raw else None

    def download(self, url: str) -> bytes:
        return self._open(url, accept="*/*")


def _key(value: str) -> str:
    key = value.strip().upper()
    if not KEY_PATTERN.match(key):
        raise argparse.ArgumentTypeError(f"'{value}' no parece una clave de Jira (por ejemplo COT-12).")
    return key


def _log(message: str) -> None:
    print(message, file=sys.stderr)


def cmd_check(jira: Jira, _args: argparse.Namespace) -> dict[str, Any]:
    me = jira.api("/myself")
    _log(f"[OK] Conectado a {jira.host} como {me.get('displayName')}.")
    return {"site": jira.host, "user": me.get("displayName"), "active": me.get("active")}


def pick_markdown(attachments: list[dict[str, Any]]) -> tuple[dict[str, Any] | None, int]:
    """El .md más reciente, y cuántos .md hay."""
    markdown = [a for a in attachments if str(a.get("filename", "")).lower().endswith(".md")]
    markdown.sort(key=lambda a: a.get("created", ""), reverse=True)
    return (markdown[0] if markdown else None), len(markdown)


def safe_filename(name: str) -> str:
    # Se separa a mano y no con Path: en Windows "a:b.md" se leería como unidad "a:".
    last = re.split(r"[\\/]", name)[-1]
    cleaned = re.sub(r"[^\w.\- ]", "_", last).strip(" .")
    return cleaned or "instrucciones.md"


def cmd_get(jira: Jira, args: argparse.Namespace) -> dict[str, Any]:
    fields = "summary,status,description,attachment"
    issue = jira.api(f"/issue/{quote(args.key)}?fields={fields}")
    f = issue.get("fields") or {}
    attachment, count = pick_markdown(f.get("attachment") or [])
    if attachment is None:
        raise JiraError(f"{args.key} no tiene ningún adjunto .md con las instrucciones.")
    if count > 1:
        _log(f"[AVISO] {args.key} tiene {count} adjuntos .md: se usa el más reciente, {attachment['filename']}.")
    out_dir = Path(args.out) if args.out else ROOT / ".tickets" / args.key
    out_dir.mkdir(parents=True, exist_ok=True)
    target = out_dir / safe_filename(attachment["filename"])
    target.write_bytes(jira.download(attachment["content"]))
    _log(f"[OK] {args.key}: {f.get('summary')} — instrucciones en {target}")
    return {
        "key": args.key,
        "summary": f.get("summary"),
        "status": (f.get("status") or {}).get("name"),
        "description": f.get("description"),
        "markdown": str(target),
        "markdownCount": count,
        "url": f"{jira.base_url}/browse/{args.key}",
    }


def cmd_comment(jira: Jira, args: argparse.Namespace) -> dict[str, Any]:
    text = Path(args.file).read_text(encoding="utf-8").strip()
    if not text:
        raise JiraError("El archivo del comentario está vacío.")
    created = jira.api(f"/issue/{quote(args.key)}/comment", "POST", {"body": text})
    _log(f"[OK] Comentario agregado en {args.key}.")
    return {"key": args.key, "commentId": (created or {}).get("id")}


def _time_spent(value: str) -> str:
    spent = " ".join(value.split()).lower()
    if not TIME_PATTERN.match(spent):
        raise argparse.ArgumentTypeError(f"'{value}' no es un tiempo de Jira (por ejemplo 30m, 2h o 1h 30m).")
    return spent


def cmd_worklog(jira: Jira, args: argparse.Namespace) -> dict[str, Any]:
    body: dict[str, Any] = {"timeSpent": args.time}
    if args.comment:
        body["comment"] = args.comment.strip()
    created = jira.api(f"/issue/{quote(args.key)}/worklog", "POST", body)
    _log(f"[OK] {args.time} cargadas en {args.key}.")
    return {"key": args.key, "timeSpent": args.time, "worklogId": (created or {}).get("id")}


def cmd_transition(jira: Jira, args: argparse.Namespace) -> dict[str, Any]:
    wanted = [s.strip().lower() for s in args.statuses]
    issue = jira.api(f"/issue/{quote(args.key)}?fields=status")
    current = ((issue.get("fields") or {}).get("status") or {}).get("name", "")
    result = {"key": args.key, "from": current, "to": current, "changed": False}
    if current.strip().lower() in wanted:
        _log(f"[OK] {args.key} ya está en '{current}'.")
        return result
    transitions = (jira.api(f"/issue/{quote(args.key)}/transitions") or {}).get("transitions") or []
    by_status = {str((t.get("to") or {}).get("name", "")).strip().lower(): t for t in transitions}
    for name in wanted:
        if name in by_status:
            transition = by_status[name]
            jira.api(f"/issue/{quote(args.key)}/transitions", "POST", {"transition": {"id": transition["id"]}})
            result.update(to=transition["to"]["name"], changed=True)
            _log(f"[OK] {args.key}: '{current}' → '{result['to']}'.")
            return result
    available = ", ".join(t["to"]["name"] for t in transitions if t.get("to")) or "ninguno"
    _log(f"[AVISO] {args.key} sigue en '{current}': ninguno de {args.statuses} está disponible (disponibles: {available}).")
    result["available"] = available
    return result


def main(argv: list[str] | None = None) -> int:
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8")
        sys.stderr.reconfigure(encoding="utf-8")
    parser = argparse.ArgumentParser(description="Cliente mínimo de Jira para /implementar-ticket.")
    sub = parser.add_subparsers(dest="command", required=True)
    sub.add_parser("check", help="verifica las credenciales")
    get = sub.add_parser("get", help="trae el ticket y descarga su .md")
    get.add_argument("key", type=_key)
    get.add_argument("--out", help="carpeta de destino (por defecto .tickets/CLAVE/)")
    comment = sub.add_parser("comment", help="agrega un comentario")
    comment.add_argument("key", type=_key)
    comment.add_argument("--file", required=True, help="archivo con el texto del comentario")
    worklog = sub.add_parser("worklog", help="carga horas trabajadas")
    worklog.add_argument("key", type=_key)
    worklog.add_argument("time", type=_time_spent, help="tiempo en formato Jira: 30m, 2h, 1h 30m, 1d")
    worklog.add_argument("--comment", help="descripción del trabajo (opcional)")
    transition = sub.add_parser("transition", help="mueve el ticket al primer estado disponible")
    transition.add_argument("key", type=_key)
    transition.add_argument("statuses", nargs="+")
    args = parser.parse_args(argv)

    commands = {"check": cmd_check, "get": cmd_get, "comment": cmd_comment, "worklog": cmd_worklog,
                "transition": cmd_transition}
    try:
        result = commands[args.command](Jira.from_env(), args)
    except ConfigError as error:
        _log(f"[CONFIG] {error}")
        return 2
    except (JiraError, OSError) as error:
        _log(f"[FALLA] {error}")
        return 1
    print(json.dumps(result, ensure_ascii=False, indent=2))
    return 0


if __name__ == "__main__":
    sys.exit(main())
