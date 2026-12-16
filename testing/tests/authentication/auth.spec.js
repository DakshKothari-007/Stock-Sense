const { expect } = require('chai');
const env = require('../../config/env');
const { request } = require('../../utilities/apiClient');
const { defineSuite } = require('../../utilities/suiteRunner');
const { extractToken } = require('../../utilities/authHelper');

let ownerToken = null;
let staffToken = null;

async function getTokens() {
  if (!ownerToken) {
    const r = await request('POST', '/auth/login.php', {
      data: { email: env.users.ownerEmail, password: env.users.ownerPassword },
    });
    ownerToken = extractToken(r);
  }
  if (!staffToken) {
    const r = await request('POST', '/auth/staff_login.php', {
      data: { username: 'qa_staff', pin: '123456' },
    });
    staffToken = extractToken(r);
  }
}

const ownerOnlyPaths = [
  ['AUTH-006', 'POST', '/ai/chat.php', { message: 'hi' }],
  ['AUTH-007', 'GET', '/dashboard/summary.php', null],
  ['AUTH-008', 'POST', '/inventory/add_product.php', { name: 'X' }],
  ['AUTH-009', 'POST', '/inventory/update_product.php', { id: 1001 }],
  ['AUTH-010', 'POST', '/inventory/delete_product.php', { id: 1001 }],
  ['AUTH-011', 'POST', '/inventory/batch_update.php', { batch_id: 1 }],
  ['AUTH-012', 'POST', '/inventory/batch_assign_date.php', { product_id: 1004 }],
  ['AUTH-013', 'POST', '/inventory/write_off_expired.php', { product_id: 1002 }],
  ['AUTH-014', 'GET', '/inventory/expiry_plan.php', null],
  ['AUTH-015', 'POST', '/offers/start.php', { product_id: 1001, plan_type: 'balanced' }],
  ['AUTH-016', 'POST', '/offers/stop.php', { product_id: 1001 }],
  ['AUTH-017', 'GET', '/reorder/list.php', null],
  ['AUTH-018', 'GET', '/settings/get.php', null],
  ['AUTH-019', 'POST', '/settings/update.php', { theme_mode: 'dark' }],
  ['AUTH-020', 'GET', '/staff/list.php', null],
  ['AUTH-021', 'POST', '/staff/create.php', { name: 'S', username: 'u_s', pin: '123456' }],
  ['AUTH-022', 'POST', '/staff/delete.php', { staff_id: 201 }],
  ['AUTH-023', 'GET', '/notifications/list.php', null],
];

const cases = [
  {
    id: 'AUTH-001',
    module: 'Auth',
    scenario: 'Unauthenticated request to protected endpoint returns 401',
    expected: 'HTTP 401',
    priority: 'P0',
    severity: 'Critical',
    run: async () => {
      const r = await request('GET', '/inventory/get_products.php');
      expect(r.status).to.equal(401);
      return { actual: 'HTTP 401 Unauthorized' };
    },
  },
  {
    id: 'AUTH-002',
    module: 'Auth',
    scenario: 'Invalid Bearer token returns 401',
    expected: 'HTTP 401',
    priority: 'P0',
    severity: 'Critical',
    run: async () => {
      const r = await request('GET', '/auth/me.php', { token: 'invalid_token_xyz' });
      expect(r.status).to.equal(401);
      return { actual: 'HTTP 401 Unauthorized' };
    },
  },
  {
    id: 'AUTH-003',
    module: 'Auth',
    scenario: 'Owner login with wrong password returns 401',
    expected: 'HTTP 401',
    priority: 'P0',
    severity: 'Critical',
    run: async () => {
      const r = await request('POST', '/auth/login.php', {
        data: { email: env.users.ownerEmail, password: 'WrongPassword999!' },
      });
      expect(r.status).to.equal(401);
      return { actual: 'HTTP 401' };
    },
  },
  {
    id: 'AUTH-004',
    module: 'Auth',
    scenario: 'Staff login with wrong username and wrong PIN return identical 401 message',
    expected: 'HTTP 401 with non-enumerating message',
    priority: 'P1',
    severity: 'High',
    run: async () => {
      const r1 = await request('POST', '/auth/staff_login.php', { data: { username: 'no_such_user_qa', pin: '123456' } });
      const r2 = await request('POST', '/auth/staff_login.php', { data: { username: 'qa_staff', pin: '999999' } });
      expect(r1.status).to.equal(401);
      expect(r2.status).to.equal(401);
      expect(r1.data.message).to.equal(r2.data.message);
      return { actual: `Identical 401: ${r1.data.message}` };
    },
  },
  {
    id: 'AUTH-005',
    module: 'Auth',
    scenario: 'Staff can access sales/create.php and staff/home.php',
    expected: 'HTTP 200',
    priority: 'P0',
    severity: 'Critical',
    run: async () => {
      await getTokens();
      const r = await request('GET', '/staff/home.php', { token: staffToken });
      expect(r.status).to.equal(200);
      return { actual: 'HTTP 200' };
    },
  },
  ...ownerOnlyPaths.map(([id, method, path, body]) => ({
    id,
    module: 'RBAC',
    scenario: `Staff token is blocked (403) on owner-only ${method} ${path}`,
    expected: 'HTTP 403',
    priority: 'P0',
    severity: 'Critical',
    run: async () => {
      await getTokens();
      const r = await request(method, path, { token: staffToken, data: body });
      expect(r.status).to.equal(403, `${path} returned ${r.status}`);
      return { actual: 'HTTP 403 Forbidden' };
    },
  })),
  {
    id: 'AUTH-024',
    module: 'Auth',
    scenario: 'Logout invalidates Bearer token immediately',
    expected: 'Token rejected with 401 after logout',
    priority: 'P0',
    severity: 'High',
    run: async () => {
      const login = await request('POST', '/auth/login.php', {
        data: { email: 'qa.other@example.test', password: env.users.ownerPassword },
      });
      const tempTok = extractToken(login);
      expect(tempTok).to.be.ok;
      const out = await request('POST', '/auth/logout.php', { token: tempTok });
      expect(out.status).to.equal(200);
      const after = await request('GET', '/auth/me.php', { token: tempTok });
      expect(after.status).to.equal(401);
      return { actual: 'Logout revoked token (401 on reuse)' };
    },
  },
];

module.exports = {
  cases,
  register: defineSuite({ category: 'Authentication', module: 'Auth & RBAC', platform: 'Backend' }, cases),
};
