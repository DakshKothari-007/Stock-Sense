const { By, until } = require('selenium-webdriver');
const BasePage = require('./BasePage');

class LoginPage extends BasePage {
  async loginAsOwner(email, password) {
    await this.open('/login');
    const emailInput = await this.waitForSelector('input[type="email"], input[name="email"]');
    await emailInput.clear();
    await emailInput.sendKeys(email);
    const passInput = await this.waitForSelector('input[type="password"], input[name="password"]');
    await passInput.clear();
    await passInput.sendKeys(password);
    const submitBtn = await this.waitForSelector('button[type="submit"]');
    await submitBtn.click();
    await this.driver.wait(async () => {
      const url = await this.driver.getCurrentUrl();
      return !url.includes('/login');
    }, 15000);
  }

  async loginAsStaff(username, pin) {
    await this.open('/login');
    const staffTab = await this.driver.findElements(By.xpath("//button[contains(., 'Staff')]"));
    if (staffTab.length > 0) {
      await staffTab[0].click();
    }
    const userInput = await this.waitForSelector('input[type="text"], input[name="username"]');
    await userInput.clear();
    await userInput.sendKeys(username);
    const pinInput = await this.waitForSelector('input[type="password"], input[name="pin"]');
    await pinInput.clear();
    await pinInput.sendKeys(pin);
    const submitBtn = await this.waitForSelector('button[type="submit"]');
    await submitBtn.click();
    await this.driver.wait(until.urlContains('/staff'), 15000).catch(() => {});
  }
}

module.exports = LoginPage;
