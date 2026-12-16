# REQUIREMENTS TRACEABILITY MATRIX — StockSense

| Req ID | Module / Feature | Test IDs | Verification Layer |
|---|---|---|---|
| REQ-01 | Owner Auth, Signup, Login, Password Reset, Profile | `AUTH-001..012`, `API-001..012`, `WEB-001..014`, `AND-001..012` | API, Web, Android |
| REQ-02 | Staff Management, PIN Login, Lockout, Role Isolation (403) | `AUTH-013..024`, `API-013..020`, `WEB-015..022`, `AND-013..020`, `INT-001..006` | API, Web, Android, Integration |
| REQ-03 | Inventory CRUD, Icons, Read-Time Stock Status, Usable Stock | `API-021..034`, `DB-001..008`, `WEB-023..038`, `AND-021..036`, `VAL-001..012` | API, DB, Web, Android |
| REQ-04 | Batch-Wise Expiry, FIFO Deduction, Set Date, Write-Off | `API-035..045`, `DB-009..016`, `INT-007..016`, `WEB-039..050`, `AND-037..048` | API, DB, Integration, Web, Android |
| REQ-05 | Expiry Plan & Batch-Tied Clearance Offers | `API-046..052`, `INT-017..022`, `WEB-051..058`, `AND-049..056` | API, Integration, Web, Android |
| REQ-06 | Sales Billing, Bundle Discounts, Cost Cap, 80mm Receipt, Analytics | `API-053..062`, `DB-017..022`, `INT-023..028`, `WEB-059..070`, `AND-057..068`, `VAL-013..022` | API, DB, Integration, Web, Android |
| REQ-07 | Reorder, Purchase Orders, Receive with Expiry Warnings | `API-063..068`, `DB-023..026`, `WEB-071..076`, `AND-069..074` | API, DB, Web, Android |
| REQ-08 | Bulk Import (CSV/XLSX), Settings, Notifications, Insights | `API-069..075`, `DB-027..028`, `INT-029..032`, `WEB-077..085`, `AND-075..082`, `VAL-023..032` | API, DB, Integration, Web, Android |
| REQ-09 | Defensive Security, Input Sanitization, Tenant Isolation | `SEC-001..026` | Security |
| REQ-10 | Performance, Concurrency, Accessibility, Reliability | `PERF-001..016`, `ACC-001..016`, `REL-001..012` | Perf, A11y, Reliability |
| REQ-11 | Dukaan Mitra AI, PeriodParser, Language & Prompt Injection Guard | `AI-001..018` | AI |
