const { expect } = require('chai');
const fs = require('fs');
const path = require('path');
const { By } = require('selenium-webdriver');
const env = require('../../config/env');
const { buildChromeDriver } = require('../../utilities/seleniumHelper');
const { defineSuite } = require('../../utilities/suiteRunner');
const LoginPage = require('../../page-objects/web/LoginPage');

const axeSource = fs.readFileSync(require.resolve('axe-core'), 'utf8');

let driver = null;
let loggedIn = false;

async function getDriver(needAuth = true) {
  if (!driver) {
    driver = await buildChromeDriver();
  }
  if (needAuth && !loggedIn) {
    const lp = new LoginPage(driver);
    await lp.loginAsOwner(env.users.ownerEmail, env.users.ownerPassword);
    loggedIn = true;
  }
  return driver;
}

const axeRoutes = [
  ['ACC-001', '/login', false, 'Login page has 0 critical axe-core violations'],
  ['ACC-002', '/', true, 'Dashboard page has 0 critical axe-core violations'],
  ['ACC-003', '/inventory', true, 'Inventory page has 0 critical axe-core violations'],
  ['ACC-004', '/inventory/1001', true, 'Product Detail page has 0 critical axe-core violations'],
  ['ACC-005', '/sales', true, 'Sales Analytics page has 0 critical axe-core violations'],
  ['ACC-006', '/sales/record', true, 'Record Sale page has 0 critical axe-core violations'],
  ['ACC-007', '/ai-chat', true, 'AI Chat page has 0 critical axe-core violations'],
  ['ACC-008', '/settings', true, 'Settings page has 0 critical axe-core violations'],
  ['ACC-009', '/staff', true, 'Staff Management page has 0 critical axe-core violations'],
  ['ACC-010', '/notifications', true, 'Notifications page has 0 critical axe-core violations'],
];

const responsiveChecks = [
  ['ACC-011', '/', 1366, 768, 'Dashboard fits 1366px laptop viewport with no horizontal overflow'],
  ['ACC-012', '/', 1920, 1080, 'Dashboard fits 1920px desktop viewport with no horizontal overflow'],
  ['ACC-013', '/', 768, 1024, 'Dashboard fits 768px tablet viewport with no horizontal overflow'],
  ['ACC-014', '/', 360, 780, 'Dashboard fits 360px phone viewport with no horizontal overflow'],
  ['ACC-015', '/inventory', 360, 780, 'Inventory fits 360px phone viewport with no horizontal overflow'],
  ['ACC-016', '/sales?range=90_days', 390, 844, 'Sales Analytics (90 Days) fits 390px phone viewport with no horizontal overflow'],
];

const cases = [
  ...axeRoutes.map(([id, route, needAuth, scenario]) => ({
    id,
    module: 'Accessibility',
    scenario,
    expected: '0 critical axe-core violations',
    priority: 'P1',
    severity: 'Medium',
    run: async () => {
      const d = await getDriver(needAuth);
      await d.manage().window().setRect({ width: 1366, height: 900 });
      await d.get(`${env.webBaseUrl}${route}`);
      await d.sleep(450);
      await d.executeScript(axeSource);
      const results = await d.executeAsyncScript('const cb = arguments[arguments.length - 1]; axe.run().then(r => cb({ violations: r.violations }));');
      const critical = (results.violations || []).filter((v) => v.impact === 'critical');
      expect(critical.length, JSON.stringify(critical.map((c) => c.id))).to.equal(0);
      return { actual: `0 critical violations (${(results.violations || []).length} total non-critical)` };
    },
  })),
  ...responsiveChecks.map(([id, route, w, h, scenario]) => ({
    id,
    module: 'Responsive',
    scenario,
    expected: `scrollWidth <= clientWidth at ${w}x${h}`,
    priority: 'P1',
    severity: 'Medium',
    run: async () => {
      const d = await getDriver(true);
      await d.manage().window().setRect({ width: w, height: h });
      await d.get(`${env.webBaseUrl}${route}`);
      await d.sleep(450);
      const dims = await d.executeScript('return { sw: document.documentElement.scrollWidth, cw: document.documentElement.clientWidth };');
      expect(dims.sw).to.be.at.most(dims.cw + 2);
      return { actual: `scrollWidth=${dims.sw} <= clientWidth=${dims.cw} at ${w}x${h}` };
    },
  })),
];

module.exports = {
  cases,
  closeDriver: async () => {
    if (driver) {
      await driver.quit();
      driver = null;
      loggedIn = false;
    }
  },
  register: defineSuite({ category: 'Accessibility', module: 'WCAG & Responsive', platform: 'Web' }, cases),
};
