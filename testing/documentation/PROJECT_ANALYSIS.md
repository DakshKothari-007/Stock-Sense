# PROJECT ANALYSIS — StockSense

## 1. Workspace Structure
- **Android Application**: `C:\Users\SCAD LAB\AndroidStudioProjects\StockSense`
  - Package: `com.simats.stocksense`, Main Activity: `.MainActivity`
  - SDK: `compileSdk = 37`, `targetSdk = 37`, `minSdk = 24`, Java 11, Kotlin + Jetpack Compose + Material 3 + MVVM + Retrofit2 + OkHttp + Room/DataStore/Security-Crypto + Firebase Cloud Messaging (`StockSenseMessagingService`).
  - Git repository: `C:\Users\SCAD LAB\AndroidStudioProjects\StockSense\.git`
- **Web Application**: `C:\StockSense_web`
  - Stack: React 19, TypeScript, Vite 8, Tailwind CSS v4, React Router v7, Axios, Lucide icons, ZXing barcode scanner.
  - Entry: `src/App.tsx`, served via `vite` / `vite preview` (or `npm run build` -> `dist/`).
  - Git repository: `C:\StockSense_web\.git`
- **Backend API**: `C:\xampp\htdocs\StockSense_backend`
  - Stack: PHP 8+ (XAMPP), PDO MySQL (`config/db.php`), PHPMailer (`vendor/`), rule-based + Ollama + Gemini AI (`includes/AiEngine.php`, `includes/IntentEngine.php`, `includes/AdvisorEngine.php`, `includes/PeriodParser.php`), FCM Push (`includes/PushNotifier.php`).
  - Isolated test DB override via `STOCKSENSE_DB_NAME` environment variable.
  - Git repository: `C:\xampp\htdocs\StockSense_backend\.git`
- **Database**: MySQL / MariaDB (`10.4.24-MariaDB`), 27 tables + 19 migrations (`migrations/01_*.php` through `migrations/19_*.php`).

## 2. User Roles & Authentication
- **Owner (`role = "owner"`)**: Full access across Android and Web; authenticates with email/password (`auth/login.php`, `auth/signup.php`, `auth/forgot_password.php`, `auth/reset_password.php`) receiving a Bearer token stored in `tokens`.
- **Staff (`role = "staff"`)**: Web-only login (`auth/staff_login.php`) with username + 6-digit PIN (5 failed attempts trigger account lockout `429`). Accesses `staff/home.php`, `sales/create.php`, `sales/list.php`, `sales/summary.php`, `inventory/get_products.php`, `inventory/get_product_detail.php`, `reorder/orders.php`, `reorder/receive.php`, `staff/request_restock.php`. Cost prices, margins, dashboard, settings, staff CRUD, and AI are blocked with `403`.
