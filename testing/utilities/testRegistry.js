const fs = require('fs');
const path = require('path');
const env = require('../config/env');
const { ensureDir } = require('./logger');

const RESULTS_FILE = path.join(env.paths.reports, 'json', 'master-results.json');

class TestRegistry {
  constructor() {
    this.records = new Map();
    this.startedAt = new Date().toISOString();
  }

  register(meta) {
    if (!meta || !meta.id) throw new Error('Test case must include unique id');
    if (this.records.has(meta.id)) {
      throw new Error(`Duplicate test case ID detected: ${meta.id}`);
    }
    this.records.set(meta.id, {
      id: meta.id,
      module: meta.module || 'General',
      platform: meta.platform || 'Backend',
      category: meta.category || 'API',
      scenario: meta.scenario || '',
      preconditions: meta.preconditions || 'Isolated test DB seeded',
      testData: meta.testData || '',
      steps: meta.steps || '',
      expected: meta.expected || '',
      actual: '',
      status: 'NOT EXECUTED',
      priority: meta.priority || 'P1',
      severity: meta.severity || 'Medium',
      durationMs: 0,
      executedAt: '',
      evidencePath: '',
      defectRef: '',
      remarks: '',
    });
  }

  recordResult(id, update) {
    const existing = this.records.get(id);
    if (!existing) {
      this.register({ id, ...update });
    }
    const target = this.records.get(id);
    Object.assign(target, update, {
      executedAt: update.executedAt || new Date().toISOString(),
    });
  }

  getAll() {
    return Array.from(this.records.values());
  }

  save(extra = {}) {
    ensureDir(path.dirname(RESULTS_FILE));
    const list = this.getAll();
    const summary = computeSummary(list);
    const payload = {
      project: 'StockSense',
      generatedAt: new Date().toISOString(),
      startedAt: this.startedAt,
      summary,
      ...extra,
      cases: list,
    };
    fs.writeFileSync(RESULTS_FILE, JSON.stringify(payload, null, 2), 'utf8');
    return payload;
  }
}

function computeSummary(cases) {
  const total = cases.length;
  const passed = cases.filter((c) => c.status === 'PASSED').length;
  const failed = cases.filter((c) => c.status === 'FAILED').length;
  const blocked = cases.filter((c) => c.status === 'BLOCKED').length;
  const skipped = cases.filter((c) => c.status === 'SKIPPED').length;
  const notExecuted = cases.filter((c) => c.status === 'NOT EXECUTED').length;
  const executed = passed + failed;
  const passPct = executed > 0 ? Number(((passed / executed) * 100).toFixed(2)) : 0;
  const execCoveragePct = total > 0 ? Number(((executed / total) * 100).toFixed(2)) : 0;
  return {
    total,
    executed,
    passed,
    failed,
    blocked,
    skipped,
    notExecuted,
    passPct,
    execCoveragePct,
  };
}

module.exports = {
  TestRegistry,
  computeSummary,
  RESULTS_FILE,
};
