# API INVENTORY — StockSense Backend (`C:\xampp\htdocs\StockSense_backend`)

| Group | Endpoints | Auth Scope |
|---|---|---|
| `auth/` | `signup.php`, `login.php`, `staff_login.php`, `forgot_password.php`, `reset_password.php`, `logout.php`, `me.php`, `profile.php`, `update_profile.php`, `update_shop.php`, `update_avatar.php`, `remove_avatar.php`, `change_password.php`, `get_settings.php`, `update_settings.php`, `delete_account.php` | Public (`signup`, `login`, `staff_login`, `forgot`, `reset`); Auth (`logout`, `me`); Owner (`profile*`, `update_*`, `change_password`, `delete_account`) |
| `staff/` | `list.php`, `create.php`, `update.php`, `delete.php`, `home.php`, `request_restock.php` | Owner (`list`, `create`, `update`, `delete`); Staff/Owner (`home`, `request_restock`) |
| `dashboard/` | `summary.php` | Owner |
| `inventory/` | `get_products.php`, `get_product_detail.php`, `add_product.php`, `update_product.php`, `delete_product.php`, `export_products.php`, `import_inventory.php`, `expiry_plan.php`, `write_off_expired.php`, `batch_update.php`, `batch_assign_date.php` | Staff+Owner (`get_products`, `get_product_detail`); Owner-only (all others) |
| `import/` | `upload.php`, `preview.php`, `validate.php`, `execute.php`, `get_history.php` | Owner |
| `sales/` | `create.php`, `list.php`, `summary.php`, `preview_offers.php`, `product_history.php`, `import.php` | Staff+Owner (`create`, `list`, `summary`, `preview_offers`); Owner (`product_history`, `import`) |
| `reorder/` | `list.php`, `create_order.php`, `orders.php`, `receive.php`, `cancel.php`, `delete.php` | Staff+Owner (`orders`, `receive`); Owner (`list`, `create_order`, `cancel`, `delete`) |
| `offers/` | `start.php`, `stop.php`, `end.php`, `list.php`, `active.php` | Owner |
| `insights/` | `slow_moving.php`, `product_pairs.php`, `respond.php`, `history.php` | Owner |
| `notifications/` | `list.php`, `unread_count.php`, `mark_read.php`, `mark_all_read.php`, `dismiss.php`, `register_device.php`, `unregister_device.php` | Owner |
| `settings/` | `get.php`, `update.php`, `change_password.php`, `reset_defaults.php` | Owner |
| `ai/` | `chat.php`, `daily_summary.php`, `explain.php` | Owner |
