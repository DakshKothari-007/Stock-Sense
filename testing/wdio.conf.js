require('dotenv').config();

exports.config = {
  runner: 'local',
  hostname: '127.0.0.1',
  port: 4723,
  path: '/',
  specs: ['./tests/android/**/*.spec.js'],
  maxInstances: 1,
  capabilities: [{
    platformName: 'Android',
    'appium:automationName': 'UiAutomator2',
    'appium:deviceName': process.env.ANDROID_DEVICE_NAME || 'Android Emulator',
    'appium:app': process.env.ANDROID_APP_PATH || '../app/build/outputs/apk/debug/app-debug.apk',
    'appium:appPackage': process.env.ANDROID_PACKAGE || 'com.simats.stocksense',
    'appium:appActivity': process.env.ANDROID_ACTIVITY || '.MainActivity',
    'appium:noReset': false,
    'appium:newCommandTimeout': 120
  }],
  logLevel: 'warn',
  waitforTimeout: 10000,
  connectionRetryTimeout: 30000,
  connectionRetryCount: 1,
  framework: 'mocha',
  mochaOpts: {
    ui: 'bdd',
    timeout: 60000
  }
};
