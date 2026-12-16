class BaseScreen {
  constructor(driver) {
    this.driver = driver;
  }
  async findByText(text) {
    return this.driver.$(`android=new UiSelector().textContains("${text}")`);
  }
  async findByDesc(desc) {
    return this.driver.$(`~${desc}`);
  }
}

class LoginScreen extends BaseScreen {}
class HomeScreen extends BaseScreen {}
class InventoryScreen extends BaseScreen {}
class SalesScreen extends BaseScreen {}

module.exports = {
  BaseScreen,
  LoginScreen,
  HomeScreen,
  InventoryScreen,
  SalesScreen,
};
