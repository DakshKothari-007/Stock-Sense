# ARCHITECTURE ANALYSIS — StockSense

## 1. System Topology
1. **Clients**:
   - **Web SPA (`StockSense_web`)**: React Router v7 -> `src/services/*` (`Axios` `apiClient`) -> `VITE_API_BASE_URL` -> PHP REST API.
   - **Android App (`StockSense`)**: Jetpack Compose UI -> `ViewModel` (`StateFlow`) -> `Repository` -> `Retrofit` `*ApiService` -> `NetworkClient` (`OkHttp` Bearer interceptor) -> PHP REST API.
2. **Backend (`StockSense_backend`)**:
   - Stateless Bearer-token JSON endpoints (`inventory/auth_helper.php`: `authenticateShopOwner()`, `requireOwner()`, `isStaffAuth()`).
   - Multi-tenant isolation: every SQL query scopes by `shop_owner_id = $shopId` (from `tokens`, never from client-supplied IDs).
   - Shared domain helpers in `includes/`: `BatchHelper.php` (FIFO batch deduction, nearest-batch sync, usable stock), `ExpiryHelper.php` (Asia/Kolkata date validation & status), `OfferHelper.php` & `ExpiryPlanner.php` (clearance offer schedules), `StockStatusHelper.php`, `IconClassifier.php`, `PeriodParser.php`, `PushNotifier.php`.
3. **AI & Messaging**:
   - `ai/chat.php` -> `AiEngine::chat()`: Fast Path -> Question Type (`AdvisorEngine` for advice -> Gemini -> Ollama -> rule fallback) -> Direct Data Path (`PeriodParser` + `AiTools` SQL) -> `IntentEngine` -> Model Path.
   - Cron jobs (`cron/daily_offers.php`, `cron/daily_expiry_alerts.php`, `cron/daily_summary.php`, `cron/weekly_digest.php`) run on schedule.
