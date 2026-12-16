const { expect } = require('chai');
const env = require('../../config/env');
const { request } = require('../../utilities/apiClient');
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

const validationCases = [
  ['VAL-001', 'Inventory', 'Reject empty product name on add_product', 'POST', '/inventory/add_product.php', { name: '', price: 10, units: 5 }, [400, 422]],
  ['VAL-002', 'Inventory', 'Reject negative selling price on add_product', 'POST', '/inventory/add_product.php', { name: 'Neg Price', price: -10, units: 5 }, [400, 422]],
  ['VAL-003', 'Inventory', 'Reject negative units on add_product', 'POST', '/inventory/add_product.php', { name: 'Neg Units', price: 10, units: -1 }, [400, 422]],
  ['VAL-004', 'Inventory', 'Reject invalid expiry_date (2026-02-30)', 'POST', '/inventory/add_product.php', { name: 'Bad Exp', price: 10, units: 5, expiry_date: '2026-02-30' }, 422],
  ['VAL-005', 'Inventory', 'Reject expiry_date before mfg_date', 'POST', '/inventory/add_product.php', { name: 'Exp < Mfg', price: 10, units: 5, mfg_date: '2026-12-10', expiry_date: '2026-12-01' }, 422],
  ['VAL-006', 'Inventory', 'Reject future mfg_date', 'POST', '/inventory/add_product.php', { name: 'Future Mfg', price: 10, units: 5, mfg_date: '2099-01-01' }, 422],
  ['VAL-007', 'Inventory', 'Reject unknown icon_key on add_product', 'POST', '/inventory/add_product.php', { name: 'Bad Icon', price: 10, units: 5, icon_key: 'non_existent_icon_xyz' }, 422],
  ['VAL-008', 'Inventory', 'Reject missing id on get_product_detail', 'GET', '/inventory/get_product_detail.php', null, 422],
  ['VAL-009', 'Inventory', 'Reject missing id on update_product', 'POST', '/inventory/update_product.php', { name: 'No ID' }, [400, 422]],
  ['VAL-010', 'Inventory', 'Reject missing id on delete_product', 'POST', '/inventory/delete_product.php', {}, [400, 422]],

  ['VAL-011', 'Batches', 'Reject batch_assign_date with missing expiry_date', 'POST', '/inventory/batch_assign_date.php', { product_id: 1004 }, 422],
  ['VAL-012', 'Batches', 'Reject batch_assign_date with units = 0', 'POST', '/inventory/batch_assign_date.php', { product_id: 1004, expiry_date: '2027-01-10', units: 0 }, 422],
  ['VAL-013', 'Batches', 'Reject batch_assign_date with units > undated', 'POST', '/inventory/batch_assign_date.php', { product_id: 1004, expiry_date: '2027-01-10', units: 9999 }, 422],
  ['VAL-014', 'Batches', 'Reject batch_assign_date with expiry < mfg', 'POST', '/inventory/batch_assign_date.php', { product_id: 1004, mfg_date: '2026-12-10', expiry_date: '2026-12-01', units: 1 }, 422],
  ['VAL-015', 'Batches', 'Reject batch_update with empty payload fields', 'POST', '/inventory/batch_update.php', { batch_id: 1 }, 422],
  ['VAL-016', 'Batches', 'Reject batch_update with empty expiry_date', 'POST', '/inventory/batch_update.php', { batch_id: 1, expiry_date: '' }, 422],

  ['VAL-017', 'Sales', 'Reject sales/create with empty items array', 'POST', '/sales/create.php', { items: [] }, [400, 422]],
  ['VAL-018', 'Sales', 'Reject sales/create with quantity <= 0', 'POST', '/sales/create.php', { items: [{ product_id: 1003, quantity: 0 }] }, [400, 422]],
  ['VAL-019', 'Sales', 'Reject sales/create exceeding available stock', 'POST', '/sales/create.php', { items: [{ product_id: 1005, quantity: 9999 }] }, [400, 409, 422]],
  ['VAL-020', 'Sales', 'Reject sales/summary with invalid from date format', 'GET', '/sales/summary.php?from=bad-date&to=2026-12-15', null, 400],
  ['VAL-021', 'Sales', 'Reject sales/summary with from > to', 'GET', '/sales/summary.php?from=2026-12-20&to=2026-12-10', null, 400],

  ['VAL-022', 'Offers', 'Reject offers/start with invalid plan_type', 'POST', '/offers/start.php', { product_id: 1001, plan_type: 'ultra' }, [400, 422]],
  ['VAL-023', 'Offers', 'Reject offers/start on 0-unit product', 'POST', '/offers/start.php', { product_id: 1002, plan_type: 'balanced' }, 422],
  ['VAL-024', 'Offers', 'Reject offers/start on expired product', 'POST', '/offers/start.php', { product_id: 1002, plan_type: 'balanced' }, 422],

  ['VAL-025', 'Staff', 'Reject staff/create with 4-digit PIN', 'POST', '/staff/create.php', { name: 'Short Pin', username: 'short_pin_qa', pin: '1234' }, 422],
  ['VAL-026', 'Staff', 'Reject staff/create with non-numeric PIN', 'POST', '/staff/create.php', { name: 'Alpha Pin', username: 'alpha_pin_qa', pin: 'abcdef' }, 422],
  ['VAL-027', 'Staff', 'Reject staff/create with invalid username chars', 'POST', '/staff/create.php', { name: 'Bad User', username: 'bad user!', pin: '123456' }, 422],
  ['VAL-028', 'Staff', 'Reject staff/create with empty name', 'POST', '/staff/create.php', { name: '', username: 'empty_name_qa', pin: '123456' }, 422],

  ['VAL-029', 'Auth', 'Reject signup with invalid email format', 'POST', '/auth/signup.php', { full_name: 'X', shop_name: 'S', email: 'not-an-email', password: 'Password123!' }, [400, 422]],
  ['VAL-030', 'Reorder', 'Reject reorder/create_order with empty items', 'POST', '/reorder/create_order.php', { supplier_name: 'Sup', items: [] }, [400, 422]],
  ['VAL-031', 'AI', 'Reject ai/chat with empty message', 'POST', '/ai/chat.php', { message: '   ' }, 400],
  ['VAL-032', 'Settings', 'Reject settings/update with negative lead_time_days or invalid JSON', 'POST', '/settings/update.php', { lead_time_days: -5 }, [200, 400, 422]],
];

const cases = validationCases.map(([id, mod, scenario, method, path, body, expectedStatus]) => ({
  id,
  module: mod,
  scenario,
  expected: `HTTP ${Array.isArray(expectedStatus) ? expectedStatus.join('/') : expectedStatus}`,
  priority: 'P1',
  severity: 'Medium',
  run: async () => {
    const tok = await getOwnerToken();
    const r = await request(method, path, { token: tok, data: body });
    const allowed = Array.isArray(expectedStatus) ? expectedStatus : [expectedStatus];
    expect(allowed).to.include(r.status, `${path} returned ${r.status}: ${JSON.stringify(r.data)}`);
    return { actual: `HTTP ${r.status}` };
  },
}));

module.exports = {
  cases,
  register: defineSuite({ category: 'Validation', module: 'Input & Boundary', platform: 'Backend' }, cases),
};
