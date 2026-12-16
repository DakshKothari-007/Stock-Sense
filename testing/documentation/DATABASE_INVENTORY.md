# DATABASE INVENTORY — StockSense MySQL Schema

- **Schema**: `stocksense` (isolated test target: `stocksense_test_qa`, selected via `STOCKSENSE_DB_NAME`)
- **Total Tables**: 27

## Tables & Core Relationships
1. `owner_account` — Root tenant (`id`), stores `full_name`, `shop_name`, `email`, `password` (bcrypt), `gstin`, `avatar_*`.
2. `tokens` — Auth sessions (`user_id`, `role` = `owner|staff`, `staff_id`, `token_hash` SHA-256, `expires_at`).
3. `staff_accounts` — Web staff (`shop_owner_id` FK -> `owner_account`, `username`, `pin_hash`, `status`, `failed_attempts`, `locked_until`).
4. `staff_stock_requests` — Staff-to-owner restock alerts.
5. `products` — Store inventory (`shop_owner_id`, `name`, `sku`, `category`, `price`, `cost_price`, `units`, `min_stock_threshold`, `mfg_date`, `expiry_date`, `status`, `icon_type`, `icon_key`).
6. `product_batches` — Dated stock batches (`shop_owner_id`, `product_id`, `units`, `mfg_date`, `expiry_date`, `source`, `reorder_order_id`). Invariant: `SUM(batch.units) <= products.units`.
7. `stock_write_offs` — Expired stock write-offs (`shop_owner_id`, `product_id`, `units`, `cost_value`, `reason`).
8. `product_offers` — Clearance offer plans (`shop_owner_id`, `product_id`, `batch_id`, `plan_type`, `start_date`, `end_date`, `schedule_json`, `status`).
9. `bundle_offers` — Paired product bundle discounts (`shop_owner_id`, `product_id_1`, `product_id_2`, `discount_amount`).
10. `sales` & `sales_items` — Bills (`bill_no`, `sale_date`, `total_amount`, `bundle_discount`, `created_by_staff_id`) and line items (`product_id`, `quantity`, `unit_price`, `line_total`, `original_price`, `offer_discount_pct`, `offer_id`, `batch_id`).
11. `bill_counters` — Per-shop atomic sequential bill numbering.
12. `purchase_orders` & `purchase_order_items` — Reorder POs (`status`, `received_by_staff_id`).
13. `import_mappings`, `import_history` — Saved CSV/XLSX column maps and idempotent import logs.
14. `user_settings` — Per-shop preferences (`lead_time_days`, `safety_days`, `cover_days`, `theme_mode`, alert toggles).
15. `notification_states`, `device_tokens`, `push_log`, `digest_log` — Notification read/dismiss state, FCM tokens, daily dedupe logs.
16. `recommendation_responses` — Insight accept/dismiss history.
17. `ai_cache`, `ai_usage`, `intent_misses` — AI response cache, rate/quota tracking, low-confidence query logs.
18. `login_attempts`, `rate_limits` — Auth throttling and brute-force protection.
