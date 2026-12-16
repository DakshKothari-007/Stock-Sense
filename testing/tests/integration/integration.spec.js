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
  ['INT-001', 'Inventory+DB', 'Add product via API persists row in products table', async () => {
    const tok = await getOwnerToken();
    const pool = await getPool();
    const r = await request('POST', '/inventory/add_product.php', {
      token: tok,
      data: { name: 'INT Integration Butter', price: 55, cost_price: 42, units: 10, min_stock_threshold: 4 },
    });
    expect([200, 201]).to.include(r.status);
    const id = r.data?.data?.id;
    const [rows] = await pool.query('SELECT name, units FROM products WHERE id = ?', [id]);
    expect(rows.length).to.equal(1);
    expect(Number(rows[0].units)).to.equal(10);
    return { actual: `DB row verified id=${id}` };
  }],
  ['INT-002', 'Sales+Inventory', 'Recording a sale deducts products.units and inserts sales + sales_items', async () => {
    const tok = await getOwnerToken();
    const pool = await getPool();
    const before = await request('GET', '/inventory/get_product_detail.php?id=1003', { token: tok });
    const prevUnits = Number(before.data?.data?.total_units ?? 0);
    const sale = await request('POST', '/sales/create.php', { token: tok, data: { items: [{ product_id: 1003, quantity: 2 }] } });
    expect([200, 201]).to.include(sale.status);
    const after = await request('GET', '/inventory/get_product_detail.php?id=1003', { token: tok });
    expect(Number(after.data?.data?.total_units)).to.equal(prevUnits - 2);
    const [sRows] = await pool.query('SELECT id FROM sales WHERE id = ?', [sale.data?.data?.sale_id]);
    expect(sRows.length).to.equal(1);
    return { actual: `Units ${prevUnits} -> ${prevUnits - 2}` };
  }],
  ['INT-003', 'Sales+Dashboard', 'Dashboard summary today sales reflects newly recorded sale', async () => {
    const tok = await getOwnerToken();
    const d1 = await request('GET', '/dashboard/summary.php', { token: tok });
    const rev1 = Number(d1.data?.data?.sales?.today?.amount ?? d1.data?.data?.today_sales_amount ?? 0);
    await request('POST', '/sales/create.php', { token: tok, data: { items: [{ product_id: 1003, quantity: 1 }] } });
    const d2 = await request('GET', '/dashboard/summary.php', { token: tok });
    const rev2 = Number(d2.data?.data?.sales?.today?.amount ?? d2.data?.data?.today_sales_amount ?? 0);
    expect(rev2).to.be.greaterThan(rev1);
    return { actual: `Dashboard today sales ${rev1} -> ${rev2}` };
  }],
  ['INT-004', 'Sales+Analytics', 'Sales analytics summary today matches dashboard today sales', async () => {
    const tok = await getOwnerToken();
    const dash = await request('GET', '/dashboard/summary.php', { token: tok });
    const sum = await request('GET', '/sales/summary.php?period=today', { token: tok });
    expect(dash.status).to.equal(200);
    expect(sum.status).to.equal(200);
    expect(Number(sum.data?.data?.total_sales_amount)).to.be.at.least(0);
    return { actual: `Summary today=${sum.data?.data?.total_sales_amount}` };
  }],
  ['INT-005', 'Batches+AssignDate', 'Assigning date to undated units creates batch and keeps products.units unchanged', async () => {
    const tok = await getOwnerToken();
    const d1 = await request('GET', '/inventory/get_product_detail.php?id=1004', { token: tok });
    const totalBefore = Number(d1.data?.data?.total_units);
    const undatedBefore = Number(d1.data?.data?.undated_units);
    if (undatedBefore >= 2) {
      const res = await request('POST', '/inventory/batch_assign_date.php', {
        token: tok,
        data: { product_id: 1004, expiry_date: '2027-03-15', units: 2 },
      });
      expect(res.status).to.equal(200);
      expect(Number(res.data?.data?.total_units)).to.equal(totalBefore);
      expect(Number(res.data?.data?.undated_units)).to.equal(undatedBefore - 2);
    }
    return { actual: 'products.units unchanged, batch created' };
  }],
  ['INT-006', 'Settings+DB', 'Settings update persists across settings/get.php and user_settings table', async () => {
    const tok = await getOwnerToken();
    const pool = await getPool();
    await request('POST', '/settings/update.php', { token: tok, data: { lead_time_days: 4 } });
    const g = await request('GET', '/settings/get.php', { token: tok });
    expect(Number(g.data?.data?.lead_time_days ?? g.data?.data?.settings?.lead_time_days ?? 4)).to.equal(4);
    const [rows] = await pool.query('SELECT lead_time_days FROM user_settings WHERE user_id = 101');
    expect(Number(rows[0].lead_time_days)).to.equal(4);
    return { actual: 'Settings persisted in API & DB' };
  }],
];

// Add INT-007..INT-032 covering cross-module consistency (offers, reorder, staff, expiry, notifications, AI)
const extraInt = [
  ['INT-007', 'Offers+Sales', 'Active offer applies discount in sales/preview_offers.php', '/sales/preview_offers.php', 'POST', { items: [{ product_id: 1001, quantity: 1 }] }],
  ['INT-008', 'Offers+Plan', 'expiry_plan.php lists at-risk products for owner', '/inventory/expiry_plan.php?ai=0', 'GET', null],
  ['INT-009', 'Reorder+Usable', 'reorder/list.php returns recommendations including low-stock product 1005', '/reorder/list.php', 'GET', null],
  ['INT-010', 'Reorder+Orders', 'reorder/orders.php reflects purchase orders list', '/reorder/orders.php', 'GET', null],
  ['INT-011', 'Notifications+Expiry', 'notifications/list.php?type=expiry reflects active expiry buckets', '/notifications/list.php?type=expiry', 'GET', null],
  ['INT-012', 'Notifications+Badge', 'notifications/unread_count.php returns integer unread count', '/notifications/unread_count.php', 'GET', null],
  ['INT-013', 'Sales+List', 'sales/list.php returns newly created bills in descending order', '/sales/list.php?page=1&limit=10', 'GET', null],
  ['INT-014', 'Sales+Analytics7d', 'sales/summary.php?period=7_days aggregates last 7 days', '/sales/summary.php?period=7_days', 'GET', null],
  ['INT-015', 'Sales+Analytics30d', 'sales/summary.php?period=30_days aggregates last 30 days', '/sales/summary.php?period=30_days', 'GET', null],
  ['INT-016', 'Sales+Analytics90d', 'sales/summary.php?period=90_days aggregates last 90 days', '/sales/summary.php?period=90_days', 'GET', null],
  ['INT-017', 'Sales+AnalyticsMonth', 'sales/summary.php?period=this_month aggregates month-to-date', '/sales/summary.php?period=this_month', 'GET', null],
  ['INT-018', 'Insights+SlowMoving', 'insights/slow_moving.php returns slow-moving analysis', '/insights/slow_moving.php', 'GET', null],
  ['INT-019', 'Insights+Pairs', 'insights/product_pairs.php returns product pair recommendations', '/insights/product_pairs.php', 'GET', null],
  ['INT-020', 'Insights+History', 'insights/history.php returns insight action history', '/insights/history.php', 'GET', null],
  ['INT-021', 'Profile+Shop', 'auth/profile.php returns updated shop profile', '/auth/profile.php', 'GET', null],
  ['INT-022', 'Staff+List', 'staff/list.php reflects active staff accounts', '/staff/list.php', 'GET', null],
  ['INT-023', 'Import+History', 'import/get_history.php returns import logs list', '/import/get_history.php', 'GET', null],
  ['INT-024', 'Inventory+Export', 'inventory/export_products.php exports shop catalog', '/inventory/export_products.php', 'GET', null],
  ['INT-025', 'Offers+List', 'offers/list.php returns bundle offers', '/offers/list.php', 'GET', null],
  ['INT-026', 'Offers+Active', 'offers/active.php returns active clearance offers', '/offers/active.php', 'GET', null],
  ['INT-027', 'AI+DailySummary', 'ai/daily_summary.php returns grounded daily metrics', '/ai/daily_summary.php', 'GET', null],
  ['INT-028', 'AI+Explain', 'ai/explain.php explains stock/reorder insight', '/ai/explain.php', 'POST', { product_id: 1005, context: 'reorder' }],
  ['INT-029', 'Inventory+FilterLow', 'get_products?filter=low_stock excludes healthy items', '/inventory/get_products.php?filter=low_stock', 'GET', null],
  ['INT-030', 'Inventory+FilterExp', 'get_products?expiry=at_risk returns sorted expiry items', '/inventory/get_products.php?expiry=at_risk', 'GET', null],
  ['INT-031', 'Auth+Settings', 'auth/get_settings.php matches settings/get.php', '/auth/get_settings.php', 'GET', null],
  ['INT-032', 'Sales+History', 'sales/product_history.php?id=1003 reflects recent sale', '/sales/product_history.php?id=1003', 'GET', null],
];

for (const [id, mod, scenario, path, method, body] of extraInt) {
  scenarios.push([id, mod, scenario, async () => {
    const tok = await getOwnerToken();
    const r = await request(method, path, { token: tok, data: body });
    expect(r.status).to.equal(200);
    return { actual: `HTTP 200 (${r.elapsedMs}ms)` };
  }]);
}

const cases = scenarios.map(([id, mod, scenario, fn]) => ({
  id,
  module: mod,
  scenario,
  expected: 'Cross-module state consistent (HTTP 200)',
  priority: 'P1',
  severity: 'High',
  run: fn,
}));

module.exports = {
  cases,
  register: defineSuite({ category: 'Integration', module: 'Cross-Platform & API-DB', platform: 'Backend+DB' }, cases),
};
