# Phần mềm Quản lý Cửa hàng Giày Dép

Ứng dụng desktop quản lý bán hàng và cổng mua sắm cho cửa hàng giày dép, phát triển bằng **Java 21 LTS**, **Java Swing + FlatLaf 3.5.2 + MigLayout 11.4**, sử dụng CSDL nhúng **SQLite** (chế độ WAL, bật khóa ngoại mặc định). Hỗ trợ **Windows 10/11** (nền tảng chính) và **Linux / macOS**.

---

## 1. Yêu cầu môi trường

- **Windows 10 / 11 (64-bit / ARM64) — không cần cài trước Java hay Maven**:
  - `setup.bat` tự động kiểm tra JDK 21 trên máy; nếu máy chưa có JDK 21, script tự tải bản **Portable Eclipse Temurin JDK 21** vào `.tools\jdk` bằng PowerShell (không cần quyền Administrator), biên dịch qua **Maven Wrapper** (`mvnw.cmd`) và khởi tạo sẵn CSDL `shoestore.db`.
  - Lần cài đặt đầu tiên cần kết nối Internet để tải Portable JDK 21 (nếu chưa có) và Maven 3.9.9 / thư viện phụ thuộc; các lần chạy sau hoạt động hoàn toàn ngoại tuyến.
- **Linux / macOS**: cần **JDK 21+** (ví dụ `openjdk-21-jdk`); không cần cài sẵn Maven (`./mvnw`) hay hệ quản trị CSDL rời.

---

## 2. Cài đặt và chạy trên Windows (quy trình 2 tệp ở thư mục gốc)

Tại thư mục gốc dự án có đúng **2 tệp khởi chạy chính cho Windows**:

1. **`setup.bat`** — **Cài đặt lần đầu** (nhấp đúp trong File Explorer hoặc chạy trong Command Prompt / PowerShell):
   - Phát hiện JDK 21+ sẵn có hoặc tự tải Portable Temurin JDK 21 vào `.tools\jdk`.
   - Biên dịch và đóng gói `target\shoestore-app.jar` bằng `mvnw.cmd`.
   - Khởi tạo CSDL `shoestore.db` với 11 bảng và bộ dữ liệu mẫu 90 ngày.
2. **`run.bat`** — **Mở phần mềm** (nhấp đúp trong File Explorer hoặc chạy từ bất kỳ thư mục làm việc nào):
   - Ưu tiên dùng `.tools\jdk` (nếu có) hoặc Java 21 hệ thống; nếu chưa có bản build `target\shoestore-app.jar` thì tự gọi `setup.bat` trước khi mở giao diện.

```bat
REM 1. Cai dat lan dau (hoac nhap dup setup.bat trong Explorer)
setup.bat

REM 2. Khoi dong phan mem (hoac nhap dup run.bat trong Explorer)
run.bat

REM Cac lenh phu tro trong scripts\ (tuy chon):
scripts\reset-db.bat -y     & REM Xoa shoestore.db de nap lai du lieu mau sach
scripts\test.bat            & REM Chay toan bo bo kiem thu JUnit 5
mvnw.cmd -B clean package   & REM Bien dich sach + chay kiem thu + dong goi Fat JAR
```

### Linux / macOS

```bash
./scripts/setup.sh          # Kiem tra JDK 21, build target/shoestore-app.jar va khoi tao shoestore.db
./run.sh                    # Khoi dong phan mem (tu build neu chua co JAR)
./scripts/reset-db.sh -y    # Xoa shoestore.db (-wal/-shm) de nap lai du lieu mau
./scripts/test.sh           # Chay toan bo bo kiem thu JUnit 5
./mvnw -q clean package     # Bien dich sach, chay kiem thu va dong goi Fat JAR
```

---

## 3. Tài khoản đăng nhập mặc định

Tất cả tài khoản mẫu dùng chung mật khẩu `123456` (lưu trong CSDL ở dạng băm `SHA-256` kèm `salt`):

| Tài khoản | Mật khẩu | Vai trò | Hồ sơ liên kết | Quyền hạn chính |
| :--- | :--- | :--- | :--- | :--- |
| `admin` | `123456` | `ADMIN` | `NV001` — Trần Minh Quân | Toàn quyền quản trị, nhập kho, khuyến mãi, phân tích Apriori & gợi ý nhập hàng, nhân sự, nhật ký |
| `staff` | `123456` | `STAFF` | `NV002` — Trần Thị Mai Anh | Bán hàng POS, quản lý khách hàng, tra cứu sản phẩm/danh mục/thống kê (chặn ghi dữ liệu quản trị ở cả UI và DAO) |
| `nam.le` | `123456` | `STAFF` | `NV003` — Lê Hoàng Nam | Nhân viên bán hàng POS (tương tự `staff`) |
| `khachhang` | `123456` | `CUSTOMER` | `KH002` — Nguyễn Văn An | Cổng mua sắm trực tuyến: lọc sản phẩm, giỏ hàng, áp khuyến mãi/hạng/điểm, đặt đơn và xem lịch sử đơn cá nhân |

Khách hàng mới cũng có thể tự đăng ký tài khoản trực tiếp tại màn hình **Đăng nhập**.

---

## 4. Các chức năng chính

- **Phân quyền 3 vai trò (`ADMIN`, `STAFF`, `CUSTOMER`) & kiểm toán phiên làm việc**: kiểm tra quyền tại cả giao diện lẫn tầng DAO (`PermissionGuard`, `SessionManager`); tự động từ chối tài khoản bị khóa hoặc nhân viên đã nghỉ việc; ghi nhật ký thao tác vào `activity_logs`.
- **Quản lý sản phẩm, danh mục & mã vạch Code 128 (`ProductPanel`, `CategoryPanel`, `BarcodeDialog`, `Code128`)**: quản lý giày dép và phụ kiện, ngưỡng đặt hàng lại (`reorder_level`), tự sinh mã vạch 13 chữ số chuẩn ASCII, xem và in nhãn mã vạch Code 128B.
- **Bán hàng tại quầy POS (`InvoicePanel`, `InvoiceDao`)**:
  - Quét hoặc nhập mã sản phẩm / mã vạch + `Enter` để thêm nhanh vào giỏ.
  - Gợi ý sản phẩm mua kèm trực tiếp trên màn hình POS dựa trên luật kết hợp Apriori (loại trừ mặt hàng đã có trong giỏ hoặc hết hàng).
  - Thanh toán trong một giao dịch JDBC nguyên tử (`BEGIN IMMEDIATE` → kiểm tra & trừ tồn kho có điều kiện → ghi hóa đơn → cập nhật điểm/chi tiêu có điều kiện → `COMMIT` / `ROLLBACK`).
- **Khuyến mãi, hạng thành viên & điểm tích lũy (`PromotionPanel`, `DiscountService`, `LoyaltyTier`)**:
  - 3 loại chương trình khuyến mãi: giảm `%` theo sản phẩm (`PRODUCT_PERCENT`), mua `X` tặng `Y` (`BUY_X_GET_Y`), giảm `%` trên hóa đơn đạt ngưỡng (`INVOICE_PERCENT`).
  - 3 hạng thành viên theo tổng chi tiêu tích lũy trước hóa đơn: **Đồng** (`< 5.000.000 đ`, `0%`), **Bạc** (`≥ 5.000.000 đ`, `3%`), **Vàng** (`≥ 15.000.000 đ`, `5%`).
  - Thứ tự tính giảm giá cố định tại máy chủ: **Khuyến mãi → Hạng thành viên → Giảm giá thủ công → Đổi điểm tích lũy** (`1 điểm = 100 đ`, tích `floor(phải trả / 10.000)` điểm, tổng phải trả không bao giờ âm).
- **Phân tích gợi ý mua kèm Apriori & gợi ý nhập hàng (`AnalyticsPanel`, `AprioriService`, `RestockService`)**:
  - Khai phá luật kết hợp `A → B` với các chỉ số `support`, `confidence`, `lift` trên cửa sổ ngày và ngưỡng cấu hình được (mặc định 90 ngày, `support ≥ 5%`, `confidence ≥ 30%`).
  - Gợi ý số lượng cần nhập dựa trên tốc độ bán trung bình `v = bán_N_ngày / N`, số ngày đủ bán `stock / v` và ngưỡng `reorder_level`.
- **Nhập kho, khách hàng, nhân viên, thống kê & nhật ký (`StockImportPanel`, `CustomerPanel`, `EmployeePanel`, `StatisticsPanel`, `ActivityLogPanel`)**: quản lý phiếu nhập từ nhà cung cấp, hồ sơ hạng/điểm khách hàng, tài khoản nhân viên, biểu đồ doanh thu theo ngày/tháng và cảnh báo tồn kho thấp.
- **Xuất Excel `.xlsx` & In / xuất PDF (`XlsxWriter`, `TableExport`)**: tự sinh tệp OOXML `.xlsx` (giữ nguyên kiểu số cho cột tiền/số lượng/tỷ lệ) và hỗ trợ in bảng / lưu PDF từ các màn hình danh sách, thống kê và phân tích.
- **Cổng mua sắm khách hàng (`CustomerStoreFrame`)**: duyệt danh mục, lọc theo thương hiệu/kích cỡ/khoảng giá, xem trước ưu đãi khuyến mãi + hạng + đổi điểm trong giỏ hàng, đặt đơn và quản lý hồ sơ cá nhân.

---

## 5. Cơ sở dữ liệu & dữ liệu mẫu

- Lược đồ gồm **11 bảng**: `employees`, `customers`, `users`, `categories`, `products`, `promotions`, `invoices`, `invoice_items`, `stock_imports`, `stock_import_items`, `activity_logs`.
- Bộ nạp dữ liệu mẫu tất định (`SampleDataSeeder`, hạt giống cố định, mốc ngày tính tương đối theo ngày hiện tại) tạo sẵn:
  - 5 nhân viên, 14 khách hàng trải đều 3 hạng Đồng/Bạc/Vàng, 4 tài khoản đăng nhập.
  - 6 danh mục (5 dòng giày dép + danh mục **Phụ Kiện Giày**), 21 sản phẩm có mã vạch EAN-13 và ngưỡng tồn kho tối thiểu.
  - 6 chương trình khuyến mãi thuộc đủ 3 loại (đang hiệu lực, đã hết hạn và đang tạm tắt).
  - 7 phiếu nhập kho từ 5 nhà cung cấp, 418 hóa đơn (bán tại quầy và đặt qua cổng khách hàng) trải trong 90 ngày gần nhất với các mẫu mua kèm có chủ đích, cùng nhật ký hoạt động tương ứng.
- Thư mục `database/` cung cấp kịch bản DDL + dữ liệu mẫu đồng bộ cho 3 hệ quản trị: `schema_sqlite.sql`, `schema_mysql.sql`, `schema_sqlserver.sql`.

---

## 6. Cấu trúc thư mục

```text
.
├── setup.bat                   # Cài đặt lần đầu trên Windows (tự tải Portable JDK 21, build JAR, tạo CSDL)
├── run.bat, run.sh             # Khởi chạy phần mềm trên Windows / Linux
├── pom.xml                     # Cấu hình Maven (Java 21, FlatLaf, MigLayout, SQLite JDBC, JUnit 5, Shade JAR)
├── mvnw, mvnw.cmd, .mvn/       # Maven Wrapper (biên dịch không cần cài Maven trước)
├── scripts/                    # Script phụ trợ: common, install-jdk.ps1, reset-db, test, package-submission
├── database/                   # Kịch bản SQL cho SQLite, MySQL và SQL Server
├── src/
│   ├── main/java/com/shoestore/
│   │   ├── App.java            # Điểm vào ứng dụng & chế độ chụp ảnh màn hình tự động
│   │   ├── config/             # Kết nối SQLite WAL, khởi tạo bảng/chỉ mục và nạp dữ liệu mẫu
│   │   ├── model/              # Thực thể nghiệp vụ (Product, Invoice, Customer, Promotion...)
│   │   ├── dao/                # Truy cập dữ liệu JDBC, giao dịch bán hàng/nhập kho, kiểm tra quyền
│   │   ├── service/            # AprioriService, RestockService, DiscountService, LoyaltyTier
│   │   ├── ui/                 # LoginFrame, MainFrame, CustomerStoreFrame, các panel & dialog
│   │   └── util/               # Code128, XlsxWriter, PasswordUtils, ValidationUtils, FormatUtils...
│   ├── main/resources/         # Phông chữ Noto Sans và hình ảnh sản phẩm (giày dép + phụ kiện)
│   └── test/java/com/shoestore/# Bộ kiểm thử tự động JUnit 5
└── docs/                       # Sơ đồ thiết kế, ảnh chụp màn hình và mã nguồn sinh báo cáo
```
