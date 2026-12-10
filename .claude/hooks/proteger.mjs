// Hook PreToolUse. Bloquea, antes de que se ejecute la herramienta:
//   1. Cualquier acceso a archivos .env (se permite .env.example).
//   2. La edición de una migración de Flyway que ya está commiteada (01-modelo §4).
import { readFileSync } from 'node:fs';
import { execFileSync } from 'node:child_process';
import path from 'node:path';

const input = JSON.parse(readFileSync(0, 'utf8'));
const tool = input.tool_name;
const toolInput = input.tool_input ?? {};
const root = process.env.CLAUDE_PROJECT_DIR || input.cwd || process.cwd();

function deny(reason) {
  process.stdout.write(JSON.stringify({
    hookSpecificOutput: {
      hookEventName: 'PreToolUse',
      permissionDecision: 'deny',
      permissionDecisionReason: reason,
    },
  }));
  process.exit(0);
}

// 1. Secretos: ".env" o ".env.algo" como nombre de archivo, en rutas, globs o comandos.
const SECRET_FILE = /(^|[\s"'`=:\\/(<>|;&,{])\.env(\.(?!example\b)[\w-]+)*(?=$|[\s"'`;|&<>)\\/*,}])/;
const targets = [toolInput.file_path, toolInput.notebook_path, toolInput.path, toolInput.glob, toolInput.command]
  .filter((value) => typeof value === 'string');
if (targets.some((value) => SECRET_FILE.test(value))) {
  deny('Acceso a archivos .env bloqueado por la configuración del proyecto. Los secretos se pasan como variables de entorno: no los leas ni los edites.');
}

// 2. Migraciones commiteadas.
if (['Edit', 'Write', 'MultiEdit'].includes(tool) && typeof toolInput.file_path === 'string') {
  const rel = path.relative(root, path.resolve(toolInput.file_path)).split(path.sep).join('/');
  if (/^backend\/src\/main\/resources\/db\/migration\/V\d+__.+\.sql$/.test(rel)) {
    let committed = false;
    try {
      execFileSync('git', ['cat-file', '-e', `HEAD:${rel}`], { cwd: root, stdio: 'ignore' });
      committed = true;
    } catch {
      // No hay repositorio, no hay commits o el archivo es nuevo: se puede editar.
    }
    if (committed) {
      deny(`${rel} ya está commiteada y una migración aplicada no se edita (01-modelo §4). Creá una migración nueva (V<n>__…) con el cambio.`);
    }
  }
}

process.exit(0);
