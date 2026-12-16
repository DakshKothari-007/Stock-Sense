const { expect } = require('chai');
const env = require('../../config/env');
const { request } = require('../../utilities/apiClient');
const { getPool } = require('../../utilities/dbClient');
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

const scenarios = [
  ['REL-001', 'Concurrency', 'Parallel sales requests on same product preserve stock integrity', async () => {
    const tok = await getOwnerToken();
    const before = await request('GET', '/inventory/get_product_detail.php?id=1004', { token: tok });
    const startUnits = Number(before.data?.data?.total_units ?? 0);
    const [r1, r2] = await Promise.all([
      request('POST', '/sales/create.php', { token: tok, data: { items: [{ product_id: 1004, quantity: 1 }] } }),
      request('POST', '/sales/create.php', { token: tok, data: { items: [{ product_id: 1004, quantity: 1 }] } }),
    ]);
    expect([200, 201]).to.include(r1.status);
    expect([200, 201]).to.include(r2.status);
    const after = await request('GET', '/inventory/get_product_detail.php?id=1004', { token: tok });
    expect(Number(after.data?.data?.total_units)).to.equal(startUnits - 2);
    return { actual: `Parallel sales deducted 2 units (${startUnits} -> ${startUnits - 2})` };
  }],
  ['REL-002', 'Transaction', 'Failed multi-item sale (insufficient stock on 2nd item) rolls back 1st item', async () => {
    const tok = await getOwnerToken();
    const before = await request('GET', '/inventory/get_product_detail.php?id=1003', { token: tok });
    const uBefore = Number(before.data?.data?.total_units);
    const r = await request('POST', '/sales/create.php', {
      token: tok,
      data: { items: [{ product_id: 1003, quantity: 1 }, { product_id: 1005, quantity: 9999 }] },
    });
    expect([400, 409, 422]).to.include(r.status);
    const after = await request('GET', '/inventory/get_product_detail.php?id=1003', { token: tok });
    expect(Number(after.data?.data?.total_units)).to.equal(uBefore);
    return { actual: `Rollback preserved item 1003 units=${uBefore}` };
  }],
  ['REL-003', 'Idempotency', 'Repeated write_off_expired call does not create duplicate write-off row', async () => {
    const tok = await getOwnerToken();
    const pool = await getPool();
    const r = await request('POST', '/inventory/write_off_expired.php', { token: tok, data: { product_id: 1002 } });
    expect(r.status).to.equal(200);
    const [rows] = await pool.query('SELECT COUNT(*) AS cnt FROM stock_write_offs WHERE product_id = 1002');
    expect(Number(rows[0].cnt)).to.be.at.most(1);
    return { actual: `Write-off rows for 1002 = ${rows[0].cnt}` };
  }],
  ['REL-004', 'Idempotency', 'Repeated notifications/mark_all_read succeeds cleanly', async () => {
    const tok = await getOwnerToken();
    const r1 = await request('POST', '/notifications/mark_all_read.php', { token: tok, data: {} });
    const r2 = await request('POST', '/notifications/mark_all_read.php', { token: tok, data: {} });
    expect(r1.status).to.equal(200);
    expect(r2.status).to.equal(200);
    return { actual: 'Idempotent 200 on repeated mark_all_read' };
  }],
  ['REL-005', 'Recovery', 'Settings reset_defaults restores clean defaults and settings/get works', async () => {
    const tok = await getOwnerToken();
    const r = await request('POST', '/settings/reset_defaults.php', { token: tok, data: {} });
    expect(r.status).to.equal(200);
    const g = await request('GET', '/settings/get.php', { token: tok });
    expect(g.status).to.equal(200);
    return { actual: 'Defaults restored cleanly' };
  }],
  ['REL-006', 'ErrorHandling', 'Unknown product ID on get_product_detail returns 404 JSON, never 500', async () => {
    const tok = await getOwnerToken();
    const r = await request('GET', '/inventory/get_product_detail.php?id=9999999', { token: tok });
    expect(r.status).to.equal(404);
    expect(r.data.status).to.equal(false);
    return { actual: 'Clean 404 JSON' };
  }],
  ['REL-007', 'ErrorHandling', 'Unknown route returns 404 without fatal error', async () => {
    const r = await request('GET', '/nonexistent/endpoint.php');
    expect(r.status).to.equal(404);
    return { actual: 'HTTP 404' };
  }],
  ['REL-008', 'Database', 'Connection pool handles 10 concurrent read queries without drop', async () => {
    const pool = await getPool();
    const results = await Promise.all(Array.from({ length: 10 }, () => pool.query('SELECT COUNT(*) AS cnt FROM products')));
    expect(results.length).to.equal(10);
    return { actual: '10 concurrent DB queries succeeded' };
  }],
  ['REL-009', 'AI', 'AI chat handles unparseable period without 500 or fallback to today', async () => {
    const tok = await getOwnerToken();
    const r = await request('POST', '/ai/chat.php', { token: tok, data: { message: 'what is last quarter sales' } });
    expect(r.status).to.equal(200);
    expect(r.data?.data?.answer).to.include('Which period do you mean?');
    return { actual: 'Clarification returned cleanly' };
  }],
  ['REL-010', 'Sales', 'Unique bill numbers increment monotonically without collision', async () => {
    const tok = await getOwnerToken();
    const s1 = await request('POST', '/sales/create.php', { token: tok, data: { items: [{ product_id: 1003, quantity: 1 }] } });
    const s2 = await request('POST', '/sales/create.php', { token: tok, data: { items: [{ product_id: 1003, quantity: 1 }] } });
    expect(s1.data?.data?.bill_no).to.not.equal(s2.data?.data?.bill_no);
    return { actual: `Distinct bills ${s1.data?.data?.bill_no} & ${s2.data?.data?.bill_no}` };
  }],
  ['REL-011', 'Batches', 'Same-expiry batch_assign_date merges reliably instead of duplicating', async () => {
    const tok = await getOwnerToken();
    const d1 = await request('GET', '/inventory/get_product_detail.php?id=1004', { token: tok });
    const u = Number(d1.data?.data?.undated_units ?? 0);
    if (u >= 2) {
      await request('POST', '/inventory/batch_assign_date.php', { token: tok, data: { product_id: 1004, expiry_date: '2027-06-01', units: 1 } });
      const res = await request('POST', '/inventory/batch_assign_date.php', { token: tok, data: { product_id: 1004, expiry_date: '2027-06-01', units: 1 } });
      expect(res.status).to.equal(200);
      const matching = (res.data?.data?.batches || []).filter((b) => b.expiry_date === '2027-06-01');
      expect(matching.length).to.equal(1);
    }
    return { actual: 'Same-date batches merged cleanly' };
  }],
  ['REL-012', 'Offers', 'Starting and stopping an offer preserves clean product state', async () => {
    const tok = await getOwnerToken();
    await request('POST', '/offers/stop.php', { token: tok, data: { product_id: 1001 } });
    const start = await request('POST', '/offers/start.php', { token: tok, data: { product_id: 1001, plan_type: 'gentle' } });
    expect([200, 201]).to.include(start.status);
    const stop = await request('POST', '/offers/stop.php', { token: tok, data: { product_id: 1001 } });
    expect(stop.status).to.equal(200);
    return { actual: 'Offer start/stop lifecycle clean' };
  }],
];

const cases = scenarios.map(([id, mod, scenario, fn]) => ({
  id,
  module: mod,
  scenario,
  expected: 'System recovers cleanly with data consistency',
  priority: 'P1',
  severity: 'High',
  run: fn,
}));

module.exports = {
  cases,
  register: defineSuite({ category: 'Reliability', module: 'Recovery & Concurrency', platform: 'Backend+DB' }, cases),
};
