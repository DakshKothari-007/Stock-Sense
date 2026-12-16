# DEFECT REGISTER — StockSense QA Run

| Defect ID | Test ID | Category | Severity | Summary |
|---|---|---|---|---|
| DEF-ACC-007 | `ACC-007` | Accessibility (WCAG) | Medium | `/ai-chat` has 1 critical `axe-core` violation (`select-name`: `<select>` language selector lacks accessible label / `aria-label`). |
| DEF-API-072 | `API-072` / `INT-028` | Test Payload / Contract | Low | `ai/explain.php` requires both `type` (`slow_moving\|reorder\|pair`) and `product_id`; test payload sent `context` instead of `type`. |
| DEF-INT-003 | `INT-003` | Test Assertion | Low | `dashboard/summary.php` nested field path differed from `sales.today.amount` fallback in test assertion. |
| DEF-WEB-046 | `WEB-046..048`, `WEB-056`, `WEB-060` | Web Test Selectors | Low | Help & Support (`Privacy`/`Terms`/email) and Sidebar `Reorder` link selector did not match in automated Selenium check. |
