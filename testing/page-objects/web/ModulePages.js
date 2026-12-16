const BasePage = require('./BasePage');

class DashboardPage extends BasePage {
  async openDashboard() {
    await this.open('/');
  }
}

class InventoryPage extends BasePage {
  async openInventory() {
    await this.open('/inventory');
  }
  async openProductDetail(id) {
    await this.open(`/inventory/${id}`);
  }
}

class SalesPage extends BasePage {
  async openAnalytics(range = '') {
    await this.open(range ? `/sales?range=${range}` : '/sales');
  }
  async openRecordSale() {
    await this.open('/sales/record');
  }
}

class AiChatPage extends BasePage {
  async openChat() {
    await this.open('/ai');
  }
}

module.exports = {
  DashboardPage,
  InventoryPage,
  SalesPage,
  AiChatPage,
};
