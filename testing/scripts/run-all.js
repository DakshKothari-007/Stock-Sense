const { spawn, execSync } = require('child_process');
const net = require('net');
const path = require('path');
const Mocha = require('mocha');
const env = require('../config/env');
const { setupTestDb } = require('./setup-test-db');
const { seedTestDb } = require('./seed-test-db');
const { cleanupTestDb } = require('./cleanup-test-db');
const { generateExcelReport } = require('./generate-excel-report');
const { generateHtmlAndJunit } = require('./generate-html-report');
const { globalRegistry } = require('../utilities/suiteRunner');
const { closePool } = require('../utilities/dbClient');

const SUITES = {
  api: '../tests/api/api.spec.js',
  database: '../tests/database/database.spec.js',
  authentication: '../tests/authentication/auth.spec.js',
  validation: '../tests/validation/validation.spec.js',
  security: '../tests/security/security.spec.js',
  integration: '../tests/integration/integration.spec.js',
  performance: '../tests/performance/performance.spec.js',
  reliability: '../tests/reliability/reliability.spec.js',
  ai: '../tests/ai/ai.spec.js',
  web: '../tests/web/web.spec.js',
  accessibility: '../tests/accessibility/accessibility.spec.js',
  android: '../tests/android/android.spec.js',
};

function waitForPort(port, host = '127.0.0.1', timeoutMs = 20000) {
  const start = Date.now();
  return new Promise((resolve, reject) => {
    const attempt = () => {
      const sock = net.createConnection({ port, host });
      sock.on('connect', () => {
        sock.end();
        resolve();
      });
      sock.on('error', () => {
        if (Date.now() - start > timeoutMs) {
          reject(new Error(`Timeout waiting for ${host}:${port}`));
        } else {
          setTimeout(attempt, 250);
        }
      });
    };
    attempt();
  });
}

function killProcTree(proc) {
  if (!proc || !proc.pid) return;
  try {
    if (process.platform === 'win32') {
      execSync(`taskkill /F /T /PID ${proc.pid}`, { stdio: 'ignore' });
    } else {
      proc.kill('SIGTERM');
    }
  } catch {}
}

async function main() {
  const suiteArg = process.argv.find((a) => a.startsWith('--suite='));
  const selectedKey = suiteArg ? suiteArg.split('=')[1] : null;
  const keysToRun = selectedKey
    ? selectedKey === 'smoke'
      ? ['api', 'database', 'authentication']
      : [selectedKey]
    : Object.keys(SUITES);

  await setupTestDb();
  seedTestDb();

  let phpProc = null;
  let webProc = null;

  try {
    // Start isolated PHP test server
    phpProc = spawn(
      env.paths.phpBin,
      ['-S', '127.0.0.1:18990', '-t', env.paths.backendRoot],
      {
        cwd: env.paths.backendRoot,
        env: { ...process.env, STOCKSENSE_DB_HOST: env.db.host, STOCKSENSE_DB_NAME: env.db.database },
        stdio: 'ignore',
      }
    );
    await waitForPort(18990, '127.0.0.1', 15000);

    // Start Vite web server for Web/Accessibility suites
    if (keysToRun.includes('web') || keysToRun.includes('accessibility')) {
      webProc = spawn(
        'cmd.exe',
        ['/c', 'npx', 'vite', '--host', '127.0.0.1', '--port', '4173', '--strictPort'],
        {
          cwd: env.paths.webRoot,
          env: { ...process.env, VITE_API_BASE_URL: env.apiBaseUrl },
          stdio: 'ignore',
        }
      );
      await waitForPort(4173, '127.0.0.1', 25000);
    }

    const loadedSuites = [];
    for (const k of keysToRun) {
      const mod = require(SUITES[k]);
      loadedSuites.push(mod);
    }

    const mocha = new Mocha({ timeout: env.timeout, reporter: 'spec' });
    for (const mod of loadedSuites) {
      if (typeof mod.register === 'function') {
        mocha.suite.emit('pre-require', global, '', mocha);
        mod.register();
      }
    }

    await new Promise((resolve) => {
      mocha.run(() => resolve());
    });

    for (const mod of loadedSuites) {
      if (typeof mod.closeDriver === 'function') {
        await mod.closeDriver();
      }
    }

    const master = globalRegistry.save();
    await generateExcelReport();
    generateHtmlAndJunit();

    console.log('\n=== EXECUTION SUMMARY ===');
    console.log(JSON.stringify(master.summary, null, 2));
  } finally {
    killProcTree(webProc);
    killProcTree(phpProc);
    await closePool();
    await cleanupTestDb();
  }
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
