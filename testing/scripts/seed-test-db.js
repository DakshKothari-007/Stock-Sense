const { execSync } = require('child_process');
const env = require('../config/env');

function seedTestDb() {
  const phpScript = `
date_default_timezone_set('Asia/Kolkata');
$pdo = new PDO('mysql:host=${env.db.host};port=${env.db.port};dbname=${env.db.database};charset=utf8mb4', '${env.db.user}', '${env.db.password}', [PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION]);
$pdo->exec("SET FOREIGN_KEY_CHECKS=0");
foreach ($pdo->query("SHOW TABLES")->fetchAll(PDO::FETCH_COLUMN) as $t) {
    $pdo->exec("TRUNCATE TABLE \`$t\`");
}
$pdo->exec("SET FOREIGN_KEY_CHECKS=1");

$ownerHash = password_hash('${env.users.ownerPassword}', PASSWORD_BCRYPT);
$staffPinHash = password_hash('123456', PASSWORD_BCRYPT);

$pdo->prepare("INSERT INTO owner_account (id, full_name, shop_name, email, password, gstin) VALUES
  (101, 'QA Owner', 'QA Supermart', ?, ?, '29AABCU9603R1ZM'),
  (102, 'QA Other Owner', 'Other Store', 'qa.other@example.test', ?, NULL)")
  ->execute(['${env.users.ownerEmail}', $ownerHash, $ownerHash]);

$pdo->exec("INSERT INTO user_settings (user_id, lead_time_days, safety_days, cover_days, theme_mode) VALUES (101, 3, 2, 7, 'light'), (102, 3, 2, 7, 'light')");

$pdo->prepare("INSERT INTO staff_accounts (id, shop_owner_id, name, username, pin_hash, status) VALUES (201, 101, 'QA Staff', 'qa_staff', ?, 'active')")
  ->execute([$staffPinHash]);

$dPlus5 = date('Y-m-d', strtotime('+5 days'));
$dPlus15 = date('Y-m-d', strtotime('+15 days'));
$dPlus45 = date('Y-m-d', strtotime('+45 days'));
$dPast3 = date('Y-m-d', strtotime('-3 days'));
$dMfg = date('Y-m-d', strtotime('-20 days'));

$pdo->prepare("INSERT INTO products (id, shop_owner_id, name, sku, category, price, cost_price, units, min_stock_threshold, mfg_date, expiry_date, status, icon_type, icon_key) VALUES
  (1001, 101, 'QA Fresh Milk 500ml', 'QA-MILK-01', 'Dairy', 30.00, 22.00, 20, 10, ?, ?, 'In stock', 1, 'milk'),
  (1002, 101, 'QA Expired Curd 400g', 'QA-CURD-01', 'Dairy', 45.00, 32.00, 12, 5, ?, ?, 'Out of stock', 1, 'milk'),
  (1003, 101, 'QA Watch Biscuits', 'QA-BISC-01', 'Snacks', 20.00, 14.00, 30, 10, ?, ?, 'In stock', 1, 'cookie'),
  (1004, 101, 'QA Undated Rice 1kg', 'QA-RICE-01', 'Staples', 80.00, 62.00, 25, 10, NULL, NULL, 'In stock', 1, 'rice'),
  (1005, 101, 'QA Low Stock Tea 250g', 'QA-TEA-01', 'Beverages', 120.00, 95.00, 3, 10, NULL, ?, 'Low stock', 1, 'tea'),
  (1006, 102, 'Other Shop Sugar 1kg', 'OTH-SUG-01', 'Staples', 50.00, 40.00, 15, 5, NULL, ?, 'In stock', 1, 'sugar')")
  ->execute([$dMfg, $dPlus5, $dMfg, $dPast3, $dMfg, $dPlus15, $dPlus45, $dPlus45]);

$pdo->prepare("INSERT INTO product_batches (shop_owner_id, product_id, units, mfg_date, expiry_date, source) VALUES
  (101, 1001, 20, ?, ?, 'manual'),
  (101, 1002, 12, ?, ?, 'manual'),
  (101, 1003, 30, ?, ?, 'manual'),
  (101, 1005, 3, NULL, ?, 'manual'),
  (102, 1006, 15, NULL, ?, 'manual')")
  ->execute([$dMfg, $dPlus5, $dMfg, $dPast3, $dMfg, $dPlus15, $dPlus45, $dPlus45]);

$pdo->exec("INSERT INTO bundle_offers (id, shop_owner_id, product_id_1, product_id_2, offer_price, combined_price, status) VALUES (301, 101, 1001, 1003, 45.00, 50.00, 'active')");

$today = date('Y-m-d') . ' 10:00:00';
$tenDaysAgo = date('Y-m-d', strtotime('-10 days')) . ' 12:00:00';
$fortyDaysAgo = date('Y-m-d', strtotime('-40 days')) . ' 15:00:00';
$pdo->prepare("INSERT INTO sales (id, shop_owner_id, bill_no, sale_date, total_amount) VALUES
  (401, 101, 'QA-001', ?, 60.00),
  (402, 101, 'QA-002', ?, 200.00),
  (403, 101, 'QA-003', ?, 400.00)")
  ->execute([$today, $tenDaysAgo, $fortyDaysAgo]);
$pdo->exec("INSERT INTO sales_items (sale_id, product_id, quantity, unit_price, line_total) VALUES
  (401, 1001, 2, 30.00, 60.00),
  (402, 1003, 10, 20.00, 200.00),
  (403, 1004, 5, 80.00, 400.00)");

$pdo->exec("INSERT INTO purchase_orders (id, shop_owner_id, order_no, status, total_estimated_cost, total_items, total_units, notes) VALUES (501, 101, 'PO-QA-501', 'placed', 220.00, 1, 10, 'QA Dairy Supplier')");
$pdo->exec("INSERT INTO purchase_order_items (purchase_order_id, product_id, quantity, cost_price, line_estimated_cost) VALUES (501, 1001, 10, 22.00, 220.00)");
echo "[db:seed] Seeded synthetic data into ${env.db.database}.\n";
`;
  const b64 = Buffer.from(phpScript, 'utf8').toString('base64');
  const out = execSync(`C:\\xampp\\php\\php.exe -r "eval(base64_decode('${b64}'));"`, { encoding: 'utf8' });
  console.log(out.trim());
}

if (require.main === module) {
  seedTestDb();
}

module.exports = { seedTestDb };
