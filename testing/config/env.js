const path = require('path');
require('dotenv').config({ path: path.resolve(__dirname, '../.env') });

const dbName = process.env.TEST_DB_NAME || 'stocksense_test_qa';
if (dbName === 'stocksense' || !dbName.startsWith('stocksense_test_')) {
  throw new Error(`Unsafe TEST_DB_NAME "${dbName}". Must start with stocksense_test_ and never target live stocksense.`);
}

const apiBaseUrl = process.env.API_BASE_URL || 'http://127.0.0.1:18990';
if (/api\.stocksense\.com|ngrok/i.test(apiBaseUrl)) {
  throw new Error(`Unsafe API_BASE_URL "${apiBaseUrl}". Refusing to run tests against non-local target.`);
}

module.exports = {
  webBaseUrl: process.env.WEB_BASE_URL || 'http://127.0.0.1:4173',
  apiBaseUrl,
  android: {
    appPath: path.resolve(__dirname, '..', process.env.ANDROID_APP_PATH || '../app/build/outputs/apk/debug/app-debug.apk'),
    appPackage: process.env.ANDROID_PACKAGE || 'com.simats.stocksense',
    appActivity: process.env.ANDROID_ACTIVITY || '.MainActivity',
    appiumUrl: process.env.APPIUM_SERVER_URL || 'http://127.0.0.1:4723',
    deviceName: process.env.ANDROID_DEVICE_NAME || 'Android Emulator',
    platformVersion: process.env.ANDROID_PLATFORM_VERSION || '14',
  },
  users: {
    ownerEmail: process.env.TEST_ADMIN_EMAIL || 'qa.owner@example.test',
    ownerPassword: process.env.TEST_ADMIN_PASSWORD || 'QaOwnerPass123!',
    staffEmail: process.env.TEST_USER_EMAIL || 'qa.staff.user@example.test',
    staffPassword: process.env.TEST_USER_PASSWORD || 'TestStaffPin123456',
  },
  db: {
    host: process.env.TEST_DB_HOST || '127.0.0.1',
    port: Number(process.env.TEST_DB_PORT || 3306),
    database: dbName,
    user: process.env.TEST_DB_USER || 'root',
    password: process.env.TEST_DB_PASSWORD || '',
  },
  timeout: Number(process.env.TEST_TIMEOUT || 30000),
  browser: process.env.BROWSER || 'chrome',
  headless: String(process.env.HEADLESS || 'true').toLowerCase() === 'true',
  paths: {
    root: path.resolve(__dirname, '..'),
    reports: path.resolve(__dirname, '../reports'),
    phpBin: process.env.PHP_BIN || (process.platform === 'win32' ? 'C:\\xampp\\php\\php.exe' : 'php'),
    backendRoot: process.env.BACKEND_ROOT || 'C:\\xampp\\htdocs\\StockSense_backend',
    webRoot: process.env.WEB_ROOT || 'C:\\StockSense_web',
    androidRoot: path.resolve(__dirname, '../..'),
  },
};
