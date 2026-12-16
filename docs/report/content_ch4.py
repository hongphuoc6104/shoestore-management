"""CHƯƠNG 4. THIẾT KẾ HỆ THỐNG."""


def build(r, F, img):
    r.h1("CHƯƠNG 4. THIẾT KẾ HỆ THỐNG")

    # ========================================================================= 4.1
    r.h2("4.1. Thiết kế kiến trúc tổng thể")
    r.p("Ứng dụng được tổ chức theo kiến trúc phân tầng trong một tiến trình JVM, giao tiếp với tệp CSDL SQLite qua "
        "JDBC (Hình 4.1). Tầng `ui` đảm nhiệm tương tác người dùng và ủy quyền xử lý xuống tầng `service` (thuật toán "
        "thuần, độc lập giao diện) và tầng `dao` (SQL, kiểm tra phân quyền, giao dịch); tầng `model` cùng hai gói "
        "`config`, `util` cung cấp đối tượng dữ liệu và dịch vụ nền tảng dùng chung (Bảng 4.1).")
    r.figure(img("docs", "diagrams", "05_kien_truc_phan_tang.png"), "Kiến trúc phân tầng của hệ thống",
             width_cm=14.5, max_height_cm=8.5)

    r.table("Chức năng các gói (package) của dự án", ["Gói (com.shoestore.*)", "Thành phần chính", "Trách nhiệm"], [
        ("(gốc)", "App", "Điểm khởi động; nạp cấu hình FlatLaf, phông Noto Sans; khởi tạo CSDL và mở LoginFrame"),
        ("config", "DatabaseConnection, DatabaseInitializer, SampleDataSeeder",
         "Cấu hình kết nối SQLite (WAL, khóa ngoại), tạo 11 bảng/6 chỉ mục, di trú cột và nạp dữ liệu mẫu tất định"),
        ("model", "Product, Category, Customer, Employee, User, Promotion, PromotionType, Invoice, InvoiceItem, StockImport...",
         "15 lớp thực thể và kiểu liệt kê truyền dữ liệu giữa tầng DAO, tầng nghiệp vụ và giao diện"),
        ("dao", "UserDao, ProductDao, CategoryDao, CustomerDao, EmployeeDao, PromotionDao, InvoiceDao, StockImportDao, StatisticsDao, AnalyticsDao, ActivityLogDao",
         "11 lớp thực thi SQL tham số hóa, ánh xạ ResultSet sang model, kiểm tra quyền và điều khiển giao dịch ACID"),
        ("service", "AprioriService, RestockService, DiscountService, LoyaltyTier",
         "Khai phá luật kết hợp Apriori, dự báo số lượng nhập kho, phân hạng thành viên, tính khuyến mãi và đổi điểm"),
        ("ui (.panel, .dialog,\n.component, .theme)",
         "LoginFrame, MainFrame, CustomerStoreFrame, 10 lớp Panel, BarcodeDialog, CustomerRegisterDialog, ActionToolbar, TableExport, UiColors, UiFonts...",
         "23 lớp giao diện Swing + MigLayout, xử lý sự kiện chuột/bàn phím/máy quét, vẽ biểu đồ và kết xuất in ấn"),
        ("util", "SessionManager, PermissionGuard, PasswordUtils, ValidationUtils, FormatUtils, Code128, XlsxWriter, ShoeRenderer",
         "Quản lý phiên, phân quyền RBAC, băm SHA-256 có muối, kiểm tra hợp lệ, định dạng tiền/ngày, mã vạch Code 128 và ghi tệp .xlsx"),
    ], widths=[3.3, 5.2, 7.5], font=11.0)

    # ========================================================================= 4.2
    r.h2("4.2. Thiết kế cơ sở dữ liệu")
    r.h3("4.2.1. Mô hình thực thể – quan hệ")
    r.p(f"Lược đồ CSDL gồm {F['db_tables']} bảng chia thành năm nhóm nghiệp vụ: nhân sự và tài khoản (`employees`, "
        "`customers`, `users`), danh mục hàng hóa và khuyến mãi (`categories`, `products`, `promotions`), bán hàng "
        "(`invoices`, `invoice_items`), nhập kho (`stock_imports`, `stock_import_items`) và kiểm toán (`activity_logs`), "
        "như trình bày tại Hình 4.2.")
    r.figure(img("docs", "diagrams", "06_erd.png"), "Mô hình thực thể – quan hệ (ERD) của hệ thống",
             width_cm=15.5, max_height_cm=13.5)
    r.p("Các bảng tuân theo dạng chuẩn 3 (3NF): thuộc tính không khóa phụ thuộc trực tiếp vào khóa chính, tách riêng "
        "danh mục khỏi sản phẩm và tách đầu phiếu khỏi dòng chi tiết. Các cột dẫn xuất (`invoice_items.unit_price`, "
        "`subtotal`; nhóm cột chiết khấu và điểm trên `invoices`; `loyalty_points`, `total_spent` trên `customers`) được "
        "lưu có chủ đích để chốt giá trị lịch sử tại thời điểm bán và cập nhật nguyên tử trong giao dịch. Bộ dữ liệu mẫu "
        "do `SampleDataSeeder` khởi tạo gồm 5 nhân viên, 14 khách hàng (4 Vàng, 4 Bạc, 6 Đồng), 4 tài khoản, 6 danh mục, "
        f"21 sản phẩm (14 mẫu giày, 7 phụ kiện), 6 chương trình khuyến mãi, 7 phiếu nhập (30 dòng), {F['seed_invoices']} "
        "hóa đơn (811 dòng chi tiết) và 487 bản ghi nhật ký.")

    r.h3("4.2.2. Từ điển dữ liệu")
    r.p("Từ điển dữ liệu của 11 bảng được trình bày từ Bảng 4.2 đến Bảng 4.12 (viết tắt ràng buộc: `PK` – khóa chính, "
        "`AI` – tự tăng AUTOINCREMENT, `NN` – NOT NULL, `UQ` – UNIQUE, `FK` – khóa ngoại).")

    dd_widths = [3.3, 2.4, 4.9, 5.4]
    dd_hdr = ["Tên cột", "Kiểu dữ liệu", "Ràng buộc", "Mô tả"]

    r.table("Bảng employees – hồ sơ nhân viên", dd_hdr, [
        ("id", "INTEGER", "PK, AI", "Khóa chính tự tăng"),
        ("employee_code", "TEXT", "NN, UQ", "Mã nhân viên hiển thị (NV001…)"),
        ("full_name", "TEXT", "NN", "Họ và tên nhân viên"),
        ("phone", "TEXT", "NN", "Số điện thoại liên hệ"),
        ("address", "TEXT", "NN", "Địa chỉ thường trú"),
        ("position", "TEXT", "NN", "Chức vụ (Quản lý, Thu ngân, Bán hàng, Kho)"),
        ("status", "TEXT", "NN, DEFAULT 'Đang làm việc'", "Trạng thái làm việc"),
    ], widths=dd_widths, font=11.0)

    r.table("Bảng customers – khách hàng và điểm thân thiết", dd_hdr, [
        ("id", "INTEGER", "PK, AI", "Khóa chính tự tăng"),
        ("customer_code", "TEXT", "NN, UQ", "Mã khách hàng hiển thị (KH001…)"),
        ("full_name", "TEXT", "NN", "Họ và tên khách hàng"),
        ("phone", "TEXT", "NN", "Số điện thoại"),
        ("address", "TEXT", "NN", "Địa chỉ giao hàng / liên hệ"),
        ("loyalty_points", "INTEGER", "NN, DEFAULT 0, CHECK ≥ 0", "Số dư điểm tích lũy hiện có"),
        ("total_spent", "INTEGER", "NN, DEFAULT 0, CHECK ≥ 0", "Tổng chi tiêu lũy kế (VNĐ) để xét hạng"),
    ], widths=dd_widths, font=11.0)

    r.table("Bảng users – tài khoản đăng nhập", dd_hdr, [
        ("id", "INTEGER", "PK, AI", "Khóa chính tự tăng"),
        ("username", "TEXT", "NN, UQ, COLLATE NOCASE", "Tên đăng nhập (không phân biệt hoa thường)"),
        ("password_hash", "TEXT", "NN", "Chuỗi băm định dạng sha256$<salt>$<hex>"),
        ("role", "TEXT", "NN, CHECK IN ('ADMIN','STAFF','CUSTOMER')", "Vai trò phân quyền"),
        ("employee_id", "INTEGER", "NULL, FK → employees(id) ON DELETE SET NULL", "Nhân viên gắn với tài khoản nội bộ"),
        ("customer_id", "INTEGER", "NULL, FK → customers(id) ON DELETE SET NULL", "Khách gắn với tài khoản cổng mua sắm"),
        ("active", "INTEGER", "NN, DEFAULT 1, CHECK IN (0,1)", "Cờ hoạt động (1 = mở, 0 = khóa)"),
    ], widths=dd_widths, font=11.0)

    r.table("Bảng categories – danh mục và nhóm thương hiệu", dd_hdr, [
        ("id", "INTEGER", "PK, AI", "Khóa chính tự tăng"),
        ("category_code", "TEXT", "NN, UQ", "Mã danh mục (DM001…)"),
        ("name", "TEXT", "NN", "Tên danh mục (Sneaker, Giày chạy bộ, Phụ kiện…)"),
        ("brand", "TEXT", "NN", "Các thương hiệu tiêu biểu trong danh mục"),
        ("description", "TEXT", "NN", "Mô tả nhóm sản phẩm"),
    ], widths=dd_widths, font=11.0)

    r.table("Bảng products – sản phẩm giày dép và phụ kiện", dd_hdr, [
        ("id", "INTEGER", "PK, AI", "Khóa chính tự tăng"),
        ("product_code", "TEXT", "NN, UQ", "Mã sản phẩm hiển thị (SP001…)"),
        ("name", "TEXT", "NN", "Tên mẫu giày hoặc phụ kiện"),
        ("category_id", "INTEGER", "NN, FK → categories(id) ON DELETE RESTRICT", "Danh mục của sản phẩm"),
        ("brand", "TEXT", "NN", "Thương hiệu"),
        ("size", "INTEGER", "NN, CHECK > 0", "Cỡ giày (ví dụ 39–43)"),
        ("color", "TEXT", "NN", "Màu sắc của biến thể"),
        ("import_price", "INTEGER", "NN, CHECK ≥ 0", "Giá nhập gần nhất (VNĐ)"),
        ("selling_price", "INTEGER", "NN, CHECK ≥ 0", "Giá bán niêm yết (VNĐ)"),
        ("stock_quantity", "INTEGER", "NN, DEFAULT 0, CHECK ≥ 0", "Số lượng tồn kho hiện tại"),
        ("status", "TEXT", "NN, DEFAULT 'Đang kinh doanh'", "Đang kinh doanh / Ngừng kinh doanh"),
        ("image_path", "TEXT", "NN, DEFAULT ''", "Đường dẫn ảnh minh họa sản phẩm"),
        ("barcode", "TEXT", "NULL, UQ INDEX (WHERE barcode IS NOT NULL)", "Mã vạch ASCII để in tem Code 128 và quét"),
        ("reorder_level", "INTEGER", "NN, DEFAULT 5, CHECK ≥ 0", "Mức đặt hàng lại (ngưỡng tồn an toàn)"),
    ], widths=dd_widths, font=11.0)

    r.table("Bảng promotions – chương trình khuyến mãi", dd_hdr, [
        ("id", "INTEGER", "PK, AI", "Khóa chính tự tăng"),
        ("name", "TEXT", "NN", "Tên chương trình khuyến mãi"),
        ("type", "TEXT", "NN, CHECK IN ('PRODUCT_PERCENT','BUY_X_GET_Y','INVOICE_PERCENT')", "Loại chương trình khuyến mãi"),
        ("product_id", "INTEGER", "NULL, FK → products(id) ON DELETE CASCADE", "Sản phẩm áp dụng (NULL với giảm % hóa đơn)"),
        ("percent", "INTEGER", "NN, DEFAULT 0, CHECK 0..100", "Tỉ lệ phần trăm giảm"),
        ("buy_qty", "INTEGER", "NN, DEFAULT 0, CHECK ≥ 0", "Số lượng mua X (loại Mua X tặng Y)"),
        ("free_qty", "INTEGER", "NN, DEFAULT 0, CHECK ≥ 0", "Số lượng tặng Y (loại Mua X tặng Y)"),
        ("min_invoice_total", "INTEGER", "NN, DEFAULT 0, CHECK ≥ 0", "Tổng tiền hàng tối thiểu để giảm % hóa đơn"),
        ("start_date", "TEXT", "NN", "Ngày bắt đầu hiệu lực (yyyy-MM-dd)"),
        ("end_date", "TEXT", "NN, CHECK (end_date ≥ start_date)", "Ngày kết thúc hiệu lực (tính cả ngày cuối)"),
        ("active", "INTEGER", "NN, DEFAULT 1, CHECK IN (0,1)", "Cờ bật/tắt chương trình"),
    ], widths=dd_widths, font=11.0)

    r.table("Bảng invoices – hóa đơn bán hàng và đơn đặt trực tuyến", dd_hdr, [
        ("id", "INTEGER", "PK, AI", "Khóa chính tự tăng"),
        ("invoice_code", "TEXT", "NN, UQ", "Mã hóa đơn (HD001…)"),
        ("customer_id", "INTEGER", "NULL, FK → customers(id) ON DELETE SET NULL", "Khách hàng (NULL nếu khách lẻ)"),
        ("employee_id", "INTEGER", "NN, FK → employees(id) ON DELETE RESTRICT", "Nhân viên lập / phụ trách đơn"),
        ("created_at", "TEXT", "NN, INDEX", "Thời điểm lập (yyyy-MM-dd HH:mm:ss)"),
        ("subtotal_amount", "INTEGER", "NN, DEFAULT 0, CHECK ≥ 0", "Tổng tiền hàng trước giảm (VNĐ)"),
        ("promo_discount", "INTEGER", "NN, DEFAULT 0, CHECK ≥ 0", "Số tiền giảm từ khuyến mãi"),
        ("tier_discount", "INTEGER", "NN, DEFAULT 0, CHECK ≥ 0", "Số tiền giảm theo hạng thành viên"),
        ("manual_discount", "INTEGER", "NN, DEFAULT 0, CHECK ≥ 0", "Số tiền giảm thêm thủ công tại quầy"),
        ("points_discount", "INTEGER", "NN, DEFAULT 0, CHECK ≥ 0", "Số tiền giảm đổi điểm (points_used × 100)"),
        ("points_used", "INTEGER", "NN, DEFAULT 0, CHECK ≥ 0", "Số điểm đã đổi trong hóa đơn"),
        ("points_earned", "INTEGER", "NN, DEFAULT 0, CHECK ≥ 0", "Số điểm mới tích từ hóa đơn"),
        ("promotion_note", "TEXT", "NN, DEFAULT ''", "Mô tả các khuyến mãi đã áp dụng"),
        ("total_amount", "INTEGER", "NN, CHECK ≥ 0", "Số tiền thực tế phải trả (payable)"),
        ("amount_paid", "INTEGER", "NN, CHECK ≥ 0", "Số tiền khách đưa"),
        ("change_amount", "INTEGER", "NN, CHECK ≥ 0", "Tiền thối lại cho khách"),
    ], widths=dd_widths, font=11.0)

    r.table("Bảng invoice_items – chi tiết dòng hàng của hóa đơn", dd_hdr, [
        ("id", "INTEGER", "PK, AI", "Khóa chính tự tăng"),
        ("invoice_id", "INTEGER", "NN, FK → invoices(id) ON DELETE CASCADE, INDEX", "Hóa đơn chứa dòng hàng"),
        ("product_id", "INTEGER", "NN, FK → products(id) ON DELETE RESTRICT, INDEX", "Sản phẩm được bán"),
        ("quantity", "INTEGER", "NN, CHECK > 0", "Số lượng bán"),
        ("unit_price", "INTEGER", "NN, CHECK ≥ 0", "Đơn giá bán chốt tại thời điểm lập"),
        ("subtotal", "INTEGER", "NN, CHECK ≥ 0", "Thành tiền dòng (quantity × unit_price)"),
    ], widths=dd_widths, font=11.0)

    r.table("Bảng stock_imports – phiếu nhập kho", dd_hdr, [
        ("id", "INTEGER", "PK, AI", "Khóa chính tự tăng"),
        ("import_code", "TEXT", "NN, UQ", "Mã phiếu nhập (PN001…)"),
        ("employee_id", "INTEGER", "NN, FK → employees(id) ON DELETE RESTRICT", "Nhân viên lập phiếu"),
        ("supplier_name", "TEXT", "NN", "Tên nhà cung cấp"),
        ("created_at", "TEXT", "NN", "Thời điểm nhập kho (yyyy-MM-dd HH:mm:ss)"),
        ("total_cost", "INTEGER", "NN, CHECK ≥ 0", "Tổng vốn nhập của phiếu (VNĐ)"),
    ], widths=dd_widths, font=11.0)

    r.table("Bảng stock_import_items – chi tiết dòng phiếu nhập", dd_hdr, [
        ("id", "INTEGER", "PK, AI", "Khóa chính tự tăng"),
        ("import_id", "INTEGER", "NN, FK → stock_imports(id) ON DELETE CASCADE", "Phiếu nhập chứa dòng này"),
        ("product_id", "INTEGER", "NN, FK → products(id) ON DELETE RESTRICT", "Sản phẩm được nhập"),
        ("quantity", "INTEGER", "NN, CHECK > 0", "Số lượng nhập"),
        ("import_price", "INTEGER", "NN, CHECK ≥ 0", "Đơn giá nhập của lô hàng"),
        ("subtotal", "INTEGER", "NN, CHECK ≥ 0", "Thành tiền dòng nhập (quantity × import_price)"),
    ], widths=dd_widths, font=11.0)

    r.table("Bảng activity_logs – nhật ký hoạt động hệ thống", dd_hdr, [
        ("id", "INTEGER", "PK, AI", "Khóa chính tự tăng"),
        ("user_id", "INTEGER", "NULL, FK → users(id) ON DELETE SET NULL", "Tài khoản thực hiện (NULL nếu đăng nhập sai)"),
        ("username", "TEXT", "NN", "Tên đăng nhập tại thời điểm thao tác"),
        ("employee_name", "TEXT", "NN", "Tên hiển thị của người thao tác"),
        ("role", "TEXT", "NN", "Vai trò lúc thao tác (ADMIN, STAFF, CUSTOMER, GUEST)"),
        ("action_type", "TEXT", "NN", "Loại hành động (LOGIN, CREATE, SALE_POS, STOCK_IMPORT…)"),
        ("module_name", "TEXT", "NN", "Tên phân hệ phát sinh sự kiện"),
        ("target_code", "TEXT", "NN", "Mã bản ghi tác động (SP001, HD005…)"),
        ("description", "TEXT", "NN", "Mô tả chi tiết thao tác"),
        ("created_at", "TEXT", "NN", "Thời điểm ghi nhận (yyyy-MM-dd HH:mm:ss)"),
    ], widths=dd_widths, font=11.0)

    r.h3("4.2.3. Ràng buộc toàn vẹn và chỉ mục")
    r.bullets([
        "**Toàn vẹn thực thể:** cả 11 bảng dùng khóa chính tự tăng `id`; các cột mã nghiệp vụ và `users.username` có "
        "ràng buộc `UNIQUE` (`COLLATE NOCASE` cho tên đăng nhập).",
        "**Toàn vẹn tham chiếu (PRAGMA foreign_keys = ON):** dùng `ON DELETE RESTRICT` để ngăn xóa danh mục còn sản "
        "phẩm, sản phẩm đã có giao dịch và nhân viên đã lập phiếu; `ON DELETE CASCADE` cho dòng chi tiết và khuyến mãi "
        "theo sản phẩm; `ON DELETE SET NULL` cho `customer_id`, `employee_id`, `user_id` nhằm giữ nguyên lịch sử.",
        "**Toàn vẹn miền giá trị:** `CHECK` chặn số âm trên mọi cột tiền, tồn kho, điểm; `CHECK (quantity > 0)` cho dòng "
        "chi tiết; `CHECK ... IN (...)` cho vai trò và loại khuyến mãi; `CHECK (end_date >= start_date)` cho thời hạn.",
        "**Sáu chỉ mục truy vấn (DatabaseInitializer.createIndexes):** chỉ mục duy nhất có điều kiện "
        "`idx_products_barcode` (`WHERE barcode IS NOT NULL`); `idx_invoices_created_at`, `idx_invoices_customer`; "
        "`idx_invoice_items_invoice`, `idx_invoice_items_product` phục vụ thống kê/Apriori; `idx_promotions_dates` trên "
        "`promotions(active, start_date, end_date)`.",
    ])

    # ========================================================================= 4.3
    r.h2("4.3. Thiết kế lớp")
    r.p("Hình 4.3 biểu diễn sơ đồ lớp rút gọn của tầng mô hình, tầng DAO và tầng nghiệp vụ. Các lớp DAO và service cung "
        "cấp phương thức tĩnh không giữ trạng thái (ngoại trừ phiên tại `SessionManager`) và không tham chiếu ngược lên "
        "`javax.swing`, cho phép bộ kiểm thử JUnit chạy độc lập. Bảng 4.13 tóm tắt các phương thức chính.")
    r.figure(img("docs", "diagrams", "07_so_do_lop.png"), "Sơ đồ lớp rút gọn của tầng mô hình, DAO và nghiệp vụ",
             width_cm=15.0, max_height_cm=12.5)

    r.table("Các phương thức chính của tầng DAO, tầng nghiệp vụ và tiện ích", ["Lớp", "Phương thức chính", "Chức năng"], [
        ("UserDao", "authenticate, registerCustomerAccount, create, updatePassword, setActive",
         "Xác thực đăng nhập, tự đăng ký khách hàng (1 giao dịch), cấp/khóa tài khoản, đổi mật khẩu"),
        ("ProductDao", "CRUD, search, findByCodeOrBarcode, findBelowReorderLevel, generateNextCode",
         "Quản lý sản phẩm, tra chính xác mã/mã vạch cho máy quét POS, lọc hàng chạm ngưỡng đặt lại"),
        ("CategoryDao,\nEmployeeDao", "CRUD, search, generateNextCode",
         "Quản lý danh mục thương hiệu và hồ sơ nhân sự (ghi = ADMIN, xem nhân sự = STAFF/ADMIN)"),
        ("CustomerDao", "CRUD, search, updateOwnProfile, generateNextCode",
         "Quản lý khách hàng (giữ nguyên điểm/chi tiêu khi sửa hồ sơ); khách tự cập nhật thông tin cá nhân"),
        ("PromotionDao", "CRUD, findActive(date), setActive",
         "Quản lý chương trình khuyến mãi (ADMIN) và lọc khuyến mãi hiệu lực theo ngày"),
        ("InvoiceDao", "createInvoice(inv, items, manual, pts), findAll, findByCustomerId, findItemsByInvoiceId",
         "Giao dịch lập hóa đơn (tính lại ưu đãi, trừ kho và cập nhật điểm có điều kiện) và tra cứu lịch sử"),
        ("StockImportDao", "createStockImport, findAll, search, findItemsByImportId, generateNextCode",
         "Giao dịch lập phiếu nhập kho (ghi phiếu, cộng tồn kho, cập nhật giá nhập) và tra cứu"),
        ("StatisticsDao", "getRevenueSummary, getDailyRevenue, getMonthlyRevenue",
         "Tổng hợp KPI doanh thu, số hóa đơn, tồn kho theo ngày và theo tháng"),
        ("AnalyticsDao", "transactions, transactionsForPos, soldQuantities",
         "Đọc tập sản phẩm theo hóa đơn cho Apriori (ADMIN / POS) và lượng bán N ngày cho gợi ý nhập"),
        ("ActivityLogDao", "log, logAuth, findAll, search, getStats",
         "Ghi nhận và lọc nhật ký kiểm toán thao tác hệ thống"),
        ("AprioriService", "mine, suggestForCart, rulesFromDatabase",
         "Khai phá luật kết hợp mức 2 và lọc tối đa 5 gợi ý mua kèm cho giỏ hàng hiện tại"),
        ("RestockService", "suggest, suggestFromDatabase",
         "Tính tốc độ bán trung bình, số ngày còn đủ hàng và số lượng đề xuất nhập kho"),
        ("DiscountService,\nLoyaltyTier", "promotionDiscount, buyXGetYFreeUnits, calculate, quote; fromTotalSpent, amountToNext",
         "Xác định hạng Đồng/Bạc/Vàng và tính chuỗi giảm giá KM → hạng → giảm tay → đổi điểm"),
        ("Code128,\nXlsxWriter", "isEncodable, checksum, symbols, render, paint; addSheet, header, row, write",
         "Mã hóa/vẽ mã vạch Code 128-B (ISO/IEC 15417) và ghi tệp .xlsx đa sheet chuẩn OOXML"),
    ], widths=[3.2, 5.0, 7.8], font=11.0)

    # ========================================================================= 4.4
    r.h2("4.4. Thiết kế các thuật toán quan trọng")

    r.h3("4.4.1. Thuật toán thanh toán hóa đơn có điều kiện")
    r.p("`InvoiceDao.createInvoice` đọc lại tồn kho, hồ sơ khách và khuyến mãi hiệu lực ngay trên kết nối giao dịch để "
        "tính lại toàn bộ qua `DiscountService.quote`, không phụ thuộc số tiền do giao diện truyền xuống:")
    r.code("""createInvoice(invoice, items, manualDiscount, pointsToUse):
  kiểm tra quyền (CUSTOMER cấm giảm tay; khách lẻ cấm đổi điểm)
  activePromos <- PromotionDao.findActive(saleDate)
  BEGIN TRANSACTION (IMMEDIATE)
  TRY
    customer <- đọc điểm, tổng chi tiêu (nếu có customerId)
    kiểm tra sản phẩm đang bán, đủ tồn (CUSTOMER: khớp giá niêm yết)
    res <- DiscountService.quote(items, activePromos, saleDate,
                                 customer, manualDiscount, pointsToUse)
    IF invoice.amountPaid < res.payable THEN THROW "Khách đưa thiếu"
    invId <- chèn hóa đơn kèm kết quả res
    FOR EACH item IN items:
      chèn chi tiết hóa đơn (invId, item)
      n <- trừ stock_quantity -= item.qty
           WHERE id = item.productId AND stock_quantity >= item.qty
      IF n = 0 THEN THROW "Tồn kho không đủ"
    IF customer != null THEN
      n <- cập nhật điểm (+res.pointsEarned - res.pointsUsed),
           total_spent += res.payable
           WHERE id = customer.id AND loyalty_points >= res.pointsUsed
      IF n = 0 THEN THROW "Điểm tích lũy không đủ"
    COMMIT; RETURN invId
  CATCH err:
    ROLLBACK; THROW err""")
    r.p("Hai mệnh đề `WHERE stock_quantity >= ?` và `WHERE loyalty_points >= ?` triệt tiêu lỗi tranh chấp đọc – kiểm tra "
        "– ghi: nếu phiên khác vừa lấy nốt hàng tồn hoặc vừa đổi điểm của cùng khách, số dòng cập nhật bằng `0` và toàn "
        "bộ giao dịch bị `ROLLBACK`.")

    r.h3("4.4.2. Thuật toán nhập kho")
    r.p("`StockImportDao.createStockImport` kiểm tra quyền `ADMIN`, mở giao dịch `setAutoCommit(false)`, ghi bản ghi "
        "`stock_imports` rồi duyệt từng mặt hàng để chèn `stock_import_items` và chạy câu lệnh nguyên tử "
        "`UPDATE products SET stock_quantity = stock_quantity + ?, import_price = ? WHERE id = ?`. Nếu bất kỳ mã sản "
        "phẩm nào không khớp (`0` dòng cập nhật) hoặc số liệu vi phạm ràng buộc, toàn bộ phiếu được hoàn tác.")

    r.h3("4.4.3. Thuật toán tính tiền giỏ hàng trên giao diện")
    r.p("Trên `InvoicePanel` và `CustomerStoreFrame`, giỏ hàng trong bộ nhớ tự cộng dồn số lượng khi thêm trùng mã và "
        "đối chiếu tức thời với `stock_quantity`. Mỗi sự kiện thay đổi giỏ, khách hàng, giảm thêm hoặc điểm đổi đều gọi "
        "`DiscountService.quote` để làm mới các nhãn Tổng tiền hàng, Khuyến mãi, Giảm theo hạng, Đổi điểm, Khách phải "
        "trả, Tiền thối (`max(0, khách đưa − phải trả)`) và Điểm sẽ tích.")

    r.h3("4.4.4. Truy vấn thống kê")
    r.p("`StatisticsDao` tổng hợp doanh thu trên `invoices.total_amount` bằng `GROUP BY substr(created_at, 1, 10)` (theo "
        "ngày) và `substr(created_at, 1, 7)` (theo tháng); cảnh báo sắp hết hàng lọc `stock_quantity <= reorder_level` "
        "qua `ProductDao.findBelowReorderLevel`. Với phân tích, `AnalyticsDao.transactions` (ADMIN) và "
        "`transactionsForPos` (POS) gom các `product_id` theo từng hóa đơn thành `Set<Integer>`, còn `soldQuantities` "
        "cộng `SUM(ii.quantity)` trong cửa sổ `days` ngày.")

    r.h3("4.4.5. Thuật toán Apriori tìm luật kết hợp")
    r.p("`AprioriService.mine` cài đặt Apriori mức 2 với ngưỡng đếm `minCount = minSupport * N - 1e-9` để tránh sai số "
        "dấu phẩy động và nén khóa cặp `(a, b)` (`a < b`) vào một số `long` `(a << 32) | (b & 0xFFFFFFFFL)`:")
    r.code("""mine(transactions, minSupport, minConfidence):
  IF transactions rỗng THEN RETURN []
  N <- |transactions|;  minCount <- minSupport * N
  FOR EACH tx IN transactions:             // Lượt 1: đếm mục đơn
    FOR EACH item IN tx: c1[item] += 1
  L1 <- { i : c1[i] >= minCount AND c1[i] > 0 }
  FOR EACH tx IN transactions:             // Lượt 2: đếm cặp từ L1
    items <- sắp tăng dần (tx ∩ L1)
    FOR i = 0 TO |items| - 2:
      FOR j = i + 1 TO |items| - 1:
        c2[(items[i], items[j])] += 1
  rules <- []
  FOR EACH (a, b) IN c2 WHERE c2[(a, b)] >= minCount:
    count <- c2[(a, b)];  sup <- count / N
    FOR EACH (x, y) IN {(a, b), (b, a)}:
      conf <- count / c1[x]
      IF conf >= minConfidence THEN
        lift <- conf / (c1[y] / N)
        thêm luật (x -> y, count, sup, conf, lift) vào rules
  sắp xếp rules theo lift giảm, conf giảm, sup giảm
  RETURN rules""")
    r.p("**Ví dụ tính tay.** Xét `N = 10` hóa đơn: 4 đơn `{SP001, SP015}`, 2 đơn `{SP001}`, 1 đơn `{SP015}`, 1 đơn "
        "`{SP001, SP015, SP016}` và 2 đơn `{SP016}`. Tần suất đơn: `c1[SP001] = 7`, `c1[SP015] = 6`, `c1[SP016] = 3`; "
        "với `minSupport = 20%` (`minCount = 2`), cả ba thuộc `L1`. Đếm cặp: `(SP001, SP015) = 5`, hai cặp còn lại bằng "
        "`1` bị loại; `support(SP001, SP015) = 5/10 = 50%`. Với `minConfidence = 60%`, sinh hai luật: `SP015 → SP001` "
        "(`confidence = 5/6 ≈ 83,33%`, `lift = (5/6)/(7/10) ≈ 1,19`) xếp trước `SP001 → SP015` (`confidence = 5/7 ≈ "
        f"71,43%`, `lift ≈ 1,19`). Độ phức tạp hai lượt duyệt là `O(N × k²)`; trên {F['seed_invoices']} hóa đơn mẫu "
        "thuật toán chạy dưới vài mili-giây.")

    r.h3("4.4.6. Thuật toán chọn gợi ý mua kèm cho giỏ hàng")
    r.p("`AprioriService.suggestForCart(rules, cartIds, excludeIds, max)` duyệt danh sách luật đã sắp theo `lift` và "
        "`confidence` giảm dần, thu thập các sản phẩm `target = rule.consequent` thỏa `rule.antecedent` thuộc `cartIds`, "
        "`target` không thuộc `cartIds` và `target` không thuộc `excludeIds` (hết hàng hoặc ngừng kinh doanh). Tập "
        "`LinkedHashSet` khử trùng và dừng khi đủ `max` (mặc định 5) gợi ý.")

    r.h3("4.4.7. Thuật toán gợi ý nhập hàng")
    r.p("Với mỗi sản phẩm đang kinh doanh, `RestockService.suggest` tính tốc độ bán `v = sold / days`, số ngày đủ hàng "
        "`cover = (v > 0) ? stock / v : ∞`, lượng bù theo cầu `byVelocity = ceil(v × horizonDays) + reorder − stock` và "
        "mức sàn an toàn `byThreshold = (stock ≤ reorder) ? 2 × reorder − stock : 0`, lấy `qty = max(byVelocity, "
        "byThreshold)` (chỉ giữ `qty > 0`, sắp theo `cover` tăng dần rồi `qty` giảm dần).")
    r.p("**Ví dụ tính tay (days = 30, horizonDays = 14).** (1) `SP003` có `stock = 12`, `reorder = 4`, bán `33` đôi "
        "→ `v = 1,10` đôi/ngày, `cover ≈ 10,9` ngày, `byVelocity = ceil(15,4) + 4 − 12 = 8`, `byThreshold = 0` → đề xuất "
        "`8` đôi. (2) `SP011` có `stock = 2`, `reorder = 3`, `sold = 0` → `v = 0`, `cover = ∞`, `byVelocity = 1`, nhưng "
        "do `2 ≤ 3` nên `byThreshold = 2 × 3 − 2 = 4` → đề xuất `4` đôi.")

    r.h3("4.4.8. Thuật toán tính khuyến mãi, hạng thành viên và đổi điểm")
    r.p("`DiscountService.promotionDiscount` gom số lượng theo từng `productId`, chọn tối đa một khuyến mãi dòng có số "
        "tiền giảm cao nhất, rồi chọn tối đa một khuyến mãi `INVOICE_PERCENT` (khi `subtotal >= minInvoiceTotal`) tính "
        "trên `subtotal - lineTotal`. Tiếp đó `calculate` áp dụng tuần tự các tầng giảm còn lại:")
    r.code("""calculate(subtotal, promoDiscount, tier, manualDiscount,
          requestedPts, availablePts):
  remaining <- subtotal
  promo <- min(promoDiscount, remaining)
  remaining <- remaining - promo
  tierDisc <- 0
  IF tier != null THEN
    tierDisc <- floor(remaining * tier.discountPercent / 100)
    remaining <- remaining - tierDisc
  manual <- min(manualDiscount, remaining)
  remaining <- remaining - manual
  usedPts <- 0;  ptsDisc <- 0;  earnedPts <- 0
  IF tier != null THEN
    usedPts <- min(requestedPts, max(0, availablePts),
                   floor(remaining / 100))
    ptsDisc <- usedPts * 100
    remaining <- remaining - ptsDisc
    earnedPts <- floor(remaining / 10000)
  payable <- remaining
  RETURN (promo, tierDisc, manual, usedPts, ptsDisc, payable, earnedPts)""")
    r.p("**Ví dụ tính tay.** Giỏ có 1 đôi `SP003` giá `3.290.000` đ (giảm 10% SP → `329.000` đ) và 3 đôi tất `SP015` giá "
        "`180.000` đ/đôi = `540.000` đ (Mua 2 tặng 1 → tặng `floor(3 / 3) × 1 = 1` đôi → `180.000` đ). Tổng gốc "
        "`subtotal = 3.830.000` đ, giảm dòng `509.000` đ, còn `3.321.000` đ; đạt ngưỡng `3.000.000` đ nên giảm thêm 5% "
        "hóa đơn `floor(3.321.000 × 5 / 100) = 166.050` đ (`promoDiscount = 675.050` đ, còn `3.154.950` đ). Khách hạng "
        "Vàng (5%) giảm `floor(3.154.950 × 5 / 100) = 157.747` đ (còn `2.997.203` đ); giảm tay `47.203` đ (còn "
        "`2.950.000` đ); đổi `600` điểm giảm `60.000` đ → phải trả `payable = 2.890.000` đ, tích mới "
        "`floor(2.890.000 / 10.000) = 289` điểm.")

    r.h3("4.4.9. Mã hóa Code 128 và đóng gói tệp Excel OOXML")
    r.p("`Code128` tra bảng `PATTERNS` (107 mẫu vạch theo ISO/IEC 15417), dựng dãy `[104, ASCII − 32 ..., checksum, 106]` "
        "kèm hai vùng yên tĩnh 10 module; `render` xuất `BufferedImage` cho xem trước/lưu PNG, còn `paint` vẽ vector "
        "`Rectangle2D.Double` khi in để không nhòe ở mọi DPI. `XlsxWriter` ghi luồng ZIP gồm `[Content_Types].xml`, "
        "`workbook.xml`, `styles.xml` (kiểu `#,##0` cho số nguyên, `#,##0.00` cho số thực, tiêu đề đậm cố định dòng 1) "
        "và từng `sheetN.xml`; lớp `TableExport.toCellValue` tự bóc hậu tố đơn vị (`\" VNĐ\"`, `\" đôi\"`, `\" điểm\"`) "
        "trên `JTable` về kiểu số thật trước khi ghi.")

    # ========================================================================= 4.5
    r.h2("4.5. Thiết kế giao diện")
    r.h3("4.5.1. Nguyên tắc thiết kế")
    r.bullets([
        "**Bố cục thống nhất:** `MainFrame` gồm thanh bên điều hướng rộng 206 px và vùng nội dung `CardLayout`; mỗi phân "
        "hệ đặt trong thẻ `TealHeaderPanel` có thanh công cụ `ActionToolbar` ở trên và bảng dữ liệu ở trung tâm.",
        "**Bảng màu và phông chữ tập trung:** `UiColors` định nghĩa tông xanh đậm Heritage Navy `#1E3A5F` cho tác vụ "
        "chính, xanh lục cho hoàn tất, đỏ cho xóa/cảnh báo; `UiFonts` nạp 4 tệp phông Noto Sans nhúng sẵn để hiển thị "
        "đồng nhất tiếng Việt trên Windows và Linux.",
        "**Rút gọn thao tác tại quầy thu ngân:** ô quét mã tại `InvoicePanel` nhận chuỗi mã + `Enter` thêm thẳng vào giỏ "
        "và tự xóa trắng; chuyển mục trên thanh bên tự kích hoạt `refreshData` để đồng bộ số liệu.",
        "**Định dạng và phản hồi rõ ràng:** tiền tệ định dạng qua `FormatUtils`, trạng thái và hạng thành viên hiển thị "
        "bằng huy hiệu `UniformBadgeCellRenderer`, thao tác xóa và thanh toán luôn yêu cầu xác nhận.",
    ])

    r.h3("4.5.2. Danh sách màn hình")
    r.p("Toàn bộ 15 cửa sổ, màn hình phân hệ và hộp thoại của ứng dụng được tổng hợp tại Bảng 4.14.")
    r.table("Danh sách các màn hình và hộp thoại của ứng dụng",
            ["Màn hình / Hộp thoại", "Lớp cài đặt", "Vai trò", "Chức năng chính"], [
        ("Đăng nhập", "LoginFrame", "Tất cả", "Xác thực tài khoản, điều hướng theo vai trò, mở đăng ký khách"),
        ("Đăng ký khách hàng", "CustomerRegisterDialog", "Khách mới", "Tạo tài khoản CUSTOMER kèm hồ sơ khách hàng mới"),
        ("Khung quản trị & POS", "MainFrame", "ADMIN, STAFF", "Thanh bên điều hướng, thẻ người dùng, mở xem trước cửa hàng"),
        ("Sản phẩm giày dép", "ProductPanel", "ADMIN (NV xem)", "CRUD sản phẩm, lọc danh mục, cảnh báo tồn thấp, mở in tem"),
        ("Danh mục & Hãng", "CategoryPanel", "ADMIN (NV xem)", "CRUD danh mục sản phẩm và nhóm thương hiệu"),
        ("Hóa đơn & Bán hàng", "InvoicePanel", "ADMIN, STAFF", "Quét mã POS, giỏ hàng, gợi ý mua kèm, tính ưu đãi, tra cứu HĐ"),
        ("Nhập hàng vào kho", "StockImportPanel", "ADMIN (NV xem)", "Lập phiếu nhập kho nhiều dòng, xem lịch sử và chi tiết phiếu"),
        ("Khách hàng", "CustomerPanel", "ADMIN, STAFF", "Thêm/sửa khách (xóa: ADMIN), xem hạng, điểm và chi tiêu"),
        ("Khuyến mãi", "PromotionPanel", "ADMIN", "Tạo, sửa, bật/tắt, xóa 3 loại khuyến mãi; lọc trạng thái hiệu lực"),
        ("Nhân viên", "EmployeePanel", "ADMIN (NV xem)", "CRUD nhân viên, cấp/khóa tài khoản đăng nhập, đổi mật khẩu"),
        ("Thống kê doanh thu", "StatisticsPanel", "ADMIN, STAFF", "Thẻ KPI, biểu đồ doanh thu ngày/tháng, bảng tồn kho thấp"),
        ("Phân tích", "AnalyticsPanel", "ADMIN", "Thẻ 1: luật kết hợp Apriori; Thẻ 2: gợi ý nhập hàng & tạo phiếu"),
        ("Nhật ký hoạt động", "ActivityLogPanel", "ADMIN, STAFF", "Lọc lịch sử thao tác theo từ khóa, hành động, phân hệ, vai trò"),
        ("In tem mã vạch", "BarcodeDialog", "ADMIN, STAFF", "Xem trước lưới tem Code 128 theo số tem/cột, in hoặc lưu PNG"),
        ("Cổng mua sắm khách", "CustomerStoreFrame", "CUSTOMER", "Lọc giày theo danh mục/cỡ, giỏ hàng ưu đãi/đổi điểm, đặt đơn"),
    ], widths=[3.4, 4.2, 2.5, 5.9], font=11.0)
    r.p("Ghi chú: Tất cả bảng dữ liệu quản trị đều tích hợp chung chức năng Xuất Excel (.xlsx) và In / PDF qua `TableExport`.",
        indent=False, size=12, italic=True)

    # ========================================================================= 4.6
    r.h2("4.6. Thiết kế bảo mật và xử lý lỗi")
    r.p("Hệ thống kết hợp các chốt kiểm soát ở tầng giao diện, tầng DAO và kết nối SQLite nhằm ngăn truy cập trái thẩm "
        "quyền, tránh sai lệch dữ liệu khi thao tác đồng thời và xử lý thống nhất thông báo lỗi:", keep=True)
    r.bullets([
        "**Xác thực có muối:** `PasswordUtils` sinh muối 16 byte từ `SecureRandom`, lưu chuỗi `sha256$<salt>$<digest>` và "
        "so sánh bằng `MessageDigest.isEqual`; tài khoản có `active = 0` hoặc nhân viên đã nghỉ việc bị chặn đăng nhập.",
        "**Phân quyền hai lớp:** giao diện ẩn `PromotionPanel`, `AnalyticsPanel` và khóa nút ghi đối với `STAFF`, đồng "
        "thời mọi hàm ghi/tra cứu nhạy cảm ở DAO đều gọi `PermissionGuard` chặn truy cập trái vai trò.",
        "**Chống SQL Injection & tràn số:** 100% truy vấn dùng `PreparedStatement` kèm `ValidationUtils.escapeLikePattern` "
        "(`ESCAPE '\\'`) và hàm Unicode `LOWER`/`UPPER` cho tiếng Việt; phép tính tiền dùng `Math.multiplyExact`, `Math.addExact`.",
        "**An toàn giao dịch & kiểm toán:** kết nối SQLite chạy `TransactionMode.IMMEDIATE` (`busy_timeout = 5000` ms), "
        "luôn `rollbackQuietly` khi lỗi, chuyển lỗi trùng khóa sang tiếng Việt và ghi vết vào `activity_logs`.",
    ])
