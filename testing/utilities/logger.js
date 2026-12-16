const fs = require('fs');
const path = require('path');
const env = require('../config/env');

function ensureDir(dirPath) {
  fs.mkdirSync(dirPath, { recursive: true });
}

function maskSensitive(obj) {
  if (obj === null || obj === undefined) return obj;
  if (typeof obj === 'string') {
    return obj.replace(/Bearer\s+[A-Za-z0-9._-]+/gi, 'Bearer ***MASKED***');
  }
  if (Array.isArray(obj)) return obj.map(maskSensitive);
  if (typeof obj === 'object') {
    const out = {};
    for (const [k, v] of Object.entries(obj)) {
      if (/pass|token|secret|pin|authorization|key/i.test(k) && typeof v === 'string') {
        out[k] = '***MASKED***';
      } else {
        out[k] = maskSensitive(v);
      }
    }
    return out;
  }
  return obj;
}

function saveEvidenceJson(subdir, filename, payload) {
  const dir = path.join(env.paths.reports, subdir);
  ensureDir(dir);
  const full = path.join(dir, filename);
  fs.writeFileSync(full, JSON.stringify(maskSensitive(payload), null, 2), 'utf8');
  return path.relative(env.paths.root, full).replace(/\\/g, '/');
}

async function saveWebScreenshot(driver, testId, slug) {
  const dir = path.join(env.paths.reports, 'screenshots', 'web');
  ensureDir(dir);
  const file = `${testId}-${slug}.png`;
  const full = path.join(dir, file);
  const base64 = await driver.takeScreenshot();
  fs.writeFileSync(full, base64, 'base64');
  return path.relative(env.paths.root, full).replace(/\\/g, '/');
}

module.exports = {
  ensureDir,
  maskSensitive,
  saveEvidenceJson,
  saveWebScreenshot,
};
