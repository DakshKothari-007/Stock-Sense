# StockSense Centralized QA Framework (`testing/`)

## Quick Start
```bash
cd testing
npm install
npm run preflight
npm run db:setup
npm run db:seed
npm test
```

## Scripts
- `npm run preflight` — verifies Node, MySQL, PHP, Chrome/Selenium, and Android/Appium readiness.
- `npm run verify:count` — verifies total unique test cases >= 400 with unique IDs.
- `npm test` — runs all suites, collects evidence, and generates Excel (`reports/excel/MASTER_SOFTWARE_TEST_REPORT.xlsx`), HTML (`reports/html/index.html`), JSON (`reports/json/master-results.json`), and JUnit (`reports/junit/test-results.xml`) reports.
