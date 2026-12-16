# MASTER TEST PLAN — StockSense QA Automation

## 1. Objectives
Implement a centralized Node.js/JavaScript automated testing framework (`testing/`) with **400+ unique, project-specific test cases** across Web (Selenium), Android (Appium), Backend API, Database, Integration, Validation, Authentication, Security, Performance, Accessibility, Reliability, and AI.

## 2. Test Distribution (Minimum 400+ Unique Cases)
| Category | Prefix | Planned Count | Execution Tool |
|---|---|---:|---|
| Web Functional | `WEB-` | 85 | Selenium WebDriver (Chrome) |
| Android Functional | `AND-` | 82 | Appium / WebdriverIO (UiAutomator2) |
| Backend API | `API-` | 75 | Axios + Mocha + Chai |
| Database | `DB-` | 28 | mysql2 + Mocha + Chai |
| Cross-Platform Integration | `INT-` | 32 | Axios + mysql2 + Selenium |
| Input Validation & Boundary | `VAL-` | 32 | Axios + Mocha + Chai |
| Authentication & Authorization | `AUTH-` | 24 | Axios + Mocha + Chai |
| Defensive Security Assessment | `SEC-` | 26 | Axios + Static Scanner |
| Performance & Load | `PERF-` | 16 | autocannon + Axios |
| Responsive & Accessibility | `ACC-` | 16 | Selenium + axe-core |
| Reliability & Recovery | `REL-` | 12 | Axios + mysql2 |
| AI / SLM / RAG (Dukaan Mitra) | `AI-` | 18 | Axios + Mocha + Chai |
| **Total** | | **446** | |

## 3. Environment & Isolation
- Database: Isolated `stocksense_test_qa` cloned from `stocksense` schema; never touches live `stocksense` customer data.
- Backend: Local `php -S 127.0.0.1:18990` with `STOCKSENSE_DB_NAME=stocksense_test_qa`.
- Web: Built `StockSense_web` served on `http://127.0.0.1:4173` (or `vite preview` / static server) pointing to `127.0.0.1:18990`.
- Android: Appium `http://127.0.0.1:4723` with `app-debug.apk` when emulator/device + Appium server are available; gracefully marked `BLOCKED` with exact reason if unavailable.
