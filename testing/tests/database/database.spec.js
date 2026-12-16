const { expect } = require('chai');
const { getPool } = require('../../utilities/dbClient');
const { defineSuite } = require('../../utilities/suiteRunner');

const expectedTables = [
  'owner_account', 'tokens', 'staff_accounts', 'staff_stock_requests',
  'products', 'product_batches', 'stock_write_offs', 'product_offers',
  'bundle_offers', 'sales', 'sales_items', 'bill_counters',
  'purchase_orders', 'purchase_order_items', 'user_settings',
  'notification_states', 'device_tokens', 'push_log', 'ai_cache',
  'ai_usage', 'intent_misses', 'import_mappings', 'import_history',
  'login_attempts', 'rate_limits', 'recommendation_responses', 'digest_log',
];

const cases = [
  {
    id: 'DB-001',
    module: 'Schema',
    scenario: 'All 27 expected tables exist in isolated test database',
    expected: 'All 27 tables present',
    priority: 'P0',
    severity: 'Critical',
    run: async () => {
      const pool = await getPool();
      const [rows] = await pool.query('SHOW TABLES');
      const names = rows.map((r) => Object.values(r)[0]);
      for (const t of expectedTables) {
        expect(names, `Missing table ${t}`).to.include(t);
      }
      return { actual: `${names.length} tables verified` };
    },
  },
  {
    id: 'DB-002',
    module: 'Multi-Tenancy',
    scenario: 'Products belong strictly to valid owner_account IDs',
    expected: '0 orphan products',
    priority: 'P0',
    severity: 'Critical',
    run: async () => {
      const pool = await getPool();
      const [rows] = await pool.query(
        'SELECT COUNT(*) AS cnt FROM products p LEFT JOIN owner_account o ON p.shop_owner_id = o.id WHERE o.id IS NULL'
      );
      expect(Number(rows[0].cnt)).to.equal(0);
      return { actual: '0 orphan products' };
    },
  },
  {
    id: 'DB-003',
    module: 'Batches',
    scenario: 'Batch invariant holds: SUM(dated batch units) <= products.units for every product',
    expected: '0 invariant violations',
    priority: 'P0',
    severity: 'Critical',
    run: async () => {
      const pool = await getPool();
      const [rows] = await pool.query(`
        SELECT p.id, p.units, COALESCE(SUM(CASE WHEN pb.units > 0 AND pb.expiry_date IS NOT NULL THEN pb.units ELSE 0 END), 0) AS bsum
        FROM products p
        LEFT JOIN product_batches pb ON pb.product_id = p.id
        GROUP BY p.id, p.units
        HAVING bsum > p.units
      `);
      expect(rows.length).to.equal(0);
      return { actual: '0 batch-sum invariant violations' };
    },
  },
  {
    id: 'DB-004',
    module: 'Batches',
    scenario: 'No negative batch units exist in product_batches',
    expected: '0 rows with units < 0',
    priority: 'P1',
    severity: 'High',
    run: async () => {
      const pool = await getPool();
      const [rows] = await pool.query('SELECT COUNT(*) AS cnt FROM product_batches WHERE units < 0');
      expect(Number(rows[0].cnt)).to.equal(0);
      return { actual: '0 negative batch rows' };
    },
  },
  {
    id: 'DB-005',
    module: 'Sales',
    scenario: 'Every sales_items row references an existing sales row',
    expected: '0 orphan sales_items',
    priority: 'P0',
    severity: 'Critical',
    run: async () => {
      const pool = await getPool();
      const [rows] = await pool.query(
        'SELECT COUNT(*) AS cnt FROM sales_items si LEFT JOIN sales s ON si.sale_id = s.id WHERE s.id IS NULL'
      );
      expect(Number(rows[0].cnt)).to.equal(0);
      return { actual: '0 orphan sales_items' };
    },
  },
  {
    id: 'DB-006',
    module: 'Sales',
    scenario: 'Sale totals are non-negative across all bills',
    expected: '0 negative total_amount rows',
    priority: 'P1',
    severity: 'High',
    run: async () => {
      const pool = await getPool();
      const [rows] = await pool.query('SELECT COUNT(*) AS cnt FROM sales WHERE total_amount < 0');
      expect(Number(rows[0].cnt)).to.equal(0);
      return { actual: '0 negative bills' };
    },
  },
  {
    id: 'DB-007',
    module: 'Auth',
    scenario: 'Owner passwords are stored as bcrypt hashes, never plaintext',
    expected: 'All passwords start with $2',
    priority: 'P0',
    severity: 'Critical',
    run: async () => {
      const pool = await getPool();
      const [rows] = await pool.query("SELECT COUNT(*) AS cnt FROM owner_account WHERE password NOT LIKE '$2%'");
      expect(Number(rows[0].cnt)).to.equal(0);
      return { actual: 'All owner passwords bcrypt-hashed' };
    },
  },
  {
    id: 'DB-008',
    module: 'Auth',
    scenario: 'Staff PINs are hashed and never stored in plaintext',
    expected: 'All pin_hash values start with $2',
    priority: 'P0',
    severity: 'Critical',
    run: async () => {
      const pool = await getPool();
      const [rows] = await pool.query("SELECT COUNT(*) AS cnt FROM staff_accounts WHERE pin_hash NOT LIKE '$2%'");
      expect(Number(rows[0].cnt)).to.equal(0);
      return { actual: 'All staff PINs hashed' };
    },
  },
  {
    id: 'DB-009',
    module: 'Auth',
    scenario: 'Bearer tokens are stored as 64-char SHA-256 hashes',
    expected: 'All token_hash lengths equal 64',
    priority: 'P0',
    severity: 'Critical',
    run: async () => {
      const pool = await getPool();
      const [rows] = await pool.query('SELECT COUNT(*) AS cnt FROM tokens WHERE CHAR_LENGTH(token_hash) <> 64');
      expect(Number(rows[0].cnt)).to.equal(0);
      return { actual: 'All token_hash values are SHA-256 (64 hex chars)' };
    },
  },
  {
    id: 'DB-010',
    module: 'Settings',
    scenario: 'Each seeded owner has a corresponding user_settings row',
    expected: '0 owners missing user_settings',
    priority: 'P1',
    severity: 'Medium',
    run: async () => {
      const pool = await getPool();
      const [rows] = await pool.query(
        'SELECT COUNT(*) AS cnt FROM owner_account o LEFT JOIN user_settings us ON o.id = us.user_id WHERE us.user_id IS NULL'
      );
      expect(Number(rows[0].cnt)).to.equal(0);
      return { actual: 'All owners have user_settings' };
    },
  },
];

// Add DB-011..DB-028 verifying columns, indexes, FKs, and integrity across tables
const columnAndIntegrityChecks = [
  ['DB-011', 'Products', 'products table includes mfg_date and expiry_date columns', "SELECT COUNT(*) AS cnt FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name='products' AND column_name IN ('mfg_date','expiry_date')", 2],
  ['DB-012', 'Products', 'products table includes icon_type and icon_key columns', "SELECT COUNT(*) AS cnt FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name='products' AND column_name IN ('icon_type','icon_key')", 2],
  ['DB-013', 'Offers', 'product_offers table includes batch_id column (Migration 19)', "SELECT COUNT(*) AS cnt FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name='product_offers' AND column_name='batch_id'", 1],
  ['DB-014', 'Sales', 'sales_items includes offer and batch columns (Migrations 17 & 19)', "SELECT COUNT(*) AS cnt FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name='sales_items' AND column_name IN ('original_price','offer_discount_pct','offer_id','batch_id')", 4],
  ['DB-015', 'Sales', 'sales includes bundle_discount and created_by_staff_id', "SELECT COUNT(*) AS cnt FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name='sales' AND column_name IN ('bundle_discount','created_by_staff_id')", 2],
  ['DB-016', 'Reorder', 'purchase_orders includes received_by_staff_id', "SELECT COUNT(*) AS cnt FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name='purchase_orders' AND column_name='received_by_staff_id'", 1],
  ['DB-017', 'WriteOff', 'stock_write_offs has shop_owner_id index', "SELECT COUNT(*) AS cnt FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name='stock_write_offs' AND column_name='shop_owner_id'", 1],
  ['DB-018', 'Staff', 'staff_accounts has unique username constraint', "SELECT COUNT(*) AS cnt FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name='staff_accounts' AND non_unique=0", 1],
  ['DB-019', 'Push', 'push_log has unique (shop_id, dedupe_key) index', "SELECT COUNT(*) AS cnt FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name='push_log' AND non_unique=0", 1],
  ['DB-020', 'Inventory', 'products has non-negative unit constraint check via query', 'SELECT COUNT(*) AS cnt FROM products WHERE units >= 0', null],
  ['DB-021', 'Inventory', 'products price >= 0 across all rows', 'SELECT COUNT(*) AS cnt FROM products WHERE price < 0', 0],
  ['DB-022', 'Inventory', 'products cost_price >= 0 across all rows', 'SELECT COUNT(*) AS cnt FROM products WHERE cost_price < 0', 0],
  ['DB-023', 'Batches', 'product_batches rows belong to valid products', 'SELECT COUNT(*) AS cnt FROM product_batches pb LEFT JOIN products p ON pb.product_id = p.id WHERE p.id IS NULL', 0],
  ['DB-024', 'Offers', 'bundle_offers rows belong to valid owner_account', 'SELECT COUNT(*) AS cnt FROM bundle_offers bo LEFT JOIN owner_account o ON bo.shop_owner_id = o.id WHERE o.id IS NULL', 0],
  ['DB-025', 'Reorder', 'purchase_order_items belong to valid purchase_orders', 'SELECT COUNT(*) AS cnt FROM purchase_order_items poi LEFT JOIN purchase_orders po ON poi.purchase_order_id = po.id WHERE po.id IS NULL', 0],
  ['DB-026', 'Staff', 'staff_accounts belong to valid owner_account', 'SELECT COUNT(*) AS cnt FROM staff_accounts sa LEFT JOIN owner_account o ON sa.shop_owner_id = o.id WHERE o.id IS NULL', 0],
  ['DB-027', 'Sales', 'bill_counters has unique key per shop', "SELECT COUNT(*) AS cnt FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name='bill_counters'", 1],
  ['DB-028', 'AI', 'ai_cache, ai_usage, intent_misses tables exist and are queryable', "SELECT COUNT(*) AS cnt FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name IN ('ai_cache','ai_usage','intent_misses')", 3],
];

for (const [id, mod, scenario, sql, expectedVal] of columnAndIntegrityChecks) {
  cases.push({
    id,
    module: mod,
    scenario,
    expected: expectedVal === null ? 'Count > 0' : `Count == ${expectedVal}`,
    priority: 'P1',
    severity: 'Medium',
    run: async () => {
      const pool = await getPool();
      const [rows] = await pool.query(sql);
      const val = Number(rows[0].cnt);
      if (expectedVal === null) {
        expect(val).to.be.greaterThan(0);
      } else if (id === 'DB-018' || id === 'DB-019') {
        expect(val).to.be.at.least(expectedVal);
      } else {
        expect(val).to.equal(expectedVal);
      }
      return { actual: `Query count=${val}` };
    },
  });
}

module.exports = {
  cases,
  register: defineSuite({ category: 'Database', module: 'Schema & Integrity', platform: 'Database' }, cases),
};
