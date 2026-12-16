# Verification Facts & Functional Test Results (measured by `verifier`)

Measured on clean build (`./scripts/reset-db.sh -y && ./mvnw -q clean package`) after `@backend` (#21), `@runtime` (#22), `@diagrams` (#24, #26), and `@ui` (#25) posted `[done]`.

## 1. Build & Packaging
- Command: `./mvnw -q clean package` (Maven Wrapper `3.3.2` → Apache Maven `3.9.9`, OpenJDK `21.0.13.1`)
- Clean build + 36 JUnit 5 tests + shaded fat JAR wall time: **10.24 s** (`scripts/test.sh` test-only run: **4.86 s**)
- Artifacts: `target/shoestore-app.jar` (~20 MB shaded fat JAR, main class `com.shoestore.App`), `target/shoestore-management-1.0.0.jar` (~4.1 MB)
- One-command scripts verified: `./run.sh`, `./scripts/setup.sh --force`, `./scripts/reset-db.sh -y`, `./scripts/test.sh` (+ `.bat` counterparts)
- Headless screenshot capture: `./run.sh --capture-screenshots /tmp/verify_shots` → **16 PNGs** (`1366×820`), all non-blank, zero clipped widgets, zero missing font glyphs; **8 design diagrams** in `docs/diagrams/*.png` (`1574 px` wide, 250 dpi @ 16 cm).

## 2. Java Source Size (`wc -l`)
- **Main (`src/main/java`)**: **65 files**, **23,320 lines**
  - `com.shoestore` (`App`): 1 file, 301 lines
  - `com.shoestore.config` (`DatabaseConnection`, `DatabaseInitializer`, `SampleDataSeeder`): 3 files, 1,122 lines
  - `com.shoestore.dao` (11 DAOs: `ActivityLogDao`, `AnalyticsDao`, `CategoryDao`, `CustomerDao`, `EmployeeDao`, `InvoiceDao`, `ProductDao`, `PromotionDao`, `StatisticsDao`, `StockImportDao`, `UserDao`): 11 files, 3,595 lines
  - `com.shoestore.model` (15 models/enums): 15 files, 1,539 lines
  - `com.shoestore.service` (`AprioriService`, `DiscountService`, `LoyaltyTier`, `RestockService`): 4 files, 556 lines
  - `com.shoestore.ui` (`LoginFrame`, `MainFrame`, `CustomerStoreFrame`): 3 files, 3,921 lines
  - `com.shoestore.ui.panel` (10 panels: `ProductPanel`, `CategoryPanel`, `InvoicePanel`, `StockImportPanel`, `CustomerPanel`, `PromotionPanel`, `EmployeePanel`, `StatisticsPanel`, `AnalyticsPanel`, `ActivityLogPanel`): 10 files, 7,756 lines
  - `com.shoestore.ui.dialog` (`BarcodeDialog`, `CustomerRegisterDialog`): 2 files, 538 lines
  - `com.shoestore.ui.component` (`ActionToolbar`, `TableExport`, `TealHeaderPanel`, `UiKit`, `UniformBadgeCellRenderer`, `VectorIcons`): 6 files, 1,486 lines
  - `com.shoestore.ui.theme` (`UiColors`, `UiFonts`): 2 files, 235 lines
  - `com.shoestore.util` (`Code128`, `FormatUtils`, `PasswordUtils`, `PermissionGuard`, `SessionManager`, `ShoeRenderer`, `ValidationUtils`, `XlsxWriter`): 8 files, 2,271 lines
- **Test (`src/test/java`)**: **10 files**, **1,578 lines**
- **Total Java (`main + test`)**: **75 files**, **24,898 lines**

## 3. UI Screens & Role Visibility
- Frames: **3** (`LoginFrame`, `MainFrame`, `CustomerStoreFrame` with 3 sub-views: Cửa hàng, Giỏ hàng & đặt hàng, Đơn mua & hồ sơ Shoe Perks)
- Dialogs: **2** standalone (`CustomerRegisterDialog`, `BarcodeDialog`) + modal CRUD/detail/receipt dialogs inside panels
- `MainFrame` sidebar panels: **10** for `ADMIN` (`ProductPanel`, `CategoryPanel`, `InvoicePanel`, `StockImportPanel`, `CustomerPanel`, `PromotionPanel` [ADMIN-only], `EmployeePanel`, `StatisticsPanel`, `AnalyticsPanel` [ADMIN-only, 2 tabs: Apriori & Gợi ý nhập hàng], `ActivityLogPanel`); **8** for `STAFF` (`PromotionPanel` and `AnalyticsPanel` omitted from sidebar and `CardLayout`).

## 4. Automated JUnit 5 Suite (Surefire XML)
| Test Class | Tests | Failures | Errors | Skipped | Time (s) |
| :--- | ---: | ---: | ---: | ---: | ---: |
| `com.shoestore.config.DatabaseSchemaAndSeedTest` | 4 | 0 | 0 | 0 | 0.404 |
| `com.shoestore.dao.InvoiceAndStockTransactionTest` | 4 | 0 | 0 | 0 | 0.730 |
| `com.shoestore.dao.PromotionLoyaltyAndAnalyticsDaoTest` | 4 | 0 | 0 | 0 | 0.569 |
| `com.shoestore.dao.SearchLikeEscapingAndCrudTest` | 3 | 0 | 0 | 0 | 0.335 |
| `com.shoestore.security.PasswordAndSessionSecurityTest` | 5 | 0 | 0 | 0 | 0.477 |
| `com.shoestore.security.RbacAndAuthorizationTest` | 3 | 0 | 0 | 0 | 0.289 |
| `com.shoestore.service.AprioriAndRestockServiceTest` | 3 | 0 | 0 | 0 | 0.008 |
| `com.shoestore.service.LoyaltyAndDiscountServiceTest` | 4 | 0 | 0 | 0 | 0.010 |
| `com.shoestore.util.Code128AndXlsxWriterTest` | 2 | 0 | 0 | 0 | 0.147 |
| `com.shoestore.util.ValidationAndFormatTest` | 4 | 0 | 0 | 0 | 0.016 |
| **TOTAL (10 classes)** | **36** | **0** | **0** | **0** | **2.985** |

## 5. Database Schema & Deterministic Seed (`SampleDataSeeder` / `database/schema_*.sql`)
- **Tables**: **11**; **Explicit custom indexes**: **6** (incl. partial unique `idx_products_barcode`); `PRAGMA foreign_keys = ON`, `journal_mode = WAL`, `PRAGMA foreign_key_check` = 0 errors; synced across `schema_sqlite.sql`, `schema_mysql.sql`, `schema_sqlserver.sql`.
- **Seed row counts per table**:
  | Table | Seed Rows | Notes |
  | :--- | ---: | :--- |
  | `employees` | 5 | `NV001`..`NV005` |
  | `customers` | 14 | `KH001`..`KH014` (4 Vàng, 4 Bạc, 6 Đồng; `KH002` Nguyễn Văn An: Bạc, `14.294.330` đ, `1.127` điểm) |
  | `users` | 4 | `admin` (`ADMIN`), `staff` (`STAFF`), `nam.le` (`STAFF`), `khachhang` (`CUSTOMER` → `KH002`), password `123456` |
  | `categories` | 6 | `DM001`..`DM005` giày dép + `DM006` Phụ Kiện Giày |
  | `products` | 21 | `SP001`..`SP014` giày + `SP015`..`SP021` phụ kiện; giá `49.000`–`3.490.000` đ; 4 SP tồn ≤ `reorder_level` (`SP007`, `SP009`, `SP011`, `SP015`); EAN-13 ASCII barcodes |
  | `promotions` | 6 | Đủ 3 loại: 3 đang hiệu lực (`KM001` giảm 10% `SP003`, `KM002` mua 2 tặng 1 `SP015`, `KM003` giảm 5% HĐ ≥ 3 triệu), 2 hết hạn, 1 đã tắt |
  | `stock_imports` | 7 | `PN001`..`PN007` từ 5 nhà cung cấp |
  | `stock_import_items` | 30 | Chi tiết 7 phiếu nhập |
  | `invoices` | 418 | Trong 90 ngày gần nhất (365 khách lẻ POS, 49 thành viên POS, 4 đơn online `KH002`); 418/418 khớp tuyệt đối quy tắc giảm giá & điểm lũy kế |
  | `invoice_items` | 811 | Chi tiết 418 hóa đơn |
  | `activity_logs` | 487 | Bản ghi kiểm toán gốc trong seed (`491` sau khi chạy `--capture-screenshots` có thêm 4 log đăng nhập/xuất) |

## 6. Analytics & Algorithm Verification on Seed
- **Apriori (`AprioriService.rulesFromDatabase(90, 0.05, 0.30)`)**: **418 transactions** in 90-day window → **18 association rules** (all `support` 5.50%–9.09%, `confidence` 34.85%–80.56%, `lift` 2.31–7.96; top rule `SP021 → SP006`: count 26, support 6.22%, confidence 74.29%, lift 7.96; `SP003 → SP015`: count 29, support 6.94%, confidence 74.36%, lift 4.20; `SP001 → SP015/SP016`: lift 2.73 / 2.43).
- **Restock (`RestockService.suggestFromDatabase(30, 14)`)**: **8 products** suggested (`SP017` +13, `SP015` +26, `SP019` +8, `SP009` +5, `SP007` +6, `SP016` +3, `SP008` +2, `SP011` +4), sorted by days-of-cover ascending.
- **Code 128B (`Code128`)**: `checksum("A") = 34`, `symbols("A") = [104, 33, 34, 106]`, 10-module quiet zone, rejects non-ASCII.
- **Excel `.xlsx` (`XlsxWriter` + `TableExport`)**: verified with Python `openpyxl 3.1.5`; single-sheet & 4-sheet `StatisticsPanel` workbook (`Tổng quan`, `Doanh thu theo ngày`, `Doanh thu theo tháng`, `Tồn kho thấp`) open without warnings; integer money/qty cells stored as numeric `int` (`#,##0`) and decimals as `float` (`#,##0.00`).

## 7. Functional Test Case Results (`TC01`–`TC34`, executed programmatically in `VerifierReportTcTest`)
| TC | Kết quả thực tế ghi nhận từ phiên chạy kiểm thử |
| :--- | :--- |
| `TC01` | Đạt – vào `MainFrame`, hiển thị đủ 10 mục (có Khuyến mãi & Phân tích) |
| `TC02` | Đạt – hiển thị 8 mục (ẩn Khuyến mãi & Phân tích), nút Thêm sản phẩm bị khóa |
| `TC03` | Đạt – mở `CustomerStoreFrame` gắn `KH002` Nguyễn Văn An (hạng Bạc, 1.127 điểm) |
| `TC04` | Đạt – trả về `null` và ghi bản ghi `LOGIN_FAILED` vào `activity_logs` |
| `TC05` | Đạt – tạo khách `KH015` (hạng Đồng, 0 điểm) và user `CUSTOMER` trong 1 giao dịch |
| `TC06` | Đạt – lưu sản phẩm mới (`id=22`), tự gán barcode `8936000000022` |
| `TC07` | Đạt – quét `8936000000011` + Enter khớp `SP001` (`SL=1`), xóa trắng ô quét |
| `TC08` | Đạt – quét lại `SP001` tăng `SL` lên 2, thành tiền `1.960.000` đ, không tách dòng |
| `TC09` | Đạt – giỏ có `SP001` hiển thị gợi ý `[SP015, SP016]`, loại trừ `SP001` trong giỏ |
| `TC10` | Đạt – KM dòng `SP003` (`10% × 3.290.000`) giảm đúng `329.000` đ |
| `TC11` | Đạt – 3 đôi `SP015` (Mua 2 tặng 1) tặng 1 đôi, giảm đúng `180.000` đ |
| `TC12` | Đạt – HĐ gốc `3.290.000` đ: trừ KM SP `329.000` đ còn `2.961.000` đ, giảm thêm 5% HĐ = `148.050` đ |
| `TC13` | Đạt – `KH002` (hạng Bạc 3%) mua `980.000` đ được giảm hạng `29.400` đ; Vàng giảm 5% |
| `TC14` | Đạt – đổi 200 điểm (`-20.000` đ), phải trả `920.600` đ, tích `+92` điểm, cộng `total_spent` chuẩn xác |
| `TC15` | Đạt – lưu HĐ `HD419`, tồn `SP001` giảm 1, sinh biên lai đủ dòng chiết khấu |
| `TC16` | Đạt – tạo phiếu nhập `PN008`, tồn `SP011` tăng từ 2 lên 12, cập nhật giá nhập |
| `TC17` | Đạt – `AnalyticsPanel` thẻ 1 khai phá 18 luật kết hợp (`Lift` 2,31–7,96) |
| `TC18` | Đạt – `AnalyticsPanel` thẻ 2 liệt kê 8 sản phẩm cần nhập theo ngày đủ hàng tăng dần |
| `TC19` | Đạt – nhập theo gợi ý `SP017` (`+13`), tồn tăng từ 9 lên 22 |
| `TC20` | Đạt – kết xuất lưới 3×3 tem `SP001` ra PNG (`49.220` bytes), `checksum("A") = 34` |
| `TC21` | Đạt – ghi workbook 4 sheet (`5.349` bytes), mở bằng `openpyxl` kiểu số nguyên vẹn |
| `TC22` | Đạt – tạo đơn cổng khách `HD420` cho `KH002`, trừ kho `SP002` và đổi 100 điểm |
| `TC23` | Đạt – mua 3 đôi `SP011` (tồn 2) bị chặn, tồn kho giữ nguyên 2 |
| `TC24` | Đạt – bán hết 2 đôi `SP011` đưa tồn về 0, bị loại khỏi danh sách gợi ý mua kèm |
| `TC25` | Đạt – 2 luồng cùng mua 1 đôi `SP011` cuối: 1 commit, 1 rollback, tồn cuối = 0 |
| `TC26` | Đạt – 2 luồng cùng đổi hết 400 điểm của `KH001`: 1 thành công, 1 rollback, điểm không âm |
| `TC27` | Đạt – tổng giảm vượt tiền hàng bị chặn từng bước, `payable` dừng ở `0` đ |
| `TC28` | Đạt – với `X=3, Y=2` và SL `{3, 4, 5, 10}`, số đơn vị miễn phí = `{0, 0, 2, 4}` |
| `TC29` | Đạt – `PromotionDao.findActive` chỉ trả 3/6 KM đang hiệu lực, loại 2 KM hết hạn và 1 KM tắt |
| `TC30` | Đạt – `Code128.isEncodable("GIÀY-ĐẸP") = false`, ném `IllegalArgumentException` |
| `TC31` | Đạt – gán trùng barcode `SP001` cho `SP004` bị chặn bởi `UNIQUE` index `idx_products_barcode` |
| `TC32` | Đạt – phiên `STAFF` gọi `ProductDao.insert` và `PromotionDao.insert` đều ném `IllegalStateException` |
| `TC33` | Đạt – phiên `CUSTOMER` (`KH002`) bị chặn đọc đơn `KH001` và bị chặn truyền `manualDiscount > 0` |
| `TC34` | Đạt – tìm kiếm `"' OR '1'='1"` và `"100%"` trả 0 dòng, không rò dữ liệu |

## 8. Final Report & `DIA_CD_NOP_BAI/` Packaging Sign-off
- **Report (`BaoCao_KyNangNgheNghiep_QuanLyCuaHangGiayDep.{docx,pdf}`)**: **91 A4 pages** (2 unnumbered double-bordered covers + numbered pages `1..89` starting at `LỜI CẢM ƠN`), margins `2 / 2 / 3 / 2 cm`, Times New Roman `13 pt`, line spacing `1.5`. Cover metadata verified (`TRẦN CHÍ HÀO`, `MSSV: 236741`, `LỚP: DH24KPM01`, `ThS. Bùi Thị Diễm Trinh`); real TOC + `Danh mục bảng` (34 tables) + `Danh mục hình` (24 figures: 8 diagrams + 16 fresh screenshots) refreshed via LibreOffice UNO; 49 Java class names, `Bảng 4.13` methods, code excerpts, measured LOC/test/seed numbers, and `TC01..TC34` actual results verified 100% consistent with code; zero marketing clichés, zero unrendered markdown/backticks (`review_report.py` = 0 issues).
- **`DIA_CD_NOP_BAI/` submission package**:
  - `1_BaoCao_Word/`: byte-identical (`cmp -s`) to root `BaoCao_KyNangNgheNghiep_QuanLyCuaHangGiayDep.{docx,pdf}`; stale report removed.
  - `2_SourceCode/`: `diff -rq` clean match with `src/`, `database/`, `scripts/`, `pom.xml`, `mvnw`, `README.md`, `run.{sh,bat}`; no `target/` build clutter.
  - `3_CSDL_SQL/`: `diff -rq` clean match with `database/schema_{sqlite,mysql,sqlserver}.sql` + freshly seeded 11-table `shoestore.db` (0 `-wal`/`-shm` leftovers).
  - `4_PhanMem_ChayNgay_Desktop/`: byte-identical `shoestore-app.jar` (~20 MB), fresh `shoestore.db`, `Chay_Phan_Mem_Linux.sh` (`+x`), `Chay_Phan_Mem_Windows.bat`.
  - `HUONG_DAN_CHAY.txt`: updated with Java 21 requirements, 1-command launchers, reset/test commands, and demo accounts.
