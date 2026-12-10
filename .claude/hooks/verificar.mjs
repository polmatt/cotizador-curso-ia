// Hook PostToolUse (Edit/Write). Verifica el archivo recién editado:
//   - Java: sin now() sin Clock, sin @Disabled en tests, y que el backend compile.
//   - TypeScript del frontend: sin tests desactivados o enfocados, y sin errores de tipos.
// Si encuentra problemas, sale con código 2: Claude recibe el detalle y tiene que corregirlo.
// Si el proyecto todavía no existe (no hay mvnw o node_modules), solo hace los controles de texto.
import { readFileSync, existsSync } from 'node:fs';
import { spawnSync } from 'node:child_process';
import path from 'node:path';

const input = JSON.parse(readFileSync(0, 'utf8'));
const root = process.env.CLAUDE_PROJECT_DIR || input.cwd || process.cwd();
const file = input.tool_input?.file_path;
if (typeof file !== 'string' || !existsSync(file)) process.exit(0);

const rel = path.relative(root, path.resolve(file)).split(path.sep).join('/');
const isWindows = process.platform === 'win32';
const TIMEOUT_MS = 280_000;
const problems = [];
const lines = readFileSync(file, 'utf8').split(/\r?\n/);

function scan(regex, message) {
  lines.forEach((line, index) => {
    if (regex.test(line)) problems.push(`${rel}:${index + 1}: ${message}\n    ${line.trim()}`);
  });
}

function lastLines(text, count = 40) {
  return text.split(/\r?\n/).filter((line) => line.trim() !== '').slice(-count).join('\n');
}

function failed(result) {
  // Si el comando no se pudo ejecutar o se pasó del tiempo, no se bloquea a Claude.
  return !result.error && result.signal === null && result.status !== 0;
}

if (/^backend\/.+\.java$/.test(rel)) {
  const isTest = rel.includes('/src/test/');
  scan(
    /\b(LocalDate|LocalDateTime|LocalTime|OffsetDateTime|ZonedDateTime|Instant|Year|YearMonth)\.now\(\s*\)/,
    'now() sin Clock. Usá el Clock inyectado, por ejemplo LocalDate.now(clock) (03-backend §3.1).',
  );
  if (isTest) scan(/@Disabled\b/, 'Test desactivado. La definición de terminado (06 §12) no lo permite.');

  const backend = path.join(root, 'backend');
  const wrapper = path.join(backend, isWindows ? 'mvnw.cmd' : 'mvnw');
  if (existsSync(path.join(backend, 'pom.xml')) && existsSync(wrapper)) {
    const goal = isTest ? 'test-compile' : 'compile';
    const result = spawnSync(`"${wrapper}"`, ['-q', '-B', goal], {
      cwd: backend, encoding: 'utf8', shell: true, timeout: TIMEOUT_MS,
    });
    if (failed(result)) {
      problems.push(`El backend no compila (mvnw ${goal}):\n${lastLines(`${result.stdout}\n${result.stderr}`)}`);
    }
  }
}

if (/^frontend\/src\/.+\.ts$/.test(rel)) {
  const isSpec = rel.endsWith('.spec.ts');
  if (isSpec) {
    scan(
      /\b(xit|xdescribe|fit|fdescribe)\s*\(|\b(it|test|describe)\.(skip|only|todo)\s*\(/,
      'Test desactivado o enfocado. La definición de terminado (06 §12) no lo permite.',
    );
  }

  const frontend = path.join(root, 'frontend');
  const tsc = path.join(frontend, 'node_modules', 'typescript', 'bin', 'tsc');
  const tsconfig = isSpec ? 'tsconfig.spec.json' : 'tsconfig.app.json';
  if (existsSync(tsc) && existsSync(path.join(frontend, tsconfig))) {
    const result = spawnSync(process.execPath, [tsc, '--noEmit', '-p', tsconfig], {
      cwd: frontend, encoding: 'utf8', timeout: TIMEOUT_MS,
    });
    if (failed(result)) {
      problems.push(`Errores de TypeScript (${tsconfig}):\n${lastLines(`${result.stdout}\n${result.stderr}`)}`);
    }
  }
}

if (problems.length > 0) {
  process.stderr.write(`Problemas en ${rel}:\n\n${problems.join('\n\n')}\n`);
  process.exit(2);
}
process.exit(0);
