const { By, until } = require('selenium-webdriver');
const env = require('../../config/env');

class BasePage {
  constructor(driver) {
    this.driver = driver;
  }

  async open(route = '/') {
    await this.driver.get(`${env.webBaseUrl}${route}`);
    await this.driver.wait(
      async () => (await this.driver.executeScript('return document.readyState')) === 'complete',
      env.timeout
    );
  }

  async waitForSelector(css, timeout = env.timeout) {
    return this.driver.wait(until.elementLocated(By.css(css)), timeout);
  }

  async getBodyText() {
    const el = await this.driver.findElement(By.tagName('body'));
    return el.getText();
  }

  async setViewport(width, height) {
    await this.driver.manage().window().setRect({ width, height });
  }
}

module.exports = BasePage;
