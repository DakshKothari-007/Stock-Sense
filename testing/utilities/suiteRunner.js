const { TestRegistry } = require('./testRegistry');

const globalRegistry = new TestRegistry();

function defineSuite(suiteMeta, cases) {
  for (const tc of cases) {
    globalRegistry.register({
      module: suiteMeta.module,
      platform: suiteMeta.platform,
      category: suiteMeta.category,
      ...tc,
    });
  }

  return function registerMochaTests() {
    describe(`${suiteMeta.category} — ${suiteMeta.module}`, function () {
      for (const tc of cases) {
        it(`${tc.id}: ${tc.scenario}`, async function () {
          const start = Date.now();
          try {
            const outcome = await tc.run(this);
            const durationMs = Date.now() - start;
            if (outcome && outcome.status === 'BLOCKED') {
              globalRegistry.recordResult(tc.id, {
                status: 'BLOCKED',
                actual: outcome.actual || 'Blocked by missing runtime prerequisite',
                durationMs,
                evidencePath: outcome.evidencePath || '',
                remarks: outcome.remarks || '',
              });
              return;
            }
            globalRegistry.recordResult(tc.id, {
              status: 'PASSED',
              actual: (outcome && outcome.actual) || tc.expected,
              durationMs,
              evidencePath: (outcome && outcome.evidencePath) || '',
              remarks: (outcome && outcome.remarks) || '',
            });
          } catch (err) {
            const durationMs = Date.now() - start;
            globalRegistry.recordResult(tc.id, {
              status: 'FAILED',
              actual: err && err.message ? err.message : String(err),
              durationMs,
              defectRef: `DEF-${tc.id}`,
              remarks: 'Failed during automated execution',
            });
            throw err;
          }
        });
      }
    });
  };
}

module.exports = {
  globalRegistry,
  defineSuite,
};
