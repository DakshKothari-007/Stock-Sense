const env = require('../config/env');
const { getRootConnection } = require('../utilities/dbClient');

async function cleanupTestDb() {
  const dbName = env.db.database;
  if (dbName === 'stocksense' || !/^stocksense_test_[a-z0-9_]+$/i.test(dbName)) {
    throw new Error(`Refusing to drop unsafe DB name: ${dbName}`);
  }
  const conn = await getRootConnection();
  try {
    await conn.query(`DROP DATABASE IF EXISTS \`${dbName}\``);
    console.log(`[db:cleanup] Dropped isolated DB '${dbName}'.`);
  } finally {
    await conn.end();
  }
}

if (require.main === module) {
  cleanupTestDb().catch((err) => {
    console.error(err);
    process.exit(1);
  });
}

module.exports = { cleanupTestDb };
