# ĐẶC TẢ THIẾT KẾ GIAO DIỆN & KIẾN TRÚC HỆ THỐNG
## ĐỀ TÀI: HỆ THỐNG QUẢN LÝ CỬA HÀNG GIÀY DÉP (SHOESTORE MANAGEMENT SYSTEM)

- **Nền tảng mục tiêu:** Ứng dụng Desktop đa nền tảng (Windows & Linux)
- **Công nghệ giao diện:** Java SE 21 + Java Swing + FlatLaf 3.5.2 (Modern Flat Look & Feel) + MigLayout 11.4 + Custom Java2D Anti-Aliased Rendering + Bundled Noto Sans Typography + Real Studio Product Photography
- **Cơ sở dữ liệu:** SQL chuẩn hóa 3NF gồm **10 bảng tiếng Anh** (SQLite 3 nhúng chạy ngay `shoestore.db`, tương thích 100% với MySQL 8.x và Microsoft SQL Server)
- **Độ phân giải chuẩn (Desktop Canvas):** `1366 × 820 px` và tương thích hoàn toàn trên laptop `1280 × 720 px` (MainFrame), `980 × 620 px` (LoginFrame)
- **Ngôn ngữ hiển thị giao diện (UI Text):** 100% Tiếng Việt rõ ràng, chuẩn thuật ngữ nghiệp vụ bán lẻ giày dép, loại bỏ hoàn toàn dấu ngoặc đơn dư thừa trong mọi chuỗi hiển thị
- **Chuẩn mã nguồn (Clean Code Standard):** 100% định danh tiếng Anh cho tên bảng SQL, cột SQL, package, class, method và biến Java; không bình luận thừa; không `System.out.println`; xử lý ngoại lệ tập trung tại tầng DAO; bộ kiểm thử JUnit 5 trong `src/test/java/` (6 lớp, 22 test) xác nhận tính đúng đắn tại tầng logic.

---

## 1. ĐỊNH DANH HỆ THỐNG THIẾT KẾ & ĐỊNH HƯỚNG MỸ THUẬT

### 1.1. Thông tin cấu hình Hệ thống Thiết kế
| Thuộc tính | Giá trị cấu hình |
| :--- | :--- |
| **Đội ngũ thiết kế** | `ShoeStore Design Team` |
| **Tài liệu Thiết kế Chuẩn** | `He Thong Quan Ly Cua Hang Giay Dep - Heritage Navy Design System` |
| **Kiến trúc Trình bày** | Heritage Navy `#1B365D` – Steel Blue `#6C8AB5` – Porcelain White `#FFFFFF` – Ice Gray `#F3F5F9` |
| **Trạng thái hoàn thiện** | Đã chuẩn hóa toàn bộ bảng màu **Heritage Navy (`#1B365D`) – Steel Blue (`#6C8AB5`) – Trắng Sứ (`#FFFFFF`) – Xám Băng (`#F3F5F9`)**, loại bỏ hoàn toàn màu đen thuần `#000000` và xóa sạch nhãn viên thuốc màu pastel xanh/hồng/vàng (thay bằng chấm tròn `6px` + chữ trực tiếp trên nền trắng qua `UniformBadgeCellRenderer`), tích hợp bộ phông `Noto Sans` đầy đủ 4 độ đậm (`UiFonts`), thuật toán tách nền studio sắc nét 4 bước alpha-matting cho 14 ảnh giày (`ShoeRenderer`), bảo mật mật khẩu SHA-256 kèm salt ngẫu nhiên 16 byte (`SecureRandom`), phiên đăng nhập xác thực trực tiếp từ CSDL (`SessionManager.isSessionValid()`), thoát ký tự đại diện LIKE (`ValidationUtils.escapeLikePattern`), `PRAGMA journal_mode = WAL`, chế độ xem trước cửa hàng an toàn (`CustomerStoreFrame(previewMode=true)`), hộp thoại xác nhận Heritage Navy tùy chỉnh (thay thế `JOptionPane`), bộ kiểm thử JUnit 5 (`src/test/java/`, 6 lớp, 22 test) và bố cục Master-Detail quản lý sản phẩm cùng chi tiết đơn mua trực quan trên cả `1366 × 820` và `1280 × 720`. |

### 1.2. Định hướng Mỹ thuật & Nguyên tắc Thiết kế Giao diện (HCI Desktop)
Giao diện của **Hệ thống Quản lý Cửa hàng Giày Dép** áp dụng hệ màu **Heritage Navy & Ice Gray** trên nền Trắng Sứ (`#FFFFFF`) và Xám Băng (`#F3F5F9` / `#F7F8FA`) — loại bỏ hoàn toàn màu đen thuần `#000000` và các huy hiệu nền pastel:

1. **Thanh tiêu đề phân vùng & Thẻ nội dung (`TealHeaderPanel`):**
   - Thanh tiêu đề phân vùng nền trắng `#FFFFFF`, viền mảnh `1px #E2E6EE`, không dùng vạch màu trang trí dư thừa, chữ tiêu đề `#16263E` kết hợp chữ phụ `#4A5B75`.
   - Khung xem trước hình ảnh đôi giày (`ShoeRenderer.createProductImageIcon`) sử dụng thuật toán tách nền biên theo gradient màu sắc trên 14 ảnh studio thực tế (`images/shoes/sp001.png` .. `sp014.png`) hoặc ảnh người dùng chọn từ máy (`data/product-images/`), hiển thị đồng nhất trên nền `#F3F5F9` cũng như tách nền nổi trên banner `#1B365D`.
   - Bố cục **Quản lý Sản phẩm chia hai vùng Master-Detail** (bảng sản phẩm 8 cột kèm ảnh thu nhỏ & lọc nhanh theo dòng giày bên trái; khung kiểm tra thông số, ảnh lớn, chip mã sản phẩm và nút thao tác bên phải) và **Bán hàng POS chia đôi (`58% : 42%`)** tính tiền thừa tức thời.

2. **Thanh điều hướng bên trái (`MainFrame` Sidebar `230px`) & Thanh công cụ (`ActionToolbar`):**
   - Sidebar nền Xám Băng `#F3F5F9`, phía trên là biểu trưng quản trị kèm thẻ vai trò viền mảnh `#6C8AB5` và khối thông tin người dùng đang đăng nhập (`Trần Minh Quân` — `Quản lý` hoặc `Trần Thị Mai Anh` — `Nhân viên`), mục đang chọn hiển thị thẻ trắng `#FFFFFF` kèm vạch nhấn trái `#1B365D`, dưới cùng là nút `Đăng xuất` viền `#CBD3E1` trên nền trắng `#FFFFFF`.
   - `ActionToolbar` phân cấp rõ ràng (`arc: 6`): nút chính (`Thêm mới`) nền đặc `#1B365D` chữ trắng; các nút phụ (`Sửa`, `Chi tiết`, `Làm mới`) nền trắng `#FFFFFF` viền `#CBD3E1`; nút xóa dùng biểu tượng thùng rác sắc đỏ trầm `#B91C1C` trên nền trắng `#FFFFFF`.

3. **Chỉ báo Trạng thái Dạng Chấm (`UniformBadgeCellRenderer`) & Dashboard:**
   - Thành phần `UniformBadgeCellRenderer` không vẽ nền hộp hay viền pastel; chỉ vẽ chấm tròn khử răng cưa kích thước `6px` kèm chữ đậm `12.5pt` trực tiếp trên nền hàng trắng `#FFFFFF`: `#1B365D` (`Đang bán`, `Hoàn tất`, `Đang làm việc`, `Quản lý`, `Đăng nhập`), `#526D96` (`Tồn thấp`, `Sắp hết`, `Tạm nghỉ`, `Nhân viên`, `Khách hàng`, `Cập nhật`), và `#B91C1C` (`Nhập gấp`, `Hết hàng`, `Ngừng bán`, `Đã nghỉ việc`, `Xóa bỏ`, `Sai mật khẩu`).
   - **4 thẻ KPI đồng nhất (`sg kpi`)** với hốc biểu tượng `#F3F5F9` viền `1px #E2E6EE` và biểu tượng `#1B365D`.
   - Biểu đồ cột `#6C8AB5` nổi bật cột gần nhất `#1B365D` kết hợp đường xu hướng `#5A524C` trong `StatisticsPanel` và bảng `Cảnh báo tồn kho thấp`.

---

## 2. HỆ THỐNG DESIGN TOKENS (BẢNG MÀU HERITAGE NAVY & ICE GRAY)

### 2.1. Bảng màu chuẩn (`UiColors.java` Mapping)

| Tên Token | Hằng số Java (`UiColors`) | Mã Hex | RGB (0–255) | Vai trò sử dụng trong Giao diện |
| :--- | :--- | :--- | :--- | :--- |
| `brand/primary` | `PRIMARY` / `STATUS_ACTIVE` | `#1B365D` | `27, 54, 93` | Màu thương hiệu chính: Hero Banner, màn hình Đăng nhập trái, nút chính, nút Giỏ hàng, ảnh đại diện, cột biểu đồ nổi bật và chấm trạng thái hoạt động |
| `brand/primary-dark` | `PRIMARY_DARK` | `#122644` | `18, 38, 68` | Trạng thái nhấn/hover nút chính và điểm đầu dải chuyển sắc |
| `brand/steel-blue` | `STEEL_BLUE` | `#6C8AB5` | `108, 138, 181` | Cột biểu đồ doanh thu thông thường và viền nhãn phân hệ quản trị |
| `surface/card-bg` | `CARD_BG` | `#FFFFFF` | `255, 255, 255` | Nền trắng sứ cho thẻ nội dung, bảng dữ liệu, thanh tìm kiếm và ô nhập liệu |
| `surface/workspace-bg` | `WORKSPACE_BG` | `#F7F8FA` | `247, 248, 250` | Nền tổng thể vùng làm việc trung tâm |
| `surface/subtle-inset` | `SUBTLE_INSET` / `SIDEBAR_BG` | `#F3F5F9` | `243, 245, 249` | Nền thanh điều hướng trái, khung ảnh giày, thanh thành viên và hốc biểu tượng KPI |
| `surface/table-header` | `TABLE_HEADER_BG` | `#F4F6FA` | `244, 246, 250` | Nền tiêu đề cột của toàn bộ bảng `JTable` |
| `border/subtle` | `BORDER` | `#E2E6EE` | `226, 230, 238` | Đường viền mảnh `1px` bao quanh thẻ, khung ảnh và phân cách hàng bảng |
| `text/primary` | `TEXT_PRIMARY` | `#16263E` | `22, 38, 62` | Chữ chính (thay thế hoàn toàn màu đen thuần `#000000`) |
| `text/muted` | `TEXT_MUTED` | `#4A5B75` | `74, 91, 117` | Chữ phụ, tiêu đề cột, thông số phụ và chú thích biểu đồ |
| `status/low-stock` | `STATUS_LOW_STOCK` | `#526D96` | `82, 109, 150` | Chấm trạng thái tồn thấp, sắp hết hàng, tạm nghỉ, nhân viên, khách hàng |
| `status/urgent` | `STATUS_URGENT` | `#B91C1C` | `185, 28, 28` | Chấm trạng thái `Nhập gấp`, `Hết hàng`, `Ngừng bán`, số tồn `<= 5` và biểu tượng xóa |

### 2.2. Hệ thống Chữ (`UiFonts.java`) & Quy chuẩn Kích thước
- **Phông chữ nhúng Unicode Tiếng Việt:** Đóng gói 4 tệp `NotoSans-Regular.ttf`, `NotoSans-Medium.ttf`, `NotoSans-SemiBold.ttf`, `NotoSans-Bold.ttf` trong `src/main/resources/fonts/` (`defaultFont = 13.5pt`, tăng nhẹ tracking `+0.010..0.014` giúp ký tự có dấu Tiếng Việt thoáng rõ).
- **Cửa sổ chính (`MainFrame`):** Mặc định `1366 × 820 px`, tối thiểu `1160 × 680 px`, hiển thị không cắt chữ tại `1280 × 720 px`.
- **Độ bo góc FlatLaf:** `arc = 6 px` cho nút bấm và ô nhập liệu, `arc = 8 px` cho nút menu đang chọn; mọi bảng dữ liệu dùng chiều cao hàng chuẩn `40 px` (hoặc `54 px` với bảng có ảnh thu nhỏ).

---

## 3. ĐẶC TẢ CHI TIẾT 12 MÀN HÌNH GIAO DIỆN (100% TIẾNG VIỆT, ZERO PARENTHESES)

### 3.1. Màn hình 01: Đăng nhập & Đăng ký Khách hàng (`LoginFrame.java`, `CustomerRegisterDialog.java` — `01_login.png`)
- **Bố cục 2 cột (`46% : 54%`):** Cột trái nền Heritage Navy (`#132847 -> #1B365D`) kèm ảnh giày sneaker trắng tách nền đặt trên bục đá sáng, 3 dòng tóm tắt nghiệp vụ và nút trắng bo tròn viên thuốc **`Vào cửa hàng mua sắm ngay`**; cột phải (`#F7F8FA` + thẻ trắng `#FFFFFF`) chứa biểu mẫu `Tên đăng nhập`, `Mật khẩu`, nút `#1B365D` **`Đăng nhập`**, 3 nút điền nhanh tài khoản kiểm thử và nút mở hộp thoại `CustomerRegisterDialog`.

### 3.2. Khung Cửa sổ Chính & Thanh Điều hướng (`MainFrame.java`)
- **Thanh tiêu đề trên cùng & Left Sidebar (`230px` nền `#F3F5F9`):** Biểu trưng quản trị kèm thẻ `ADMIN` / `STAFF`, khối người dùng đang đăng nhập, 8 mục điều hướng chức năng (mục đang chọn nền trắng `#FFFFFF` có vạch nhấn trái `3.5px #1B365D`), nút **`Xem Cửa Hàng`** và **`+ Thêm sản phẩm`** trên thanh tiêu đề cùng nút **`Đăng xuất`** ở chân Sidebar.

### 3.3. Màn hình 02: Quản lý Sản phẩm Giày Dép (`ProductPanel.java` — `02_products.png`)
- **Bố cục Master-Detail:** Cột trái chứa 5 thẻ lọc nhanh (`Tất cả • 14`, `Chạy bộ`, `Sneaker`, `Giày da`, `Sắp hết hàng`), nút `Làm mới`, ô tìm kiếm, bộ lọc danh mục và bảng 8 cột (`Ảnh`, `Sản phẩm` 2 dòng Tên + Mã/Màu, `Danh mục`, `Thương hiệu`, `Cỡ`, `Giá bán`, `Tồn` tô đỏ `#B91C1C` khi `<= 5`, `Trạng thái` chấm `6px`); cột phải cố định `306px` hiển thị khung `Chi tiết sản phẩm` kèm chip mã `SPxxx`, ảnh lớn `#F3F5F9`, danh sách thông số kẻ mảnh và nhóm nút `Chỉnh sửa` (`#1B365D`), `Chi tiết` và nút xóa.

### 3.4. Màn hình 03: Quản lý Danh mục & Thương hiệu (`CategoryPanel.java` — `03_categories.png`)
- Hiển thị thanh công cụ `ActionToolbar`, khung chi tiết danh mục kẻ đáy mảnh và bảng 5 danh mục (`DM001`..`DM005`).

### 3.5. Màn hình 04: Quản lý Hóa đơn & Bán hàng POS (`InvoicePanel.java` — `04_invoices_pos.png`)
- Chia đôi Tab `1. Lập hóa đơn bán hàng` và Tab `2. Danh sách & lịch sử hóa đơn`; tự động tính tiền thừa và trừ tồn kho nguyên tử trong giao dịch SQLite.

### 3.6. Màn hình 05: Quản lý Nhập hàng vào Kho (`StockImportPanel.java` — `05_stock_imports.png`)
- Cho phép `ADMIN` lập phiếu nhập kho từ nhà cung cấp, cập nhật giá nhập mới và cộng dồn tồn kho nguyên tử.

### 3.7. Màn hình 06: Quản lý Khách hàng (`CustomerPanel.java` — `06_customers.png`)
- Quản lý hồ sơ khách hàng cho cả `ADMIN` và `STAFF`, kiểm tra định dạng SĐT Việt Nam và bảo vệ ràng buộc khóa ngoại.

### 3.8. Màn hình 07: Quản lý Nhân viên (`EmployeePanel.java` — `07_employees.png`)
- Cột `Trạng thái` dùng chấm tròn `6px` (`Đang làm việc` `#1B365D`, `Tạm nghỉ` `#526D96`, `Đã nghỉ việc` `#B91C1C`); tự động khóa tài khoản liên kết khi nhân viên nghỉ việc.

### 3.9. Màn hình 08: Thống kê Doanh thu & Cảnh báo Tồn kho (`StatisticsPanel.java` — `08_statistics.png`)
- **4 thẻ KPI đồng kích thước (`sg kpi`)** với hốc icon `#F3F5F9`; biểu đồ cột Steel Blue `#6C8AB5` nổi bật cột gần nhất `#1B365D` kèm đường xu hướng `#5A524C`; biểu đồ thanh ngang theo tháng `#1B365D`; bảng `Cảnh báo tồn kho thấp` với chữ cảnh báo `#B91C1C` và chấm trạng thái `Nhập gấp` / `Tồn thấp`.

### 3.10. Màn hình 09: Nhật ký Hoạt động & Lịch sử Tương tác (`ActivityLogPanel.java` — `09_activity_logs.png`)
- **4 thẻ KPI kiểm toán (`sg kpi`)**, thanh lọc 4 điều kiện (`Phân hệ`, `Thao tác`, `Vai trò`, từ khóa) và bảng nhật ký 8 cột sử dụng chấm trạng thái `6px` không nền pastel.

### 3.11. Màn hình 10: Cổng Khách hàng — Trang Mua sắm Trực tuyến (`CustomerStoreFrame.java` / `VIEW_SHOP` — `10_customer_shop.png`)
- Thanh điều hướng 3 tầng (`#1B365D` promo bar, tìm kiếm `#F3F5F9`, nút `Giỏ hàng: N` màu `#1B365D`), thanh lọc đa chiều bên trái (`225px`), Hero Banner chuyển sắc Heritage Navy (`#102340 -> #1B365D -> #274D82`) kèm ảnh giày tách nền nổi và nút trắng `Khám phá ngay`, dải 6 danh mục tròn nhanh và lưới thẻ sản phẩm 3 cột nền ảnh `#F3F5F9`.

### 3.12. Màn hình 11: Cổng Khách hàng — Giỏ hàng & Thanh toán Đặt hàng (`CustomerStoreFrame.java` / `VIEW_CART` — `11_customer_cart_checkout.png`)
- Chia đôi `61% : 39%`, giỏ hàng bên trái kèm bộ nút tăng/giảm/xóa/làm trống, biểu mẫu đặt hàng bên phải xác nhận tạo đơn nguyên tử bằng nút `#1B365D`.

### 3.13. Màn hình 12: Cổng Khách hàng — Lịch sử Đơn hàng & Hồ sơ Cá nhân (`CustomerStoreFrame.java` / `VIEW_ORDERS` — `12_customer_orders_profile.png`)
- Thanh thành viên nền `#F3F5F9` (`NA` + `Nguyễn Văn An` + `Tổng đơn | Tổng chi tiêu` chữ thuần không hộp màu), bảng đơn hàng chấm `● Hoàn tất`, danh sách sản phẩm trong đơn kèm ảnh thu nhỏ `76×56` bên trái và khung `Hồ sơ & Bảo mật` bên phải.

---

## 4. THIẾT KẾ CƠ SỞ DỮ LIỆU CHUẨN HÓA (10 BẢNG TIẾNG ANH - 3NF)

Toàn bộ tên bảng và cột tuân thủ quy tắc `snake_case` tiếng Anh, tương thích trên **SQLite (`database/schema_sqlite.sql`)**, **MySQL (`database/schema_mysql.sql`)** và **SQL Server (`database/schema_sqlserver.sql`)**.

### 4.1. Tổng quan 10 Bảng Dữ liệu và Ánh xạ Lớp Java

| STT | Tên bảng SQL | Lớp Model (`com.shoestore.model`) | Lớp DAO (`com.shoestore.dao`) | Mô tả vai trò nghiệp vụ |
| :-: | :--- | :--- | :--- | :--- |
| 1 | `employees` | `Employee.java` | `EmployeeDao.java` | Lưu hồ sơ nhân viên cửa hàng (mã NV, họ tên, SĐT, địa chỉ, chức vụ, trạng thái) |
| 2 | `users` | `User.java` | `UserDao.java` | Lưu tài khoản đăng nhập, mật khẩu băm SHA-256 (`sha256$<salt>$<hex>`), vai trò (`ADMIN`/`STAFF`/`CUSTOMER`) và liên kết `employee_id` / `customer_id` |
| 3 | `categories` | `Category.java` | `CategoryDao.java` | Lưu danh mục chủng loại giày dép và thương hiệu chủ lực |
| 4 | `products` | `Product.java` | `ProductDao.java` | Lưu thông tin chi tiết 14+ mẫu giày (mã, tên, danh mục, hãng, cỡ, màu, giá nhập, giá bán, tồn kho, trạng thái, `image_path`) |
| 5 | `customers` | `Customer.java` | `CustomerDao.java` | Lưu thông tin khách hàng mua giày và tra cứu giao dịch |
| 6 | `invoices` | `Invoice.java` | `InvoiceDao.java` | Lưu đầu phiếu hóa đơn bán hàng POS và đơn đặt mua từ cổng khách hàng |
| 7 | `invoice_items` | `InvoiceItem.java` | `InvoiceDao.java` | Lưu chi tiết từng dòng sản phẩm giày bán ra trong hóa đơn |
| 8 | `stock_imports` | `StockImport.java` | `StockImportDao.java` | Lưu đầu phiếu nhập kho từ nhà cung cấp |
| 9 | `stock_import_items` | `StockImportItem.java` | `StockImportDao.java` | Lưu chi tiết từng mặt hàng giày nhập kho và đơn giá nhập |
| 10 | `activity_logs` | `ActivityLog.java`, `ActivityStats.java` | `ActivityLogDao.java` | Lưu lịch sử tương tác người dùng và kiểm toán toàn hệ thống (`LOGIN`, `LOGOUT`, `LOGIN_FAILED`, `REGISTER`, `CREATE`, `UPDATE`, `DELETE`, `SALE_POS`, `CUSTOMER_ORDER`, `STOCK_IMPORT`) |

---

## 5. HỆ THỐNG SƠ ĐỒ KIẾN TRÚC & NGHIỆP VỤ (MERMAID DIAGRAMS)

### 5.1. Sơ đồ Thực thể Liên kết (ERD — 10 Bảng)

```mermaid
erDiagram
    EMPLOYEES ||--o| USERS : has_account
    CUSTOMERS ||--o| USERS : has_customer_account
    EMPLOYEES ||--o{ INVOICES : creates
    EMPLOYEES ||--o{ STOCK_IMPORTS : records
    USERS ||--o{ ACTIVITY_LOGS : generates
    CATEGORIES ||--o{ PRODUCTS : classifies
    CUSTOMERS ||--o{ INVOICES : places
    INVOICES ||--|{ INVOICE_ITEMS : contains
    PRODUCTS ||--o{ INVOICE_ITEMS : sold_in
    STOCK_IMPORTS ||--|{ STOCK_IMPORT_ITEMS : includes
    PRODUCTS ||--o{ STOCK_IMPORT_ITEMS : restocked_in

    EMPLOYEES {
        int id PK
        string employee_code UK
        string full_name
        string phone
        string address
        string position
        string status
    }

    USERS {
        int id PK
        string username UK
        string password_hash
        string role
        int employee_id FK
        int customer_id FK
        bool active
    }

    CATEGORIES {
        int id PK
        string category_code UK
        string name
        string brand
        string description
    }

    PRODUCTS {
        int id PK
        string product_code UK
        string name
        int category_id FK
        string brand
        int size
        string color
        bigint import_price
        bigint selling_price
        int stock_quantity
        string status
        string image_path
    }

    CUSTOMERS {
        int id PK
        string customer_code UK
        string full_name
        string phone
        string address
    }

    INVOICES {
        int id PK
        string invoice_code UK
        int customer_id FK
        int employee_id FK
        datetime created_at
        bigint total_amount
        bigint amount_paid
        bigint change_amount
    }

    INVOICE_ITEMS {
        int id PK
        int invoice_id FK
        int product_id FK
        int quantity
        bigint unit_price
        bigint subtotal
    }

    STOCK_IMPORTS {
        int id PK
        string import_code UK
        int employee_id FK
        string supplier_name
        datetime created_at
        bigint total_cost
    }

    STOCK_IMPORT_ITEMS {
        int id PK
        int import_id FK
        int product_id FK
        int quantity
        bigint import_price
        bigint subtotal
    }

    ACTIVITY_LOGS {
        int id PK
        int user_id FK
        string username
        string employee_name
        string role
        string action_type
        string module_name
        string target_code
        string description
        datetime created_at
    }
```

### 5.2. Sơ đồ Phân quyền & Ca sử dụng (System Use Case Diagram)

```mermaid
flowchart LR
    admin([Quan ly - ADMIN])
    staff([Nhan vien - STAFF])
    customer([Khach mua hang - CUSTOMER])

    subgraph authGroup ["1. Xac thuc & Kiem toan"]
        ucLogin[Dang nhap SHA-256 & Kiem tra trang thai]
        ucLogout[Dang xuat & Ghi log LOGOUT]
        ucActivityLog[Xem Nhat ky hoat dong]
    end

    subgraph salesGroup ["2. Ban hang POS & Khach hang"]
        ucPos[Lap hoa don POS & Tru ton kho nguyen tu]
        ucInvoiceHist[Tra cuu lich su hoa don]
        ucCustomer[Quan ly khach hang]
    end

    subgraph adminGroup ["3. Quan tri Danh muc, Kho & Nhan su"]
        ucProduct[Quan ly 14+ san pham & Anh thuc te]
        ucCategory[Quan ly danh muc & Thuong hieu]
        ucStockImport[Lap phieu nhap kho & Cong ton kho]
        ucEmployee[Quan ly nhan vien & Khoa tai khoan nghi viec]
        ucStats[Thong ke doanh thu & Canh bao ton kho]
    end

    subgraph buyerGroup ["4. Cong Mua sam Khach hang - CUSTOMER"]
        ucReg[Dang ky tai khoan khach hang]
        ucShop[Duyet cua hang, loc da chieu & xem chi tiet]
        ucCart[Gio hang & Dat mua truc tuyen nguyen tu]
        ucOrders[Theo doi don hang & Cap nhat ho so]
    end

    admin --> ucLogin & ucLogout & ucActivityLog
    admin --> ucPos & ucInvoiceHist & ucCustomer
    admin --> ucProduct & ucCategory & ucStockImport & ucEmployee & ucStats

    staff --> ucLogin & ucLogout & ucActivityLog
    staff --> ucPos & ucInvoiceHist & ucCustomer
    staff -.->|"Chi xem"| ucProduct & ucCategory & ucStockImport & ucEmployee & ucStats

    customer --> ucLogin & ucLogout & ucReg & ucShop & ucCart & ucOrders
```

### 5.3. Sơ đồ Kiến trúc Phân tầng & Bảo mật (3-Tier Architecture)

```mermaid
flowchart LR
    subgraph uiLayer ["Presentation Layer - com.shoestore.ui - 12 Screens"]
        loginView[LoginFrame & CustomerRegisterDialog]
        mainView[MainFrame + Sidebar]
        storeView[CustomerStoreFrame: Shop, Cart, Orders]
        panels[8 Panels: Product, Category, Invoice, StockImport, Customer, Employee, Statistics, ActivityLog]
        uiComp[ActionToolbar / TealHeaderPanel / UniformBadgeCellRenderer / VectorIcons / UiColors]
    end

    subgraph domainLayer ["Business, Security & Utility Layer - com.shoestore.model & util"]
        models[13 Entity Models incl. User.customerId, ActivityLog, ActivityStats]
        secUtils[PasswordUtils / PermissionGuard / ValidationUtils / SessionManager]
        renderUtils[ShoeRenderer / FormatUtils]
    end

    subgraph daoLayer ["Data Access Layer - com.shoestore.dao & config"]
        daos[9 DAOs incl. UserDao, CustomerDao, InvoiceDao, ActivityLogDao...]
        dbConn[DatabaseConnection & DatabaseInitializer]
    end

    subgraph dbLayer ["SQL Database Engine - 10 Tables"]
        sqliteDb[(SQLite: shoestore.db)]
        mysqlDb[(MySQL: schema_mysql.sql)]
        mssqlDb[(SQL Server: schema_sqlserver.sql)]
    end

    loginView & mainView --> panels --> uiComp
    loginView --> storeView --> uiComp
    panels & storeView --> models & secUtils & renderUtils & daos
    daos --> secUtils & models & dbConn
    dbConn --> sqliteDb
    dbConn -.->|"100% SQL Compatible"| mysqlDb & mssqlDb
```
