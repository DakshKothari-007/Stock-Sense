const fs = require('fs');
const path = require('path');
const ExcelJS = require('exceljs');
const env = require('../config/env');
const { RESULTS_FILE } = require('../utilities/testRegistry');
const { ensureDir } = require('../utilities/logger');

const STATUS_FILL = {
  PASSED: 'FFD1FAE5',
  FAILED: 'FFFEE2E2',
  BLOCKED: 'FFFEF3C7',
  SKIPPED: 'FFFFEDD5',
  'NOT EXECUTED': 'FFDBEAFE',
};

function addTestCaseSheet(wb, title, rows) {
  const ws = wb.addWorksheet(title);
  ws.views = [{ state: 'frozen', ySplit: 1 }];
  const headers = [
    'S.No', 'Test Case ID', 'Module', 'Platform', 'Category', 'Test Scenario',
    'Preconditions', 'Test Data', 'Execution Steps', 'Expected Result', 'Actual Result',
    'Status', 'Priority', 'Severity', 'Duration (ms)', 'Executed At', 'Evidence Path',
    'Defect Ref', 'Remarks',
  ];
  const headerRow = ws.addRow(headers);
  headerRow.font = { bold: true, color: { argb: 'FFFFFFFF' } };
  headerRow.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FF1E293B' } };
  ws.autoFilter = { from: 'A1', to: 'S1' };

  rows.forEach((c, idx) => {
    const r = ws.addRow([
      idx + 1, c.id, c.module, c.platform, c.category, c.scenario,
      c.preconditions, c.testData, c.steps, c.expected, c.actual,
      c.status, c.priority, c.severity, c.durationMs, c.executedAt,
      c.evidencePath, c.defectRef, c.remarks,
    ]);
    r.alignment = { wrapText: true, vertical: 'top' };
    const statusCell = r.getCell(12);
    const fillHex = STATUS_FILL[c.status] || 'FFFFFFFF';
    statusCell.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: fillHex } };
    statusCell.font = { bold: true };
  });

  ws.columns.forEach((col, i) => {
    col.width = i === 5 || i === 9 || i === 10 ? 38 : i === 0 ? 7 : 18;
  });
  return ws;
}

async function generateExcelReport() {
  if (!fs.existsSync(RESULTS_FILE)) {
    throw new Error(`Results file not found: ${RESULTS_FILE}`);
  }
  const master = JSON.parse(fs.readFileSync(RESULTS_FILE, 'utf8'));
  const cases = master.cases || [];

  const wb = new ExcelJS.Workbook();
  wb.creator = 'StockSense QA Automation';
  wb.created = new Date();

  // 1. Executive Dashboard (with Excel formulas referencing Master Test Cases)
  const dash = wb.addWorksheet('Executive Dashboard');
  dash.views = [{ state: 'frozen', ySplit: 2 }];
  dash.addRow(['STOCKSENSE — MASTER SOFTWARE TEST EXECUTION DASHBOARD']).font = { bold: true, size: 14 };
  dash.addRow(['Generated At', master.generatedAt]);
  dash.addRow([]);
  const metricHeader = dash.addRow(['Metric', 'Value']);
  metricHeader.font = { bold: true };
  const lastRow = cases.length + 1;
  const formulaRows = [
    ['Total Test Cases', { formula: `COUNTA('Master Test Cases'!B2:B${lastRow})` }],
    ['Passed Tests', { formula: `COUNTIF('Master Test Cases'!L2:L${lastRow},"PASSED")` }],
    ['Failed Tests', { formula: `COUNTIF('Master Test Cases'!L2:L${lastRow},"FAILED")` }],
    ['Blocked Tests', { formula: `COUNTIF('Master Test Cases'!L2:L${lastRow},"BLOCKED")` }],
    ['Skipped Tests', { formula: `COUNTIF('Master Test Cases'!L2:L${lastRow},"SKIPPED")` }],
    ['Not Executed Tests', { formula: `COUNTIF('Master Test Cases'!L2:L${lastRow},"NOT EXECUTED")` }],
    ['Total Executed (Passed + Failed)', { formula: 'B6+B7' }],
    ['Pass Percentage (of Executed)', { formula: 'IF(B11>0, B6/B11, 0)' }],
    ['Execution Coverage Percentage', { formula: 'IF(B5>0, B11/B5, 0)' }],
    ['Average Duration (ms)', { formula: `IF(B5>0, AVERAGE('Master Test Cases'!O2:O${lastRow}), 0)` }],
  ];
  for (const [label, val] of formulaRows) {
    const r = dash.addRow([label, val]);
    if (label.includes('Percentage')) r.getCell(2).numFmt = '0.00%';
  }
  dash.getColumn(1).width = 34;
  dash.getColumn(2).width = 24;

  // 2. Project Information
  const info = wb.addWorksheet('Project Information');
  info.addRow(['Field', 'Details']).font = { bold: true };
  [
    ['Project Name', 'StockSense'],
    ['Web Stack', 'React 19 + TypeScript + Vite 8 + Tailwind v4'],
    ['Android Stack', 'Kotlin + Jetpack Compose + Material 3 + Retrofit'],
    ['Backend Stack', 'PHP 8 + PDO MySQL + AI Engine (IntentEngine + PeriodParser + Gemini/Ollama)'],
    ['Test DB', env.db.database],
  ].forEach((r) => info.addRow(r));
  info.getColumn(1).width = 24;
  info.getColumn(2).width = 70;

  // 3..15 Category worksheets
  addTestCaseSheet(wb, 'Master Test Cases', cases);
  const sheetMap = [
    ['Web Testing', (c) => c.category === 'Web Selenium'],
    ['Android Testing', (c) => c.category === 'Android Appium'],
    ['API Testing', (c) => c.category === 'Backend API'],
    ['Database Testing', (c) => c.category === 'Database'],
    ['Integration Testing', (c) => c.category === 'Integration'],
    ['Validation Testing', (c) => c.category === 'Validation'],
    ['Authentication Testing', (c) => c.category === 'Authentication'],
    ['Security Assessment', (c) => c.category === 'Security'],
    ['Performance Testing', (c) => c.category === 'Performance'],
    ['Accessibility Testing', (c) => c.category === 'Accessibility'],
    ['Reliability Testing', (c) => c.category === 'Reliability'],
    ['AI Testing', (c) => c.category === 'AI'],
    ['Failed Test Cases', (c) => c.status === 'FAILED'],
    ['Blocked Test Cases', (c) => c.status === 'BLOCKED'],
  ];
  for (const [name, pred] of sheetMap) {
    addTestCaseSheet(wb, name, cases.filter(pred));
  }

  // 18. Defect Register
  const defWs = wb.addWorksheet('Defect Register');
  defWs.addRow(['Defect ID', 'Test Case ID', 'Module', 'Severity', 'Summary', 'Status']).font = { bold: true };
  const failedCases = cases.filter((c) => c.status === 'FAILED');
  failedCases.forEach((c) => {
    defWs.addRow([c.defectRef || `DEF-${c.id}`, c.id, c.module, c.severity, c.actual, 'Open']);
  });

  // 19. Requirements Traceability
  const rtmWs = wb.addWorksheet('Requirements Traceability');
  rtmWs.addRow(['Module', 'Total Cases', 'Passed', 'Failed', 'Blocked']).font = { bold: true };
  const byMod = {};
  for (const c of cases) {
    byMod[c.module] = byMod[c.module] || { total: 0, p: 0, f: 0, b: 0 };
    byMod[c.module].total++;
    if (c.status === 'PASSED') byMod[c.module].p++;
    else if (c.status === 'FAILED') byMod[c.module].f++;
    else if (c.status === 'BLOCKED') byMod[c.module].b++;
  }
  for (const [m, s] of Object.entries(byMod)) {
    rtmWs.addRow([m, s.total, s.p, s.f, s.b]);
  }

  // 20. Execution History
  const histWs = wb.addWorksheet('Execution History');
  histWs.addRow(['Run Timestamp', 'Total', 'Executed', 'Passed', 'Failed', 'Blocked', 'Pass %']).font = { bold: true };
  const s = master.summary;
  histWs.addRow([master.generatedAt, s.total, s.executed, s.passed, s.failed, s.blocked, `${s.passPct}%`]);

  // 21. Final Quality Summary
  const finWs = wb.addWorksheet('Final Quality Summary');
  finWs.addRow(['Quality Gate', 'Target', 'Actual', 'Status']).font = { bold: true };
  finWs.addRow(['Minimum 400 unique test cases', '>= 400', s.total, s.total >= 400 ? 'MET' : 'NOT MET']);
  finWs.addRow(['Pass rate of executed tests', '>= 95%', `${s.passPct}%`, s.passPct >= 95 ? 'MET' : 'NOT MET']);
  finWs.addRow(['Zero unresolved critical defects', '0', failedCases.filter((c) => c.severity === 'Critical').length, failedCases.filter((c) => c.severity === 'Critical').length === 0 ? 'MET' : 'NOT MET']);
  finWs.addRow(['Android Appium live execution', 'Device + Appium', `${cases.filter((c) => c.category === 'Android Appium' && c.status === 'BLOCKED').length} blocked`, 'Requires Emulator/Device']);

  const outPath = path.join(env.paths.reports, 'excel', 'MASTER_SOFTWARE_TEST_REPORT.xlsx');
  ensureDir(path.dirname(outPath));
  await wb.xlsx.writeFile(outPath);
  console.log(`[report:excel] Generated ${outPath}`);
  return outPath;
}

if (require.main === module) {
  generateExcelReport().catch((err) => {
    console.error(err);
    process.exit(1);
  });
}

module.exports = { generateExcelReport };
