const { globalRegistry } = require('../utilities/suiteRunner');

const suiteFiles = [
  '../tests/web/web.spec.js',
  '../tests/android/android.spec.js',
  '../tests/api/api.spec.js',
  '../tests/database/database.spec.js',
  '../tests/integration/integration.spec.js',
  '../tests/validation/validation.spec.js',
  '../tests/authentication/auth.spec.js',
  '../tests/security/security.spec.js',
  '../tests/performance/performance.spec.js',
  '../tests/accessibility/accessibility.spec.js',
  '../tests/reliability/reliability.spec.js',
  '../tests/ai/ai.spec.js',
];

for (const f of suiteFiles) {
  require(f);
}

const all = globalRegistry.getAll();
const counts = {};
for (const c of all) {
  counts[c.category] = (counts[c.category] || 0) + 1;
}

console.log('=== TEST INVENTORY VERIFICATION ===');
console.log(JSON.stringify(counts, null, 2));
console.log(`Total unique test cases: ${all.length}`);

if (all.length < 400) {
  console.error(`FAIL: Expected at least 400 unique test cases, got ${all.length}`);
  process.exit(1);
}
console.log('PASS: Minimum 400 unique test cases verified.');
