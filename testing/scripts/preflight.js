const { execSync } = require('child_process');
const fs = require('fs');
const path = require('path');
const env = require('../config/env');
const { getRootConnection } = require('../utilities/dbClient');

function checkCmd(cmd) {
  try {
    return execSync(cmd, { encoding: 'utf8', stdio: ['ignore', 'pipe', 'pipe'] }).trim();
  } catch {
    return null;
  }
}

async function main() {
  const report = {
    node: process.version,
    php: checkCmd('C:\\xampp\\php\\php.exe -v')?.split('\n')[0] || null,
    mysql: false,
    seleniumDriver: fs.existsSync(path.join(env.paths.root, 'node_modules/selenium-webdriver')),
    adbPath: fs.existsSync(`${process.env.LOCALAPPDATA}\\Android\\Sdk\\platform-tools\\adb.exe`)
      ? `${process.env.LOCALAPPDATA}\\Android\\Sdk\\platform-tools\\adb.exe`
      : null,
    androidDevices: [],
    appiumRunning: false,
    androidApkExists: fs.existsSync(env.android.appPath),
  };

  try {
    const conn = await getRootConnection();
    await conn.query('SELECT 1');
    await conn.end();
    report.mysql = true;
  } catch (e) {
    report.mysqlError = e.message;
  }

  if (report.adbPath) {
    const out = checkCmd(`"${report.adbPath}" devices`) || '';
    report.androidDevices = out
      .split(/\r?\n/)
      .slice(1)
      .map((l) => l.trim())
      .filter((l) => l && !l.startsWith('*'));
  }

  try {
    const axios = require('axios');
    const r = await axios.get(`${env.android.appiumUrl}/status`, { timeout: 1500, validateStatus: () => true });
    report.appiumRunning = r.status === 200;
  } catch {
    report.appiumRunning = false;
  }

  console.log(JSON.stringify(report, null, 2));
  if (!report.php || !report.mysql) {
    process.exit(1);
  }
}

main();
