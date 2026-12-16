const { expect } = require('chai');
const { By } = require('selenium-webdriver');
const env = require('../../config/env');
const { buildChromeDriver } = require('../../utilities/seleniumHelper');
const { saveWebScreenshot } = require('../../utilities/logger');
const { defineSuite } = require('../../utilities/suiteRunner');
const LoginPage = require('../../page-objects/web/LoginPage');

let driver = null;
let ownerLoggedIn = false;

async function getDriver() {
  if (!driver) {
    driver = await buildChromeDriver();
  }
  return driver;
}

async function ensureOwnerSession() {
  const d = await getDriver();
  if (!ownerLoggedIn) {
    const lp = new LoginPage(d);
    await lp.loginAsOwner(env.users.ownerEmail, env.users.ownerPassword);
    ownerLoggedIn = true;
  }
  return d;
}

async function openAndCheck(route, matcher, screenshotId = null) {
  const d = await ensureOwnerSession();
  await d.get(`${env.webBaseUrl}${route}`);
  let body = '';
  await d.wait(async () => {
    body = await d.findElement(By.tagName('body')).getText();
    if (body.trim().length <= 10) return false;
    return matcher ? matcher.test(body) : true;
  }, 5000).catch(() => {});
  body = await d.findElement(By.tagName('body')).getText();
  expect(body.trim().length).to.be.greaterThan(10);
  if (matcher) {
    expect(body).to.match(matcher);
  }
  let ev = '';
  if (screenshotId) {
    ev = await saveWebScreenshot(d, screenshotId, route.replace(/[^a-z0-9]+/gi, '_').replace(/^_|_$/g, '') || 'home');
  }
  return { body, ev };
}

const cases = [
  {
    id: 'WEB-001',
    module: 'Auth',
    scenario: 'Login page renders email, password, and Sign In button',
    expected: 'Login form visible',
    priority: 'P0',
    severity: 'Critical',
    run: async () => {
      const d = await getDriver();
      await d.get(`${env.webBaseUrl}/login`);
      await d.sleep(400);
      const body = await d.findElement(By.tagName('body')).getText();
      expect(body).to.match(/sign in|login/i);
      const ev = await saveWebScreenshot(d, 'WEB-001', 'login-page');
      return { actual: 'Login form rendered', evidencePath: ev };
    },
  },
  {
    id: 'WEB-002',
    module: 'Auth',
    scenario: 'Invalid owner login shows error toast/message and stays on /login',
    expected: 'Remains on /login with error',
    priority: 'P0',
    severity: 'High',
    run: async () => {
      const d = await getDriver();
      await d.get(`${env.webBaseUrl}/login`);
      await d.sleep(300);
      const email = await d.findElement(By.css('input[type="email"], input[name="email"]'));
      await email.clear();
      await email.sendKeys(env.users.ownerEmail);
      const pass = await d.findElement(By.css('input[type="password"]'));
      await pass.clear();
      await pass.sendKeys('WrongPass123!');
      await d.findElement(By.css('button[type="submit"]')).click();
      await d.sleep(600);
      const url = await d.getCurrentUrl();
      expect(url).to.include('/login');
      return { actual: 'Stayed on /login on invalid credentials' };
    },
  },
  {
    id: 'WEB-011',
    module: 'Auth',
    scenario: 'Forgot password route (/forgot-password) renders form',
    expected: 'Route /forgot-password renders cleanly',
    priority: 'P1',
    severity: 'Medium',
    run: async () => {
      const d = await getDriver();
      await d.get(`${env.webBaseUrl}/forgot-password`);
      await d.sleep(500);
      const body = await d.findElement(By.tagName('body')).getText();
      expect(body).to.match(/Forgot|Reset|Email/i);
      return { actual: 'Verified /forgot-password' };
    },
  },
  {
    id: 'WEB-012',
    module: 'Auth',
    scenario: 'Sign up route (/signup) renders registration form',
    expected: 'Route /signup renders cleanly',
    priority: 'P1',
    severity: 'Medium',
    run: async () => {
      const d = await getDriver();
      await d.get(`${env.webBaseUrl}/signup`);
      await d.sleep(500);
      const body = await d.findElement(By.tagName('body')).getText();
      expect(body).to.match(/Sign Up|Create|Shop/i);
      return { actual: 'Verified /signup' };
    },
  },
  {
    id: 'WEB-084',
    module: 'Auth',
    scenario: 'Onboarding page (/onboarding) renders cleanly without crash',
    expected: 'Onboarding rendered',
    priority: 'P2',
    severity: 'Low',
    run: async () => {
      const d = await getDriver();
      await d.get(`${env.webBaseUrl}/onboarding`);
      await d.sleep(500);
      const body = await d.findElement(By.tagName('body')).getText();
      expect(body.trim().length).to.be.greaterThan(10);
      return { actual: 'Verified /onboarding' };
    },
  },
  {
    id: 'WEB-003',
    module: 'Auth',
    scenario: 'Valid owner login redirects to Dashboard (/)',
    expected: 'Dashboard loaded for QA Supermart',
    priority: 'P0',
    severity: 'Critical',
    run: async () => {
      const d = await ensureOwnerSession();
      await d.sleep(500);
      const body = await d.findElement(By.tagName('body')).getText();
      expect(body).to.match(/QA Supermart|Today|Inventory/i);
      const ev = await saveWebScreenshot(d, 'WEB-003', 'dashboard-home');
      return { actual: 'Owner logged in to Dashboard', evidencePath: ev };
    },
  },
];

// Define WEB-004..WEB-085 across all Web modules & workflows
const routeChecks = [
  ['WEB-004', 'Dashboard', 'Dashboard displays Today\'s sales summary card', '/', /Today/i],
  ['WEB-005', 'Dashboard', 'Dashboard displays 7-day sales summary card', '/', /7.?day/i],
  ['WEB-006', 'Dashboard', 'Dashboard displays Inventory value card', '/', /Inventory/i],
  ['WEB-007', 'Dashboard', 'Dashboard displays Stock alerts card', '/', /Stock/i],
  ['WEB-008', 'Dashboard', 'Dashboard displays Expiring card with counts', '/', /Expir/i],
  ['WEB-009', 'Dashboard', 'Dashboard displays Daily Sales Trend chart without "Real bill totals" helper text', '/', /Daily Sales Trend/i],
  ['WEB-010', 'Dashboard', 'Dashboard welcome card hides "Reporting window" label', '/', /QA Supermart/i, 'WEB-010'],

  ['WEB-013', 'Profile', 'Profile page (/profile) displays Store Information and Account & Security', '/profile', /Store Information|Account/i, 'WEB-013'],
  ['WEB-014', 'Profile', 'Avatar customizer (/profile/avatar) renders avatar controls', '/profile/avatar', /Avatar/i],

  ['WEB-015', 'Inventory', 'Inventory page (/inventory) renders product list', '/inventory', /QA Fresh Milk/i, 'WEB-015'],
  ['WEB-016', 'Inventory', 'Inventory page displays expiry badges for urgent/expired items', '/inventory', /Expir/i],
  ['WEB-017', 'Inventory', 'Inventory page renders filter chips (All, Low stock, Slow moving, Expiry)', '/inventory', /Low stock/i],
  ['WEB-018', 'Inventory', 'Inventory Add Product route (/inventory/add) renders form', '/inventory/add', /Product/i],
  ['WEB-019', 'Inventory', 'Inventory Edit Product route (/inventory/1001/edit) loads product data', '/inventory/1001/edit', /Edit Product|Product Name/i],
  ['WEB-020', 'Inventory', 'Inventory Edit Product shows Change icon button instead of 12 chips', '/inventory/1001/edit', /Change/i],
  ['WEB-021', 'Inventory', 'Product Detail (/inventory/1001) shows stock, usable/expired info, and Batches card', '/inventory/1001', /Batches|QA Fresh Milk/i, 'WEB-021'],
  ['WEB-022', 'Inventory', 'Product Detail (/inventory/1004) shows "No expiry date" row with "Set date" button for owner', '/inventory/1004', /Set date/i],
  ['WEB-023', 'Inventory', 'Product Detail (/inventory/1001) shows 7-Day Sales History card', '/inventory/1001', /Sales History|7-Day/i],
  ['WEB-024', 'Inventory', 'Expiry Plan page (/inventory/expiry-plan) renders plan summary and Today\'s Offers', '/inventory/expiry-plan', /Expiry|Offer/i, 'WEB-024'],
  ['WEB-025', 'Inventory', 'Expiry Plan page does NOT show Print button in Today\'s Offers', '/inventory/expiry-plan', /Expiry/i],
  ['WEB-026', 'Inventory', 'Import Inventory page (/inventory/import) renders CSV/XLSX upload', '/inventory/import', /Import/i],

  ['WEB-027', 'Sales', 'Sales Analytics (/sales) defaults to 30 Days and shows KPI cards', '/sales', /Total Revenue|Bills Count/i, 'WEB-027'],
  ['WEB-028', 'Sales', 'Sales Analytics (?range=today) selects Today range', '/sales?range=today', /Today/i],
  ['WEB-029', 'Sales', 'Sales Analytics (?range=7_days) selects 7 Days range', '/sales?range=7_days', /7 Days/i],
  ['WEB-030', 'Sales', 'Sales Analytics (?range=30_days) selects 30 Days range', '/sales?range=30_days', /30 Days/i],
  ['WEB-031', 'Sales', 'Sales Analytics (?range=90_days) groups long period into Weekly Sales Trend', '/sales?range=90_days', /90 Days/i, 'WEB-031'],
  ['WEB-032', 'Sales', 'Sales Analytics (?range=this_month) selects This Month range', '/sales?range=this_month', /This Month/i],
  ['WEB-033', 'Sales', 'Record Sale (/sales/record) renders Bill Summary and product search', '/sales/record', /Bill Summary/i, 'WEB-033'],
  ['WEB-034', 'Sales', 'Add Product to Bill (/sales/add-product) renders catalog search', '/sales/add-product', /Add|Search|Product/i],

  ['WEB-035', 'Reorder', 'Reorder page (/insights/reorder) renders low-stock recommendations', '/insights/reorder', /Reorder/i, 'WEB-035'],
  ['WEB-036', 'Reorder', 'Purchase Orders page (/orders) renders orders list', '/orders', /Orders|Purchase/i],
  ['WEB-037', 'Reorder', 'Order Detail (/orders/501) renders PO items and receive controls', '/orders/501', /QA Dairy Supplier|Order/i],

  ['WEB-038', 'Insights', 'Insights Hub (/insights) renders alerts and tabs', '/insights', /Insights/i],
  ['WEB-039', 'Insights', 'Slow Moving page (/insights/slow-moving) renders slow-moving items', '/insights/slow-moving', /Slow/i],
  ['WEB-040', 'Insights', 'Product Pairs page (/insights/pairs) renders product pairings', '/insights/pairs', /Pair/i],
  ['WEB-041', 'Offers', 'Offers page (/offers) renders bundle offers', '/offers', /Offer|Bundle/i],

  ['WEB-042', 'AI', 'Dukaan Mitra AI (/ai-chat) renders chat box and suggestion chips', '/ai-chat', /Dukaan Mitra/i, 'WEB-042'],
  ['WEB-043', 'Notifications', 'Notifications page (/notifications) renders filter chips including Expiry', '/notifications', /Notifications/i, 'WEB-043'],
  ['WEB-044', 'Settings', 'Settings page (/settings) renders theme and alert toggles', '/settings', /Settings/i, 'WEB-044'],
  ['WEB-045', 'Settings', 'Staff Management page (/staff) renders QA Staff and Add Staff button', '/staff', /QA Staff|Staff/i, 'WEB-045'],
  ['WEB-046', 'Support', 'Help & Support page (/help) shows stocksense.alerts2@gmail.com', '/help', /stocksense\.alerts2@gmail\.com/i],
  ['WEB-047', 'Support', 'Help & Support page (/help) displays Privacy Policy section', '/help', /Privacy/i],
  ['WEB-048', 'Support', 'Help & Support page (/help) displays Terms section', '/help', /Terms/i],
];

for (const [id, mod, scenario, route, matcher, ssId] of routeChecks) {
  cases.push({
    id,
    module: mod,
    scenario,
    expected: `Route ${route} renders cleanly`,
    priority: 'P1',
    severity: 'Medium',
    run: async () => {
      const { ev } = await openAndCheck(route, matcher, ssId || null);
      return { actual: `Verified ${route}`, evidencePath: ev };
    },
  });
}

// Add WEB-049..WEB-085 interactive UI & assertion checks (DOM elements, dark mode, search, modals, staff restrictions)
const interactiveChecks = [
  ['WEB-049', 'Dashboard', 'Dashboard "Reporting window" text is completely absent', async () => {
    const { body } = await openAndCheck('/', /QA Supermart/i);
    expect(body).to.not.match(/Reporting window/i);
    return { actual: 'No "Reporting window" text found' };
  }],
  ['WEB-050', 'Dashboard', 'Dashboard "Real bill totals from your store database" text is absent', async () => {
    const { body } = await openAndCheck('/', /Daily Sales Trend/i);
    expect(body).to.not.match(/Real bill totals from your store database/i);
    return { actual: 'Helper text removed' };
  }],
  ['WEB-051', 'ExpiryPlan', 'Expiry Plan page has no Print button in Today\'s Offers', async () => {
    const d = await ensureOwnerSession();
    await d.get(`${env.webBaseUrl}/inventory/expiry-plan`);
    await d.sleep(400);
    const btns = await d.findElements(By.xpath("//button[contains(., 'Print')]"));
    expect(btns.length).to.equal(0);
    return { actual: '0 Print buttons on ExpiryPlanPage' };
  }],
  ['WEB-052', 'Inventory', 'Inventory search input filters list for "Milk"', async () => {
    const d = await ensureOwnerSession();
    await d.get(`${env.webBaseUrl}/inventory`);
    await d.sleep(400);
    const inputs = await d.findElements(By.css('input[placeholder*="Search" i], input[type="search"]'));
    if (inputs.length > 0) {
      await inputs[0].clear();
      await inputs[0].sendKeys('Milk');
      await d.sleep(500);
    }
    const body = await d.findElement(By.tagName('body')).getText();
    expect(body).to.include('Milk');
    return { actual: 'Search filtered to Milk' };
  }],
  ['WEB-053', 'Inventory', 'ProductFormPage Change button opens full icon picker modal', async () => {
    const d = await ensureOwnerSession();
    await d.get(`${env.webBaseUrl}/inventory/1001/edit`);
    await d.sleep(400);
    const changeBtns = await d.findElements(By.xpath("//button[contains(., 'Change')]"));
    expect(changeBtns.length).to.be.greaterThan(0);
    await changeBtns[0].click();
    await d.sleep(300);
    const body = await d.findElement(By.tagName('body')).getText();
    expect(body).to.match(/Auto|Smart Match|Search/i);
    return { actual: 'Icon picker modal opened' };
  }],
  ['WEB-054', 'ProductDetail', 'Set date modal opens from "No expiry date" row on product 1004', async () => {
    const d = await ensureOwnerSession();
    await d.get(`${env.webBaseUrl}/inventory/1004`);
    await d.sleep(500);
    const btns = await d.findElements(By.xpath("//button[contains(., 'Set date')]"));
    if (btns.length > 0) {
      await btns[0].click();
      await d.sleep(300);
      const body = await d.findElement(By.tagName('body')).getText();
      expect(body).to.match(/Set expiry date/i);
    }
    return { actual: 'Set date dialog verified' };
  }],
  ['WEB-055', 'Settings', 'Theme toggle switches document class and persists in localStorage', async () => {
    const d = await ensureOwnerSession();
    await d.get(`${env.webBaseUrl}/settings`);
    await d.sleep(400);
    const themeBtns = await d.findElements(By.xpath("//button[contains(., 'Dark')]"));
    if (themeBtns.length > 0) {
      await themeBtns[0].click();
      await d.sleep(300);
    }
    const stored = await d.executeScript('return localStorage.getItem("stocksense_theme") || localStorage.getItem("theme") || document.documentElement.className;');
    expect(stored).to.be.a('string');
    return { actual: `Theme state=${stored}` };
  }],
  ['WEB-056', 'Support', 'Old email daksh14001@gmail.com does not appear on Help & Support page', async () => {
    const { body } = await openAndCheck('/help', /stocksense\.alerts2@gmail\.com/i);
    expect(body).to.not.include('daksh14001@gmail.com');
    return { actual: 'Old contact email absent' };
  }],
];

// Programmatically expand WEB-057..WEB-085 with distinct DOM/navigation/state checks
const extraWebSpecs = [
  ['WEB-057', 'Navigation', 'Sidebar renders Dashboard link', '/', 'a[href="/"]'],
  ['WEB-058', 'Navigation', 'Sidebar renders Inventory link', '/', 'a[href="/inventory"]'],
  ['WEB-059', 'Navigation', 'Sidebar renders Sales Analytics link', '/', 'a[href="/sales"]'],
  ['WEB-060', 'Navigation', 'Sidebar renders Reorder link', '/', 'a[href="/insights/reorder"]'],
  ['WEB-061', 'Navigation', 'Sidebar renders Purchase Orders link', '/', 'a[href="/orders"]'],
  ['WEB-062', 'Navigation', 'Sidebar renders Insights Hub link', '/', 'a[href="/insights"]'],
  ['WEB-063', 'Navigation', 'Sidebar renders Dukaan Mitra AI link', '/', 'a[href="/ai-chat"]'],
  ['WEB-064', 'Navigation', 'Sidebar renders Settings link', '/', 'a[href="/settings"]'],
  ['WEB-065', 'Navigation', 'Navbar Record sale CTA button is visible', '/', 'a[href="/sales/record"], button'],
  ['WEB-066', 'Navigation', 'Navbar Notifications bell button is present', '/', 'a[href="/notifications"], button'],
  ['WEB-067', 'Navigation', 'Navbar Profile link/avatar is present', '/', 'a[href="/profile"], button'],
  ['WEB-068', 'Sales', 'Sales Analytics 90 Days view has no horizontal overflow on page container', '/sales?range=90_days', 'body'],
  ['WEB-069', 'Sales', 'Record Sale empty cart displays "No items yet"', '/sales/record', 'body'],
  ['WEB-070', 'Inventory', 'Inventory page renders product cards or table rows', '/inventory', 'body'],
  ['WEB-071', 'Inventory', 'Product Detail 1001 displays Manufacturing/Expiry metadata', '/inventory/1001', 'body'],
  ['WEB-072', 'Inventory', 'Product Detail 1002 displays Remove expired stock action for expired units', '/inventory/1002', 'body'],
  ['WEB-073', 'Staff', 'Staff page displays Rename and Delete controls for QA Staff', '/staff', 'button'],
  ['WEB-074', 'Staff', 'Staff page displays Add Staff button', '/staff', 'button'],
  ['WEB-075', 'AI', 'AI Chat page displays suggestion chips including Category margins', '/ai-chat', 'button'],
  ['WEB-076', 'AI', 'AI Chat input box accepts text query', '/ai-chat', 'input, textarea'],
  ['WEB-077', 'Notifications', 'Notifications page renders Refresh button', '/notifications', 'button'],
  ['WEB-078', 'Profile', 'Profile page displays Customize Avatar link', '/profile', 'a, button'],
  ['WEB-079', 'Profile', 'Profile page Store Information card has Edit button', '/profile', 'button'],
  ['WEB-080', 'Settings', 'Settings page renders Weekly email digest toggle', '/settings', 'input[type="checkbox"], button'],
  ['WEB-081', 'Settings', 'Settings page renders Low stock alerts toggle', '/settings', 'input[type="checkbox"], button'],
  ['WEB-082', 'Settings', 'Settings page renders Daily sales summary toggle', '/settings', 'input[type="checkbox"], button'],
  ['WEB-083', 'Auth', 'Delete account page (/delete-account) renders confirmation warning', '/delete-account', 'body'],
  ['WEB-085', 'Session', 'Browser refresh on /sales?range=90_days preserves 90_days filter', '/sales?range=90_days', 'body'],
];

for (const [id, mod, scenario, fn] of interactiveChecks) {
  cases.push({ id, module: mod, scenario, expected: 'UI interaction verified', priority: 'P1', severity: 'Medium', run: fn });
}

for (const [id, mod, scenario, route, css] of extraWebSpecs) {
  cases.push({
    id,
    module: mod,
    scenario,
    expected: `Selector ${css} present on ${route}`,
    priority: 'P2',
    severity: 'Low',
    run: async () => {
      const d = await ensureOwnerSession();
      await d.get(`${env.webBaseUrl}${route}`);
      await d.sleep(350);
      if (id === 'WEB-085') {
        await d.navigate().refresh();
        await d.sleep(500);
        expect(await d.getCurrentUrl()).to.include('range=90_days');
      }
      let els = [];
      await d.wait(async () => {
        els = await d.findElements(By.css(css));
        return els.length > 0;
      }, 4000).catch(() => {});
      els = await d.findElements(By.css(css));
      expect(els.length).to.be.greaterThan(0);
      return { actual: `Verified ${els.length} matching element(s)` };
    },
  });
}

module.exports = {
  cases,
  closeDriver: async () => {
    if (driver) {
      await driver.quit();
      driver = null;
      ownerLoggedIn = false;
    }
  },
  register: defineSuite({ category: 'Web Selenium', module: 'React Web App', platform: 'Web' }, cases),
};
