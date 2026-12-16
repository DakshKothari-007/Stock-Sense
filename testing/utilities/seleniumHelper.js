const { Builder } = require('selenium-webdriver');
const chrome = require('selenium-webdriver/chrome');
const env = require('../config/env');

async function buildChromeDriver() {
  const options = new chrome.Options();
  if (env.headless) {
    options.addArguments('--headless=new');
  }
  options.addArguments(
    '--no-sandbox',
    '--disable-dev-shm-usage',
    '--disable-gpu',
    '--window-size=1366,900'
  );
  return new Builder().forBrowser('chrome').setChromeOptions(options).build();
}

module.exports = {
  buildChromeDriver,
};
