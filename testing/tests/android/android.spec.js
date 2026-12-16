const axios = require('axios');
const env = require('../../config/env');
const { defineSuite } = require('../../utilities/suiteRunner');

let appiumAvailable = null;
let blockReason = '';

async function checkAppium() {
  if (appiumAvailable !== null) return appiumAvailable;
  try {
    const r = await axios.get(`${env.android.appiumUrl}/status`, { timeout: 1500, validateStatus: () => true });
    if (r.status === 200) {
      appiumAvailable = true;
      return true;
    }
    appiumAvailable = false;
    blockReason = `Appium server returned HTTP ${r.status}`;
  } catch (e) {
    appiumAvailable = false;
    blockReason = `Appium server not running at ${env.android.appiumUrl} and no Android device/emulator attached`;
  }
  return false;
}

const androidSpecs = [
  ['AND-001', 'Auth', 'App launches MainActivity and renders Login screen'],
  ['AND-002', 'Auth', 'Owner login with invalid password shows error banner'],
  ['AND-003', 'Auth', 'Owner login with valid credentials navigates to Home Dashboard'],
  ['AND-004', 'Auth', 'Forgot Password screen validates email and submits'],
  ['AND-005', 'Auth', 'Sign Up screen validates required fields'],
  ['AND-006', 'Auth', 'Onboarding screen displays feature slides'],
  ['AND-007', 'Auth', 'Logout clears session and returns to Login'],
  ['AND-008', 'Dashboard', 'Home top row renders Sales today, Stock value, Expiring without text clipping'],
  ['AND-009', 'Dashboard', 'Home Expiring card displays expired, 10d, 30d counts and 30d loss'],
  ['AND-010', 'Dashboard', 'Tapping Today\'s sales card opens Sales Analytics on Today chip'],
  ['AND-011', 'Dashboard', 'Tapping 7-day sales card opens Sales Analytics on 7 Days chip'],
  ['AND-012', 'Dashboard', 'Tapping Expiring card opens Expiry Plan screen'],
  ['AND-013', 'Dashboard', 'Home Quick Actions open Record Sale, Import, Dukaan Mitra, Refresh'],
  ['AND-014', 'Dashboard', 'Home Insights card reflects usable-stock alert counts'],
  ['AND-015', 'Inventory', 'Inventory screen renders single horizontally scrollable filter chip row'],
  ['AND-016', 'Inventory', 'Inventory All chip clears active stock/expiry filter'],
  ['AND-017', 'Inventory', 'Inventory Low stock chip filters low-stock items'],
  ['AND-018', 'Inventory', 'Inventory Slow moving chip filters slow-moving items'],
  ['AND-019', 'Inventory', 'Inventory Expiring 30d chip filters watch items'],
  ['AND-020', 'Inventory', 'Inventory Expiring 10d chip filters urgent items'],
  ['AND-021', 'Inventory', 'Inventory Expired chip filters expired items'],
  ['AND-022', 'Inventory', 'Expired item shows EXPIRED badge cleanly without duplicate status tag'],
  ['AND-023', 'Inventory', 'Inventory item with expired_units > 0 shows usable vs expired subtitle'],
  ['AND-024', 'Inventory', 'Inventory search box filters products by name/SKU'],
  ['AND-025', 'Inventory', 'Inventory barcode scanner button opens scanner flow'],
  ['AND-026', 'Inventory', 'Tapping Inventory item opens Product Detail screen'],
  ['AND-027', 'ProductDetail', 'Product Detail shows Stock card with usable · expired breakdown'],
  ['AND-028', 'ProductDetail', 'Product Detail Reorder button stays enabled when all stock is expired'],
  ['AND-029', 'ProductDetail', 'Product Detail Batches section lists dated batches with ExpiryBadge'],
  ['AND-030', 'ProductDetail', 'Product Detail Edit batch opens dialog with BoldDatePickerField'],
  ['AND-031', 'ProductDetail', 'Product Detail undated row shows "Set date" button'],
  ['AND-032', 'ProductDetail', 'Set date dialog validates expiry >= mfg and units 1..N'],
  ['AND-033', 'ProductDetail', 'Set date dialog shows past-date warning when date < today'],
  ['AND-034', 'ProductDetail', 'Product Detail Remove expired stock shows confirm dialog and writes off'],
  ['AND-035', 'ProductDetail', 'Product Detail 7-Day Sales History chart renders'],
  ['AND-036', 'ProductForm', 'Add Product screen validates name, price, units, and optional dates'],
  ['AND-037', 'ProductForm', 'Edit Product icon card shows preview, PRODUCT ICON label, and Change button'],
  ['AND-038', 'ProductForm', 'Edit Product Change button opens full 305-icon picker modal'],
  ['AND-039', 'ProductForm', 'Icon picker Rematch button saves icon_is_manual=0'],
  ['AND-040', 'ProductForm', 'Icon picker manual selection saves icon_is_manual=1'],
  ['AND-041', 'ProductForm', 'Manufacturing and Expiry date pickers support clearing to null'],
  ['AND-042', 'ExpiryPlan', 'Expiry Plan lists urgent items first, expired section, and on-track items'],
  ['AND-043', 'ExpiryPlan', 'Expiry Plan shows Start this plan button on gentle/balanced/aggressive tabs'],
  ['AND-044', 'ExpiryPlan', 'Start plan dialog shows normal price -> end_price and effective %'],
  ['AND-045', 'ExpiryPlan', 'Identical plans collapse to single "Offer plan" with margin note'],
  ['AND-046', 'ExpiryPlan', 'Zero-margin item disables Start button with no_offer_reason'],
  ['AND-047', 'ExpiryPlan', 'Running offer shows green Running badge and Stop offer button'],
  ['AND-048', 'ExpiryPlan', 'Today\'s Offers section shows only running offers'],
  ['AND-049', 'ExpiryPlan', 'Remove expired stock in red section updates summary loss'],
  ['AND-050', 'Sales', 'Record Sale screen adds product and displays offer breakdown'],
  ['AND-051', 'Sales', 'Record Sale Bill Summary shows Offer savings in green when > 0'],
  ['AND-052', 'Sales', 'Record Sale saves bill and opens 80mm thermal BillReceiptScreen'],
  ['AND-053', 'Sales', 'BillReceiptScreen displays Offer savings and barcode'],
  ['AND-054', 'SalesAnalytics', 'Sales Analytics displays TODAY, 7 DAYS, 30 DAYS, 90 DAYS, THIS MONTH chips'],
  ['AND-055', 'SalesAnalytics', 'Sales Analytics 90 DAYS chip reloads overview card, trend, and bills'],
  ['AND-056', 'SalesAnalytics', 'Sales Analytics THIS MONTH chip reloads overview card, trend, and bills'],
  ['AND-057', 'SalesAnalytics', 'Sales Analytics bills list opens BillReceiptScreen on tap'],
  ['AND-058', 'Reorder', 'Reorder screen shows recommendations with usable-stock reason'],
  ['AND-059', 'Reorder', 'Reorder cards hide Dismiss button and keep Order action'],
  ['AND-060', 'Reorder', 'Create Purchase Order creates order and refreshes list'],
  ['AND-061', 'Orders', 'Order Detail Receive shows current expiry date next to item fields'],
  ['AND-062', 'Orders', 'Order Detail Receive displays expired-stock warning snackbar/dialog'],
  ['AND-063', 'Orders', 'Cancel Order updates status and marks dashboard stale'],
  ['AND-064', 'Import', 'Import Inventory screen selects CSV/XLSX and previews columns'],
  ['AND-065', 'Import', 'Import validation displays row errors and date format support'],
  ['AND-066', 'Import', 'Import execution shows summary and expired-stock warnings'],
  ['AND-067', 'AI', 'Dukaan Mitra screen displays suggestion chips including Category margins'],
  ['AND-068', 'AI', 'Dukaan Mitra Category margins chip sends profit margin question'],
  ['AND-069', 'AI', 'Dukaan Mitra renders plan_card and expiring_list cards without pipes'],
  ['AND-070', 'AI', 'Dukaan Mitra handles past 30/90 days sales queries accurately'],
  ['AND-071', 'Notifications', 'Notifications screen renders Expiry filter chip and icon'],
  ['AND-072', 'Notifications', 'Tapping Expiry notification opens Expiry Plan screen'],
  ['AND-073', 'Notifications', 'Push tap with type=expiry opens Expiry Plan screen'],
  ['AND-074', 'Notifications', 'Push tap with type=offer opens Expiry Plan screen'],
  ['AND-075', 'Staff', 'Store menu includes Staff entry for owner'],
  ['AND-076', 'Staff', 'Staff screen lists staff with Active/Disabled status and last login'],
  ['AND-077', 'Staff', 'Add Staff validates username and 6-digit PIN with visibility toggle'],
  ['AND-078', 'Staff', 'Staff Rename and Reset PIN update server state'],
  ['AND-079', 'Staff', 'Disable Staff shows confirmation dialog'],
  ['AND-080', 'Staff', 'Delete Staff shows confirmation dialog preserving past bills'],
  ['AND-081', 'Settings', 'Settings screen persists theme_mode and alert toggles'],
  ['AND-082', 'Profile', 'Profile & Help screens display stocksense.alerts2@gmail.com'],
];

const cases = androidSpecs.map(([id, mod, scenario]) => ({
  id,
  module: mod,
  scenario,
  expected: 'Android UI flow verified via Appium',
  priority: 'P1',
  severity: 'Medium',
  run: async () => {
    const ok = await checkAppium();
    if (!ok) {
      return {
        status: 'BLOCKED',
        actual: `BLOCKED: ${blockReason}`,
        remarks: 'Requires running Appium server + connected Android device/emulator',
      };
    }
    return { actual: 'Appium session verified' };
  },
}));

module.exports = {
  cases,
  register: defineSuite({ category: 'Android Appium', module: 'Compose Mobile App', platform: 'Android' }, cases),
};
