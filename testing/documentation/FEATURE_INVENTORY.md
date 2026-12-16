# FEATURE INVENTORY — StockSense

1. **Authentication & Account**: Owner signup, login, forgot/reset password, change password, profile/shop update, avatar customization/removal, delete account, staff PIN login & lockout.
2. **Staff Management (Owner)**: Create staff (max 10, unique username, 6-digit PIN), list, rename/enable/disable/reset PIN, delete staff (preserves bills as "Billed by Owner"), staff restock requests.
3. **Inventory & Batches**: Add/edit/delete products, auto/manual product icons (305 icons), manufacturing & expiry dates, batch-wise FIFO tracking (`product_batches`), batch edit/merge (`batch_update.php`), assign date to undated stock (`batch_assign_date.php`), write off expired stock (`write_off_expired.php`), usable vs expired stock status, CSV/XLSX export.
4. **Bulk Import**: Upload CSV/XLSX (`upload.php`), fuzzy column mapping (`ColumnMatcher.php`), validate (`validate.php`), idempotent execute (`execute.php`), import history (`get_history.php`).
5. **Sales & Billing**: Record sale with FIFO batch deduction, bundle discounts (`bundle_discount_helper.php`), batch-tied clearance offers (`preview_offers.php`, split `sales_items` rows), bill numbering (`bill_counters`), 80mm thermal receipt, sales summary & analytics (`today`, `7_days`, `30_days`, `90_days`, `this_month`), product 7-day history.
6. **Reorder & Purchase Orders**: Low-stock recommendations based on `usable_units` & velocity, create PO, list/view orders, receive PO with batch expiry dates & expired-stock warnings, cancel/delete PO.
7. **Expiry Plan & Clearance Offers**: Gentle/Balanced/Aggressive schedules (`ExpiryPlanner`), AI-selected recommendations (`AiOfferAdvisor`), start/stop offers tied to nearest non-expired batch, bundle+offer cost cap.
8. **Insights & Notifications**: Slow-moving items, product pairs, accept/dismiss insight responses, aggregated expiry/low-stock/offer/sales/import notifications, FCM push registration & deduped alerts.
9. **Dukaan Mitra AI**: Multi-layer intent engine (`IntentEngine`), natural-language sales period parsing (`PeriodParser`), SQL-grounded answers (EN/HI/TA), business advisor (`AdvisorEngine`), daily summary & explainability.
10. **Settings & Privacy**: Store settings (`lead_time_days`, `safety_days`, `cover_days`, `theme_mode`, toggles), reset defaults.
