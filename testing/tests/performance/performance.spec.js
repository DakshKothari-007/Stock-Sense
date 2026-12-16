const { expect } = require('chai');
const autocannon = require('autocannon');
const env = require('../../config/env');
const { request } = require('../../utilities/apiClient');
const { saveEvidenceJson } = require('../../utilities/logger');
const { defineSuite } = require('../../utilities/suiteRunner');
const { extractToken } = require('../../utilities/authHelper');

let ownerToken = null;
async function getOwnerToken() {
  if (!ownerToken) {
    const r = await request('POST', '/auth/login.php', {
      data: { email: env.users.ownerEmail, password: env.users.ownerPassword },
    });
    ownerToken = extractToken(r);
  }
  return ownerToken;
}

function runLoad(urlPath, token, connections = 5, duration = 2) {
  return new Promise((resolve, reject) => {
    autocannon(
      {
        url: `${env.apiBaseUrl}${urlPath}`,
        connections,
        duration,
        headers: token ? { Authorization: `Bearer ${token}` } : {},
      },
      (err, res) => (err ? reject(err) : resolve(res))
    );
  });
}

const singleEndpointPerf = [
  ['PERF-001', 'Dashboard summary responds < 1000ms', 'GET', '/dashboard/summary.php', 1000],
  ['PERF-002', 'Inventory list responds < 1000ms', 'GET', '/inventory/get_products.php', 1000],
  ['PERF-003', 'Product detail responds < 1000ms', 'GET', '/inventory/get_product_detail.php?id=1001', 1000],
  ['PERF-004', 'Sales summary (today) responds < 1000ms', 'GET', '/sales/summary.php?period=today', 1000],
  ['PERF-005', 'Sales summary (90_days) responds < 1500ms', 'GET', '/sales/summary.php?period=90_days', 1500],
  ['PERF-006', 'Sales list responds < 1000ms', 'GET', '/sales/list.php?page=1&limit=20', 1000],
  ['PERF-007', 'Reorder recommendations respond < 1200ms', 'GET', '/reorder/list.php', 1200],
  ['PERF-008', 'Expiry plan (ai=0) responds < 1200ms', 'GET', '/inventory/expiry_plan.php?ai=0', 1200],
  ['PERF-009', 'Notifications list responds < 1000ms', 'GET', '/notifications/list.php', 1000],
  ['PERF-010', 'Staff list responds < 800ms', 'GET', '/staff/list.php', 800],
  ['PERF-011', 'Settings get responds < 800ms', 'GET', '/settings/get.php', 800],
  ['PERF-012', 'AI chat SQL intent responds < 1500ms', 'POST', '/ai/chat.php', 1500, { message: 'What is low in stock?' }],
];

const cases = singleEndpointPerf.map(([id, scenario, method, path, maxMs, body]) => ({
  id,
  module: 'Performance',
  scenario,
  expected: `Response < ${maxMs}ms`,
  priority: 'P1',
  severity: 'Medium',
  run: async () => {
    const tok = await getOwnerToken();
    const r = await request(method, path, { token: tok, data: body });
    expect(r.status).to.equal(200);
    expect(r.elapsedMs).to.be.lessThan(maxMs);
    return { actual: `${r.elapsedMs}ms (limit ${maxMs}ms)` };
  },
}));

const loadTests = [
  ['PERF-013', 'Autocannon load test on GET /inventory/get_products.php (5 conn, 2s)', '/inventory/get_products.php'],
  ['PERF-014', 'Autocannon load test on GET /dashboard/summary.php (5 conn, 2s)', '/dashboard/summary.php'],
  ['PERF-015', 'Autocannon load test on GET /sales/summary.php?period=30_days (5 conn, 2s)', '/sales/summary.php?period=30_days'],
  ['PERF-016', 'Autocannon load test on GET /auth/me.php (8 conn, 2s)', '/auth/me.php'],
];

for (const [id, scenario, urlPath] of loadTests) {
  cases.push({
    id,
    module: 'Load',
    scenario,
    expected: '0 non-2xx errors and p99 < 2000ms',
    priority: 'P1',
    severity: 'Medium',
    run: async () => {
      const tok = await getOwnerToken();
      const res = await runLoad(urlPath, tok, urlPath.includes('me.php') ? 8 : 5, 2);
      const ev = saveEvidenceJson('performance', `${id}-results.json`, {
        url: urlPath,
        requests: res.requests,
        latency: res.latency,
        non2xx: res.non2xx,
        errors: res.errors,
      });
      expect(res.errors).to.equal(0);
      expect(res.non2xx).to.equal(0);
      expect(res.latency.p99).to.be.lessThan(2000);
      return { actual: `p50=${res.latency.p50}ms, p99=${res.latency.p99}ms, req/s=${res.requests.average}`, evidencePath: ev };
    },
  });
}

module.exports = {
  cases,
  register: defineSuite({ category: 'Performance', module: 'Latency & Load', platform: 'Backend' }, cases),
};
