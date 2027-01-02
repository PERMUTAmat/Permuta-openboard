#!/usr/bin/env node
'use strict';

const fs = require('node:fs');
const path = require('node:path');
const { spawn } = require('node:child_process');

const testsDir = __dirname;
const runner = path.join(testsDir, 'browser-check.cjs');
const resultPath = path.join(testsDir, '.critical-regression-results.json');
const fullCases = [
  ['pen-contact', '--pen-contact'],
  ['cursor-laser', '--cursor-laser'],
  ['pdf-focus','--pdf-focus','--tablet'],
  ['private-gallery-side','--private-gallery','--tablet'],
  ['toolbar-prefs','--toolbar-prefs'],
  ['toolbar-prefs-compact','--toolbar-prefs','--tablet'],
  ['shape-menu', '--shape-menu'],
  ['shape-menu-compact', '--shape-menu', '--tablet'],
  ['shape-centers', '--shape-centers'],
  ['object-drag', '--object-drag'],
  ['study-split', '--study-split'],
  ['stage2-pdf', '--stage2-pdf'],
  ['critical-integration', '--critical-integration'],
  ['canvas-stability','--canvas-stability'],
  ['geometry-grid','--geometry-grid'],
  ['pane-menus','--pane-menus'],
  ['angle-lock','--angle-lock'],
  ['svg-angle','--svg-angle'],
  ['paper-sharpness','--paper-sharpness'],
  ['desktop-pen-cursor','--desktop-pen-cursor'],
  ['new-board-defaults','--new-board-defaults'],
  ['reels','--reels'],
  ['reels-compact','--reels','--tablet'],
];
const quickNames = new Set(['pen-contact', 'cursor-laser', 'shape-menu', 'shape-menu-compact', 'shape-centers']);

function parseArgs(argv) {
  const options = { quick: false, bundle: 'both' };
  for (const arg of argv) {
    if (arg === '--quick') options.quick = true;
    else if (arg.startsWith('--bundle=')) options.bundle = arg.slice('--bundle='.length);
    else throw new Error(`Unknown option: ${arg}`);
  }
  if (!['windows', 'android', 'both'].includes(options.bundle)) {
    throw new Error('--bundle must be windows, android, or both');
  }
  return options;
}

function runCase(bundle, [name, flag, ...extraFlags]) {
  return new Promise((resolve) => {
    const startedAt = new Date().toISOString();
    const started = Date.now();
    const env = { ...process.env };
    if (bundle === 'android') env.PERMUTA_ANDROID_BUNDLE = '1';
    else delete env.PERMUTA_ANDROID_BUNDLE;

    const child = spawn(process.execPath, [runner, flag, ...extraFlags], {
      cwd: path.resolve(testsDir, '..'),
      env,
      windowsHide: true,
      stdio: ['ignore', 'pipe', 'pipe'],
    });
    let stdout = '';
    let stderr = '';
    let timedOut = false;
    const maxCapture = 128 * 1024;
    const append = (current, chunk) => (current + chunk.toString('utf8')).slice(-maxCapture);
    child.stdout.on('data', (chunk) => { stdout = append(stdout, chunk); });
    child.stderr.on('data', (chunk) => { stderr = append(stderr, chunk); });

    const timer = setTimeout(() => {
      timedOut = true;
      child.kill();
    }, 60000);

    child.on('error', (error) => {
      clearTimeout(timer);
      resolve({ bundle, name, flag, status: 'FAIL', reason: `spawn error: ${error.message}`, exitCode: null,
        timedOut, startedAt, durationMs: Date.now() - started, stdout, stderr });
    });
    child.on('close', (code, signal) => {
      clearTimeout(timer);
      const failLine = `${stdout}\n${stderr}`.split(/\r?\n/).find((line) => /\bFAIL\b/i.test(line));
      const passLine = `${stdout}\n${stderr}`.split(/\r?\n/).find((line) => /^\s*PASS\b/i.test(line));
      let status = 'PASS';
      let reason = null;
      if (timedOut) {
        status = 'FAIL';
        reason = 'orchestrator timeout after 60000 ms';
      } else if (failLine) {
        status = 'FAIL';
        reason = failLine.trim().slice(0, 1000);
      } else if (code !== 0) {
        status = 'FAIL';
        reason = `runner exited ${code === null ? `with signal ${signal}` : `with code ${code}`}`;
      } else if (!passLine) {
        status = 'FAIL';
        reason = 'runner exited successfully without a PASS result';
      }
      resolve({ bundle, name, flag, status, reason, exitCode: code, signal, timedOut,
        startedAt, durationMs: Date.now() - started, stdout: stdout.trim(), stderr: stderr.trim() });
    });
  });
}

async function main() {
  require('node:child_process').execFileSync(process.execPath,[path.join(__dirname,'navigation-coverage.cjs')],{stdio:'inherit',windowsHide:true});
  const options = parseArgs(process.argv.slice(2));
  if (!fs.existsSync(runner)) throw new Error(`Browser runner not found: ${runner}`);
  const cases = options.quick ? fullCases.filter(([name]) => quickNames.has(name)) : fullCases;
  const bundles = options.bundle === 'both' ? ['windows', 'android'] : [options.bundle];
  const results = [];

  for (const bundle of bundles) {
    for (const testCase of cases) {
      const result = await runCase(bundle, testCase);
      results.push(result);
      const suffix = result.reason ? ` — ${result.reason}` : ` — ${result.durationMs} ms`;
      console.log(`${result.status} ${bundle}/${result.name}${suffix}`);
    }
  }

  const summary = {
    generatedAt: new Date().toISOString(),
    options,
    scope: 'Browser-based regression checks; does not validate optical quality or physical hardware behavior.',
    totals: {
      cases: results.length,
      passed: results.filter((item) => item.status === 'PASS').length,
      failed: results.filter((item) => item.status === 'FAIL').length,
    },
    results,
  };
  fs.writeFileSync(resultPath, `${JSON.stringify(summary, null, 2)}\n`, 'utf8');
  console.log(`\n${summary.totals.passed}/${summary.totals.cases} passed; results: ${resultPath}`);
  if (summary.totals.failed) process.exitCode = 1;
}

main().catch((error) => {
  console.error(error.message);
  process.exitCode = 2;
});
