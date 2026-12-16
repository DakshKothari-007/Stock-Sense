const fs = require('fs');
const path = require('path');
const env = require('../config/env');
const { RESULTS_FILE } = require('../utilities/testRegistry');
const { ensureDir } = require('../utilities/logger');

function esc(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function generateHtmlAndJunit() {
  const master = JSON.parse(fs.readFileSync(RESULTS_FILE, 'utf8'));
  const s = master.summary;
  const cases = master.cases || [];

  const htmlDir = path.join(env.paths.reports, 'html');
  ensureDir(htmlDir);
  const rowsHtml = cases
    .map(
      (c) => `<tr>
        <td>${esc(c.id)}</td>
        <td>${esc(c.category)}</td>
        <td>${esc(c.module)}</td>
        <td>${esc(c.scenario)}</td>
        <td class="st-${esc(c.status.toLowerCase().replace(/\s+/g, '-'))}">${esc(c.status)}</td>
        <td>${esc(c.durationMs)} ms</td>
        <td>${esc(c.actual)}</td>
      </tr>`
    )
    .join('\n');

  const html = `<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <title>StockSense Master QA Report</title>
  <style>
    body { font-family: system-ui, sans-serif; margin: 24px; background: #f8fafc; color: #0f172a; }
    .cards { display: grid; grid-template-columns: repeat(auto-fit, minmax(150px, 1fr)); gap: 12px; margin-bottom: 20px; }
    .card { background: #fff; border: 2px solid #0f172a; border-radius: 10px; padding: 12px; }
    .val { font-size: 24px; font-weight: 800; }
    table { width: 100%; border-collapse: collapse; background: #fff; font-size: 13px; }
    th, td { border: 1px solid #cbd5e1; padding: 8px; text-align: left; }
    th { background: #0f172a; color: #fff; }
    .st-passed { background: #d1fae5; font-weight: 700; }
    .st-failed { background: #fee2e2; font-weight: 700; }
    .st-blocked { background: #fef3c7; font-weight: 700; }
  </style>
</head>
<body>
  <h1>StockSense QA Automation Report</h1>
  <p>Generated: ${esc(master.generatedAt)}</p>
  <div class="cards">
    <div class="card"><div>Total Cases</div><div class="val">${s.total}</div></div>
    <div class="card"><div>Executed</div><div class="val">${s.executed}</div></div>
    <div class="card"><div>Passed</div><div class="val">${s.passed}</div></div>
    <div class="card"><div>Failed</div><div class="val">${s.failed}</div></div>
    <div class="card"><div>Blocked</div><div class="val">${s.blocked}</div></div>
    <div class="card"><div>Pass %</div><div class="val">${s.passPct}%</div></div>
  </div>
  <table>
    <thead><tr><th>ID</th><th>Category</th><th>Module</th><th>Scenario</th><th>Status</th><th>Duration</th><th>Actual</th></tr></thead>
    <tbody>${rowsHtml}</tbody>
  </table>
</body>
</html>`;

  const htmlPath = path.join(htmlDir, 'index.html');
  fs.writeFileSync(htmlPath, html, 'utf8');

  // JUnit XML
  const junitDir = path.join(env.paths.reports, 'junit');
  ensureDir(junitDir);
  const xmlCases = cases
    .map((c) => {
      const sec = (Number(c.durationMs || 0) / 1000).toFixed(3);
      if (c.status === 'FAILED') {
        return `  <testcase classname="${esc(c.category)}" name="${esc(c.id)}: ${esc(c.scenario)}" time="${sec}"><failure message="${esc(c.actual)}" /></testcase>`;
      }
      if (c.status === 'BLOCKED' || c.status === 'SKIPPED') {
        return `  <testcase classname="${esc(c.category)}" name="${esc(c.id)}: ${esc(c.scenario)}" time="${sec}"><skipped message="${esc(c.actual)}" /></testcase>`;
      }
      return `  <testcase classname="${esc(c.category)}" name="${esc(c.id)}: ${esc(c.scenario)}" time="${sec}" />`;
    })
    .join('\n');

  const junitXml = `<?xml version="1.0" encoding="UTF-8"?>
<testsuite name="StockSense QA" tests="${s.total}" failures="${s.failed}" skipped="${s.blocked + s.skipped}">
${xmlCases}
</testsuite>\n`;
  const junitPath = path.join(junitDir, 'test-results.xml');
  fs.writeFileSync(junitPath, junitXml, 'utf8');

  console.log(`[report:html] Generated ${htmlPath} and ${junitPath}`);
}

if (require.main === module) {
  generateHtmlAndJunit();
}

module.exports = { generateHtmlAndJunit };
