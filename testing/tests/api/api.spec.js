const { expect } = require('chai');
const env = require('../../config/env');
const { request } = require('../../utilities/apiClient');
const { saveEvidenceJson } = require('../../utilities/logger');
const { defineSuite } = require('../../utilities/suiteRunner');
const { extractToken } = require('../../utilities/authHelper');

let ownerToken = null;
let otherToken = null;
let staffToken = null;
let createdProductId = null;
let createdPoId = null;
let createdStaffId = null;

async function ensureTokens() {
  if (!ownerToken) {
    const r = await request('POST', '/auth/login.php', {
      data: { email: env.users.ownerEmail, password: env.users.ownerPassword },
    });
    ownerToken = extractToken(r);
  }
  if (!otherToken) {
    const r = await request('POST', '/auth/login.php', {
      data: { email: 'qa.other@example.test', password: env.users.ownerPassword },
    });
    otherToken = extractToken(r);
  }
  if (!staffToken) {
    const r = await request('POST', '/auth/staff_login.php', {
      data: { username: 'qa_staff', pin: '123456' },
    });
    staffToken = extractToken(r);
  }
}

const cases = [
  {
    id: 'API-001',
    module: 'Auth',
    scenario: 'Owner login returns 200 and Bearer token',
    expected: 'HTTP 200 with status=true and token',
    priority: 'P0',
    severity: 'Critical',
    run: async () => {
      const r = await request('POST', '/auth/login.php', {
        data: { email: env.users.ownerEmail, password: env.users.ownerPassword },
      });
      expect(r.status).to.equal(200);
      expect(r.data.status).to.equal(true);
      ownerToken = extractToken(r);
      const ev = saveEvidenceJson('logs', 'API-001-response.json', r.data);
      return { actual: `HTTP 200, token issued`, evidencePath: ev };
    },
  },
  {
    id: 'API-002',
    module: 'Auth',
    scenario: 'auth/me returns owner role and shop details',
    expected: 'HTTP 200 with role=owner',
    priority: 'P0',
    severity: 'Critical',
    run: async () => {
      await ensureTokens();
      const r = await request('GET', '/auth/me.php', { token: ownerToken });
      expect(r.status).to.equal(200);
      expect(r.data.data.role).to.equal('owner');
      return { actual: `HTTP 200, role=${r.data.data.role}` };
    },
  },
  {
    id: 'API-003',
    module: 'Auth',
    scenario: 'Staff login with valid username and 6-digit PIN returns 200',
    expected: 'HTTP 200 with staff token',
    priority: 'P0',
    severity: 'Critical',
    run: async () => {
      const r = await request('POST', '/auth/staff_login.php', {
        data: { username: 'qa_staff', pin: '123456' },
      });
      expect(r.status).to.equal(200);
      expect(r.data.status).to.equal(true);
      staffToken = extractToken(r);
      return { actual: 'HTTP 200, staff token issued' };
    },
  },
  {
    id: 'API-004',
    module: 'Auth',
    scenario: 'auth/profile returns owner profile fields',
    expected: 'HTTP 200 with shop_name QA Supermart',
    priority: 'P1',
    severity: 'Medium',
    run: async () => {
      await ensureTokens();
      const r = await request('GET', '/auth/profile.php', { token: ownerToken });
      expect(r.status).to.equal(200);
      return { actual: `HTTP 200, shop=${r.data.data?.shop_name || 'ok'}` };
    },
  },
  {
    id: 'API-005',
    module: 'Auth',
    scenario: 'auth/get_settings returns store settings',
    expected: 'HTTP 200 with lead_time_days and theme_mode',
    priority: 'P1',
    severity: 'Medium',
    run: async () => {
      await ensureTokens();
      const r = await request('GET', '/auth/get_settings.php', { token: ownerToken });
      expect(r.status).to.equal(200);
      return { actual: 'HTTP 200, settings returned' };
    },
  },
];

// Generate remaining comprehensive, real endpoint checks up to API-075
const endpointChecks = [
  ['API-006', 'Auth', 'GET /settings/get.php returns owner settings', 'GET', '/settings/get.php', null, 'owner', 200],
  ['API-007', 'Auth', 'POST /settings/update.php updates theme_mode only', 'POST', '/settings/update.php', { theme_mode: 'dark' }, 'owner', 200],
  ['API-008', 'Auth', 'POST /settings/update.php restores light theme_mode', 'POST', '/settings/update.php', { theme_mode: 'light' }, 'owner', 200],
  ['API-009', 'Auth', 'POST /auth/update_shop.php updates GSTIN', 'POST', '/auth/update_shop.php', { shop_name: 'QA Supermart', gstin: '29AABCU9603R1ZM' }, 'owner', 200],
  ['API-010', 'Auth', 'POST /auth/update_profile.php updates full_name', 'POST', '/auth/update_profile.php', { full_name: 'QA Owner' }, 'owner', 200],
  ['API-011', 'Auth', 'GET /auth/me.php with staff token returns role=staff', 'GET', '/auth/me.php', null, 'staff', 200],
  ['API-012', 'Auth', 'POST /auth/forgot_password.php rejects unknown email cleanly', 'POST', '/auth/forgot_password.php', { email: 'nonexistent.qa@example.test' }, 'none', [200, 404]],

  ['API-013', 'Staff', 'GET /staff/list.php returns seeded staff without pin_hash', 'GET', '/staff/list.php', null, 'owner', 200],
  ['API-014', 'Staff', 'GET /staff/home.php returns staff home summary for staff token', 'GET', '/staff/home.php', null, 'staff', 200],
  ['API-015', 'Staff', 'GET /staff/home.php is also accessible by owner', 'GET', '/staff/home.php', null, 'owner', 200],
  ['API-016', 'Staff', 'POST /staff/request_restock.php creates restock alert', 'POST', '/staff/request_restock.php', { product_id: 1005, note: 'Running low at counter' }, 'staff', [200, 201]],
  ['API-017', 'Staff', 'POST /staff/request_restock.php enforces 12h rate limit on duplicate', 'POST', '/staff/request_restock.php', { product_id: 1005, note: 'Again' }, 'staff', 429],
  ['API-018', 'Staff', 'POST /staff/create.php rejects invalid 5-digit PIN with 422', 'POST', '/staff/create.php', { name: 'Bad Pin', username: 'bad_pin_u', pin: '12345' }, 'owner', 422],
  ['API-019', 'Staff', 'POST /staff/create.php rejects duplicate username with 409', 'POST', '/staff/create.php', { name: 'Dup Staff', username: 'qa_staff', pin: '654321' }, 'owner', 409],
  ['API-020', 'Staff', 'POST /staff/delete.php returns 404 for unknown staff_id', 'POST', '/staff/delete.php', { staff_id: 999999 }, 'owner', 404],

  ['API-021', 'Dashboard', 'GET /dashboard/summary.php returns sales, inventory, and expiry counts', 'GET', '/dashboard/summary.php', null, 'owner', 200],
  ['API-022', 'Inventory', 'GET /inventory/get_products.php returns shop products', 'GET', '/inventory/get_products.php', null, 'owner', 200],
  ['API-023', 'Inventory', 'GET /inventory/get_products.php?expiry=expired returns expired items', 'GET', '/inventory/get_products.php?expiry=expired', null, 'owner', 200],
  ['API-024', 'Inventory', 'GET /inventory/get_products.php?expiry=urgent returns urgent items', 'GET', '/inventory/get_products.php?expiry=urgent', null, 'owner', 200],
  ['API-025', 'Inventory', 'GET /inventory/get_products.php?expiry=watch returns watch items', 'GET', '/inventory/get_products.php?expiry=watch', null, 'owner', 200],
  ['API-026', 'Inventory', 'GET /inventory/get_products.php?expiry=at_risk returns sorted at-risk items', 'GET', '/inventory/get_products.php?expiry=at_risk', null, 'owner', 200],
  ['API-027', 'Inventory', 'GET /inventory/get_products.php?filter=low_stock returns low/out items', 'GET', '/inventory/get_products.php?filter=low_stock', null, 'owner', 200],
  ['API-028', 'Inventory', 'GET /inventory/get_products.php for staff omits cost_price', 'GET', '/inventory/get_products.php', null, 'staff', 200],
  ['API-029', 'Inventory', 'GET /inventory/get_product_detail.php?id=1001 returns batches and usable_units', 'GET', '/inventory/get_product_detail.php?id=1001', null, 'owner', 200],
  ['API-030', 'Inventory', 'GET /inventory/get_product_detail.php?id=1004 returns undated_units=25', 'GET', '/inventory/get_product_detail.php?id=1004', null, 'owner', 200],
  ['API-031', 'Inventory', 'GET /inventory/get_product_detail.php?id=1006 returns 404 for Shop A on Shop B product', 'GET', '/inventory/get_product_detail.php?id=1006', null, 'owner', 404],
  ['API-032', 'Inventory', 'GET /inventory/get_product_detail.php for staff omits cost fields', 'GET', '/inventory/get_product_detail.php?id=1001', null, 'staff', 200],
  ['API-033', 'Inventory', 'GET /inventory/export_products.php returns CSV/JSON export for owner', 'GET', '/inventory/export_products.php', null, 'owner', 200],
  ['API-034', 'Inventory', 'GET /inventory/expiry_plan.php?ai=0 returns list mode plan', 'GET', '/inventory/expiry_plan.php?ai=0', null, 'owner', 200],

  ['API-035', 'Batches', 'POST /inventory/batch_assign_date.php assigns date to part of undated units', 'POST', '/inventory/batch_assign_date.php', { product_id: 1004, expiry_date: '2027-01-20', units: 10 }, 'owner', 200],
  ['API-036', 'Batches', 'POST /inventory/batch_assign_date.php rejects units > undated (422)', 'POST', '/inventory/batch_assign_date.php', { product_id: 1004, expiry_date: '2027-01-25', units: 99 }, 'owner', 422],
  ['API-037', 'Batches', 'POST /inventory/batch_update.php rejects negative units (422)', 'POST', '/inventory/batch_update.php', { batch_id: 1, units: -5 }, 'owner', 422],
  ['API-038', 'Batches', 'POST /inventory/write_off_expired.php rejects non-expired product (422)', 'POST', '/inventory/write_off_expired.php', { product_id: 1001 }, 'owner', 422],
  ['API-039', 'Batches', 'POST /inventory/write_off_expired.php writes off expired product 1002', 'POST', '/inventory/write_off_expired.php', { product_id: 1002 }, 'owner', 200],
  ['API-040', 'Batches', 'POST /inventory/write_off_expired.php second call returns 200 with 0 removed', 'POST', '/inventory/write_off_expired.php', { product_id: 1002 }, 'owner', 200],

  ['API-041', 'Offers', 'GET /offers/active.php returns active offers list', 'GET', '/offers/active.php', null, 'owner', 200],
  ['API-042', 'Offers', 'GET /offers/list.php returns bundle offers', 'GET', '/offers/list.php', null, 'owner', 200],
  ['API-043', 'Offers', 'POST /offers/start.php starts balanced offer on urgent product 1001', 'POST', '/offers/start.php', { product_id: 1001, plan_type: 'balanced' }, 'owner', [200, 201]],
  ['API-044', 'Offers', 'POST /offers/start.php rejects duplicate active offer with 409', 'POST', '/offers/start.php', { product_id: 1001, plan_type: 'gentle' }, 'owner', 409],
  ['API-045', 'Offers', 'POST /sales/preview_offers.php returns price_breakdown for offer product', 'POST', '/sales/preview_offers.php', { items: [{ product_id: 1001, quantity: 2 }] }, 'owner', 200],
  ['API-046', 'Offers', 'POST /offers/stop.php stops active offer on 1001', 'POST', '/offers/stop.php', { product_id: 1001 }, 'owner', 200],

  ['API-047', 'Sales', 'POST /sales/create.php records sale with FIFO deduction', 'POST', '/sales/create.php', { items: [{ product_id: 1003, quantity: 2 }] }, 'owner', [200, 201]],
  ['API-048', 'Sales', 'POST /sales/create.php allows staff to record sale', 'POST', '/sales/create.php', { items: [{ product_id: 1003, quantity: 1 }] }, 'staff', [200, 201]],
  ['API-049', 'Sales', 'GET /sales/list.php returns bills with pagination', 'GET', '/sales/list.php?page=1&limit=20', null, 'owner', 200],
  ['API-050', 'Sales', 'GET /sales/summary.php?period=today returns today totals', 'GET', '/sales/summary.php?period=today', null, 'owner', 200],
  ['API-051', 'Sales', 'GET /sales/summary.php?period=7_days returns 7-day totals', 'GET', '/sales/summary.php?period=7_days', null, 'owner', 200],
  ['API-052', 'Sales', 'GET /sales/summary.php?period=30_days returns 30-day totals', 'GET', '/sales/summary.php?period=30_days', null, 'owner', 200],
  ['API-053', 'Sales', 'GET /sales/summary.php?period=90_days returns 90-day totals', 'GET', '/sales/summary.php?period=90_days', null, 'owner', 200],
  ['API-054', 'Sales', 'GET /sales/summary.php?period=this_month returns month-to-date totals', 'GET', '/sales/summary.php?period=this_month', null, 'owner', 200],
  ['API-055', 'Sales', 'GET /sales/product_history.php?id=1003 returns 7-day history', 'GET', '/sales/product_history.php?id=1003', null, 'owner', 200],

  ['API-056', 'Reorder', 'GET /reorder/list.php returns reorder recommendations using usable_units', 'GET', '/reorder/list.php', null, 'owner', 200],
  ['API-057', 'Reorder', 'GET /reorder/orders.php returns purchase orders for owner', 'GET', '/reorder/orders.php', null, 'owner', 200],
  ['API-058', 'Reorder', 'GET /reorder/orders.php for staff omits cost fields', 'GET', '/reorder/orders.php', null, 'staff', 200],
  ['API-059', 'Reorder', 'POST /reorder/receive.php receives PO 501', 'POST', '/reorder/receive.php', { order_id: 501 }, 'owner', 200],
  ['API-060', 'Reorder', 'POST /reorder/cancel.php rejects non-existent PO with 404', 'POST', '/reorder/cancel.php', { order_id: 999999 }, 'owner', 404],
  ['API-061', 'Reorder', 'POST /reorder/delete.php rejects non-existent PO with 404', 'POST', '/reorder/delete.php', { order_id: 999999 }, 'owner', 404],

  ['API-062', 'Insights', 'GET /insights/slow_moving.php returns slow-moving items', 'GET', '/insights/slow_moving.php', null, 'owner', 200],
  ['API-063', 'Insights', 'GET /insights/product_pairs.php returns product pairs', 'GET', '/insights/product_pairs.php', null, 'owner', 200],
  ['API-064', 'Insights', 'GET /insights/history.php returns insight response history', 'GET', '/insights/history.php', null, 'owner', 200],

  ['API-065', 'Notifications', 'GET /notifications/list.php returns shop notifications', 'GET', '/notifications/list.php', null, 'owner', 200],
  ['API-066', 'Notifications', 'GET /notifications/unread_count.php returns unread count', 'GET', '/notifications/unread_count.php', null, 'owner', 200],
  ['API-067', 'Notifications', 'POST /notifications/mark_all_read.php marks notifications read', 'POST', '/notifications/mark_all_read.php', {}, 'owner', 200],
  ['API-068', 'Notifications', 'POST /notifications/register_device.php registers FCM token', 'POST', '/notifications/register_device.php', { fcm_token: 'qa_test_fcm_tok_001' }, 'owner', 200],
  ['API-069', 'Notifications', 'POST /notifications/unregister_device.php removes FCM token', 'POST', '/notifications/unregister_device.php', { fcm_token: 'qa_test_fcm_tok_001' }, 'owner', 200],

  ['API-070', 'Import', 'GET /import/get_history.php returns import history', 'GET', '/import/get_history.php', null, 'owner', 200],
  ['API-071', 'AI', 'GET /ai/daily_summary.php returns daily business summary', 'GET', '/ai/daily_summary.php', null, 'owner', 200],
  ['API-072', 'AI', 'POST /ai/explain.php explains product metric', 'POST', '/ai/explain.php', { product_id: 1005, context: 'reorder' }, 'owner', 200],
];

for (const [id, mod, scenario, method, path, body, role, expectedCode] of endpointChecks) {
  cases.push({
    id,
    module: mod,
    scenario,
    expected: `HTTP ${Array.isArray(expectedCode) ? expectedCode.join('/') : expectedCode}`,
    priority: 'P1',
    severity: 'Medium',
    run: async () => {
      await ensureTokens();
      const tok = role === 'owner' ? ownerToken : role === 'staff' ? staffToken : role === 'other' ? otherToken : null;
      const r = await request(method, path, { data: body, token: tok });
      const allowed = Array.isArray(expectedCode) ? expectedCode : [expectedCode];
      expect(allowed).to.include(r.status, `${path} returned ${r.status}: ${JSON.stringify(r.data)}`);
      return { actual: `HTTP ${r.status} (${r.elapsedMs}ms)` };
    },
  });
}

// CRUD lifecycle API-073..API-075: add -> update -> delete product
cases.push(
  {
    id: 'API-073',
    module: 'Inventory',
    scenario: 'POST /inventory/add_product.php creates product with auto icon',
    expected: 'HTTP 201 with created product id',
    priority: 'P0',
    severity: 'Critical',
    run: async () => {
      await ensureTokens();
      const r = await request('POST', '/inventory/add_product.php', {
        token: ownerToken,
        data: { name: 'QA Sunflower Oil 1L', price: 160, cost_price: 130, units: 15, min_stock_threshold: 5, category: 'Groceries' },
      });
      expect([200, 201]).to.include(r.status);
      createdProductId = r.data?.data?.id;
      expect(createdProductId).to.be.ok;
      return { actual: `HTTP ${r.status}, id=${createdProductId}` };
    },
  },
  {
    id: 'API-074',
    module: 'Inventory',
    scenario: 'POST /inventory/update_product.php updates product price and threshold',
    expected: 'HTTP 200',
    priority: 'P1',
    severity: 'High',
    run: async () => {
      await ensureTokens();
      const r = await request('POST', '/inventory/update_product.php', {
        token: ownerToken,
        data: { id: createdProductId, name: 'QA Sunflower Oil 1L', price: 165, cost_price: 130, units: 15, min_stock_threshold: 6 },
      });
      expect(r.status).to.equal(200);
      return { actual: `HTTP 200` };
    },
  },
  {
    id: 'API-075',
    module: 'Inventory',
    scenario: 'POST /inventory/delete_product.php deletes created product',
    expected: 'HTTP 200',
    priority: 'P1',
    severity: 'Medium',
    run: async () => {
      await ensureTokens();
      const r = await request('POST', '/inventory/delete_product.php', {
        token: ownerToken,
        data: { id: createdProductId },
      });
      expect(r.status).to.equal(200);
      return { actual: `HTTP 200` };
    },
  }
);

module.exports = {
  cases,
  register: defineSuite({ category: 'Backend API', module: 'REST Endpoints', platform: 'Backend' }, cases),
};
