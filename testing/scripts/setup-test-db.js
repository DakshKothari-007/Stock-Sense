const env = require('../config/env');
const { getRootConnection } = require('../utilities/dbClient');

async function setupTestDb() {
  const dbName = env.db.database;
  if (dbName === 'stocksense' || !/^stocksense_test_[a-z0-9_]+$/i.test(dbName)) {
    throw new Error(`Refusing unsafe DB name: ${dbName}`);
  }
  const conn = await getRootConnection();
  try {
    await conn.query(`DROP DATABASE IF EXISTS \`${dbName}\``);
    await conn.query(`CREATE DATABASE \`${dbName}\` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci`);
    const [rows] = await conn.query('SHOW TABLES FROM `stocksense`');
    for (const row of rows) {
      const tbl = Object.values(row)[0];
      await conn.query(`CREATE TABLE \`${dbName}\`.\`${tbl}\` LIKE \`stocksense\`.\`${tbl}\``);
    }
    console.log(`[db:setup] Created isolated DB '${dbName}' with ${rows.length} tables.`);
  } finally {
    await conn.end();
  }
}

if (require.main === module) {
  setupTestDb().catch((err) => {
    console.error(err);
    process.exit(1);
  });
}

module.exports = { setupTestDb };
