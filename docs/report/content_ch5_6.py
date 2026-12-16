"""CHƯƠNG 5, CHƯƠNG 6, TÀI LIỆU THAM KHẢO, PHỤ LỤC A."""


def build(r, F, img):
    ch5(r, F, img)
    ch6(r, F)
    references(r)
    appendix_a(r, F)


# =====================================================================================
def ch5(r, F, img):
    r.h1("CHƯƠNG 5. CÀI ĐẶT VÀ KIỂM THỬ")

    r.h2("5.1. Môi trường cài đặt")
    r.p(f"Ứng dụng được biên dịch và đóng gói trên JDK 21 với Apache Maven {F['maven_version']} qua Maven Wrapper "
        f"(`mvnw`, `mvnw.cmd`). CSDL mặc định là SQLite nhúng (`sqlite-jdbc:3.47.0.0`), giao diện dùng `flatlaf:3.5.2` "
        f"và `miglayout-swing:11.4`, kiểm thử dùng `junit-jupiter:5.10.2`. Toàn bộ dự án gồm {F['main_files']} tệp mã "
        f"nguồn chính ({F['main_loc']} dòng) và {F['test_files']} tệp kiểm thử ({F['test_loc']} dòng) trên lược đồ "
        f"{F['db_tables']} bảng, đóng gói thành tệp đơn `target/shoestore-app.jar` bằng `maven-shade-plugin`. Cấu hình "
        "máy tối thiểu: CPU 2 nhân, RAM 4 GB, màn hình từ 1280 × 768, Windows 10/11 hoặc Linux cài Java 21.")

    r.h2("5.2. Cấu trúc dự án")
    r.p("Thư mục mã nguồn tổ chức theo cấu trúc chuẩn Maven:")
    r.code("""shoestore-management/
├── pom.xml, mvnw, mvnw.cmd           (cấu hình Maven & Java 21)
├── setup.bat, run.bat, run.sh, scripts/  (cài đặt, khởi chạy)
├── database/schema_{sqlite,mysql,sqlserver}.sql
├── src/main/java/com/shoestore/
│   ├── App.java                      (điểm khởi động ứng dụng)
│   ├── config/                       (kết nối, tạo bảng, dữ liệu mẫu)
│   ├── model/                        (15 lớp thực thể và enum)
│   ├── dao/                          (11 lớp DAO truy cập SQLite)
│   ├── service/                      (Apriori, Restock, Discount, Tier)
│   ├── ui/                           (3 Frame, 10 Panel, 2 Dialog...)
│   └── util/                         (Session, RBAC, Code128, Xlsx...)
├── src/main/resources/
│   └── fonts/, images/shoes/*.png, images/accessories/*.png
└── src/test/java/com/shoestore/      (10 lớp kiểm thử JUnit 5)""")

    r.h2("5.3. Cài đặt các chức năng tiêu biểu")

    r.h3("5.3.1. Kết nối cơ sở dữ liệu và chế độ giao dịch")
    r.p("`DatabaseConnection.getConnection` mở kết nối tới `jdbc:sqlite:shoestore.db` với đối tượng `SQLiteConfig` bật "
        "`enforceForeignKeys(true)`, `setBusyTimeout(5000)` và `TransactionMode.IMMEDIATE` (thực thi thêm `PRAGMA "
        "foreign_keys = ON` cho mỗi phiên). Khi kiểm thử tự động, `setDatabasePath` chuyển đích sang tệp tạm riêng biệt.")

    r.h3("5.3.2. Xác thực người dùng và băm mật khẩu có muối")
    r.p("Khi tạo tài khoản hoặc đổi mật khẩu, `PasswordUtils.hashPassword` lấy 16 byte ngẫu nhiên từ `SecureRandom`, "
        "mã hóa hex bằng `HexFormat` rồi băm `SHA-256` trên chuỗi `salt + \":\" + rawPassword` để lưu theo mẫu "
        "`sha256$<salt>$<digest>`. Lúc đăng nhập, `UserDao.authenticate` kiểm tra `active = 1`, trạng thái làm việc của "
        "nhân viên và đối chiếu mật khẩu qua `MessageDigest.isEqual`.")

    r.h3("5.3.3. Lập hóa đơn trong giao dịch có điều kiện")
    r.p("`InvoiceDao.createInvoice` hiện thực thuật toán ở Mục 4.4.1 trong khối `setAutoCommit(false)`: tính lại ưu đãi "
        "bằng `DiscountService.quote`, chèn bản ghi `invoices`, rồi với từng dòng hàng chèn `invoice_items` và chạy "
        "`UPDATE products SET stock_quantity = stock_quantity - ? WHERE id = ? AND stock_quantity >= ?`. Với khách thành "
        "viên, hàm chạy tiếp `UPDATE customers SET loyalty_points = loyalty_points - ? + ?, total_spent = total_spent + "
        "? WHERE id = ? AND loyalty_points >= ?`; nếu bất kỳ câu `UPDATE` nào trả về `0` dòng, khối `catch` gọi "
        "`rollbackQuietly` để bảo toàn trạng thái.")

    r.h3("5.3.4. Khai phá luật kết hợp Apriori")
    r.p("`AprioriService.mine` lọc tập sản phẩm đơn phổ biến `frequentItems`, chỉ sinh cặp ứng viên trên các phần tử "
        "thuộc tập này (nén khóa cặp vào một số `long`), sau đó sinh hai chiều luật đạt `minConfidence`:")
    r.code("""public static List<AssociationRule> mine(
        List<Set<Integer>> transactions,
        double minSupport, double minConfidence) {
    // ... kiểm tra tham số, đếm itemCounts, lọc frequentItems (L1) ...
    Map<Long, Integer> pairCounts = new HashMap<>();
    for (Set<Integer> tx : transactions) {
        if (tx == null || tx.size() < 2) continue;
        List<Integer> items = new ArrayList<>();
        for (Integer item : new TreeSet<>(tx)) {
            if (frequentItems.contains(item)) items.add(item);
        }
        for (int i = 0; i < items.size(); i++) {
            for (int j = i + 1; j < items.size(); j++) {
                long key = pairKey(items.get(i), items.get(j));
                pairCounts.merge(key, 1, Integer::sum);
            }
        }
    }
    for (Map.Entry<Long, Integer> e : pairCounts.entrySet()) {
        int count = e.getValue();
        if (count < minCount) continue;
        int a = (int) (e.getKey() >> 32);
        int b = (int) (long) e.getKey();
        double support = (double) count / n;
        addRuleIfConfident(rules, a, b, count, support,
                itemCounts, n, minConfidence);
        addRuleIfConfident(rules, b, a, count, support,
                itemCounts, n, minConfidence);
    }
    rules.sort(RULE_ORDER);
    return rules;
}""")

    r.h3("5.3.5. Tính khuyến mãi, hạng thành viên và đổi điểm")
    r.p("`DiscountService.calculate` là hàm thuần không truy cập CSDL hay giao diện, thực thi thứ tự cố định theo QT10 "
        "và chặn trần ở từng bước:")
    r.code("""public static DiscountBreakdown calculate(
        long subtotal, long promoDiscount, LoyaltyTier tierOrNull,
        long manualDiscount, int pointsRequested, int pointsAvailable) {
    // ... kiểm tra subtotal, promoDiscount, manualDiscount, points >= 0
    long remaining = subtotal;
    long promo = Math.min(promoDiscount, remaining);
    remaining -= promo;

    long tierDiscount = 0L;
    if (tierOrNull != null) {
        tierDiscount = remaining
                * tierOrNull.getDiscountPercent() / 100L;
        remaining -= tierDiscount;
    }
    long manual = Math.min(manualDiscount, remaining);
    remaining -= manual;

    int pointsUsed = 0;
    long pointsDiscount = 0L;
    if (tierOrNull != null) {
        long maxByAmount = remaining / POINT_VALUE_VND;
        int cap = Math.min(pointsRequested,
                Math.max(0, pointsAvailable));
        pointsUsed = (int) Math.max(0L, Math.min(cap, maxByAmount));
        pointsDiscount = pointsUsed * POINT_VALUE_VND;
        remaining -= pointsDiscount;
    }
    int pointsEarned = (tierOrNull == null) ? 0
            : (int) Math.min(Integer.MAX_VALUE,
                    remaining / VND_PER_POINT);
    return new DiscountBreakdown(subtotal, promo, tierOrNull,
            tierDiscount, manual, pointsUsed, pointsDiscount,
            remaining, pointsEarned, "");
}""")

    r.h3("5.3.6. Dự báo nhu cầu nhập hàng")
    r.p("`RestockService.suggestFromDatabase` đọc tổng lượng bán 30 ngày qua `AnalyticsDao.soldQuantities` và danh mục "
        "sản phẩm qua `ProductDao.findAll`, rồi gọi hàm thuần `RestockService.suggest` để bỏ qua mặt hàng có trạng thái "
        "`\"Ngừng kinh doanh\"`, tính tốc độ tiêu thụ và số ngày còn đủ hàng theo công thức ở Mục 4.4.7, sắp xếp theo "
        "`daysOfCover` tăng dần nhằm đưa các mẫu giày sắp cạn kho lên đầu bảng.")

    r.h3("5.3.7. Mã vạch Code 128 và xuất báo cáo Excel")
    r.p("`Code128.symbols` kiểm tra miền ASCII `32..126`, tính ký tự kiểm tra modulo 103 và chuyển thành mảng module đen "
        "– trắng qua bảng 107 mẫu chuẩn; tại quầy POS, sự kiện `Enter` trên `productSearchField` gọi "
        "`ProductDao.findByCodeOrBarcode` để thêm thẳng sản phẩm vào giỏ. Với báo cáo, `XlsxWriter` đóng gói cây XML "
        "chuẩn ECMA-376 qua `ZipOutputStream`, phân biệt kiểu số nguyên `#,##0` và số thực `#,##0.00` bằng `instanceof`.")

    r.h3("5.3.8. Phân quyền theo vai trò và kiểm tra dữ liệu nhập")
    r.p("`MainFrame` chỉ khởi tạo hai thẻ `PromotionPanel` và `AnalyticsPanel` khi `SessionManager.isAdmin()` trả về "
        "`true`, đồng thời `PermissionGuard` xác nhận lại vai trò ở đầu mỗi hàm DAO. Trước khi gọi DAO, `ValidationUtils` "
        "kiểm tra trường bắt buộc, biểu thức chính quy số điện thoại/tài khoản, mật khẩu từ 6 ký tự và số nguyên dương.")

    # ========================================================================= 5.4
    r.h2("5.4. Giao diện chương trình")
    r.p("Các hình dưới đây minh họa những màn hình tiêu biểu của ứng dụng trên bộ dữ liệu mẫu 90 ngày.")
    shots = F["screenshot_items"] if isinstance(F["screenshot_items"], list) else []
    for item in shots:
        if item.get("heading"):
            r.h3(item["heading"])
        if item.get("text"):
            r.p(item["text"])
        r.figure(img("docs", "screenshots", item["file"]), item["caption"],
                 width_cm=item.get("width_cm", 13.0), max_height_cm=item.get("max_height_cm", 7.9))
        if item.get("after_text"):
            r.p(item["after_text"])

    # ========================================================================= 5.5
    r.h2("5.5. Kiểm thử")
    r.h3("5.5.1. Kế hoạch kiểm thử")
    r.p("Kiểm thử được tiến hành theo hai lớp: (1) kiểm thử chức năng hộp đen bao phủ luồng chính, giá trị biên (bán hết "
        "tồn kho, chạm mốc hạng, bội số Mua X tặng Y) và tình huống lỗi (bán vượt tồn, tranh chấp điểm, trái quyền, mã "
        "vạch có dấu, thử SQL Injection); (2) bộ kiểm thử tự động JUnit 5 trên tệp SQLite tạm độc lập cho từng ca.")

    r.h3("5.5.2. Các ca kiểm thử chức năng và biên")
    r.p("Bảng 5.1 trình bày các ca kiểm thử chức năng chính và Bảng 5.2 trình bày nhóm ca biên – lỗi kèm kết quả thực tế.")
    tc_main = F["tc_main_rows"] if isinstance(F["tc_main_rows"], list) else [("TC01", "⟨tc_main_rows⟩", "", "", "")]
    r.table("Bộ ca kiểm thử chức năng", ["Mã", "Chức năng", "Thao tác / dữ liệu vào", "Kết quả mong đợi", "Kết quả thực tế"],
            tc_main, widths=[1.3, 2.5, 4.5, 4.2, 3.5], font=11.0, center_cols=(0,))

    tc_edge = F["tc_edge_rows"] if isinstance(F["tc_edge_rows"], list) else [("TC23", "⟨tc_edge_rows⟩", "", "", "")]
    r.table("Các ca kiểm thử tình huống biên và xử lý lỗi", ["Mã", "Chức năng", "Thao tác / dữ liệu vào", "Kết quả mong đợi", "Kết quả thực tế"],
            tc_edge, widths=[1.3, 2.5, 4.5, 4.2, 3.5], font=11.0, center_cols=(0,))

    r.h3("5.5.3. Kết quả kiểm thử tự động JUnit 5")
    r.p(f"Khi thực thi `./mvnw test` (`scripts/test.sh`), Maven Surefire chạy toàn bộ {F['test_files']} lớp kiểm thử "
        f"với {F['junit_total']} phương thức `@Test`; kết quả từng lớp tổng hợp tại Bảng 5.3.")
    junit_rows = F["junit_rows"] if isinstance(F["junit_rows"], list) else [("⟨junit_rows⟩", "0", "", "")]
    r.table("Kết quả kiểm thử tự động bằng JUnit 5", ["Lớp kiểm thử", "Số ca", "Nội dung kiểm tra chính", "Kết quả"],
            junit_rows, widths=[7.0, 1.3, 5.8, 1.9], font=11.0, center_cols=(1, 3))

    # ========================================================================= 5.6
    r.h2("5.6. Đánh giá kết quả")
    r.h3("5.6.1. Đối chiếu yêu cầu chức năng và kết quả cài đặt")
    r.p("Bảng 5.4 đối chiếu 17 yêu cầu chức năng (Bảng 3.2) với lớp cài đặt và trạng thái kiểm chứng.")
    req_impl = F["req_impl_rows"] if isinstance(F["req_impl_rows"], list) else [("CN01", "⟨req_impl_rows⟩", "", "")]
    r.table("Đối chiếu yêu cầu chức năng và kết quả cài đặt", ["Mã", "Yêu cầu chức năng", "Lớp cài đặt chính", "Tình trạng"],
            req_impl, widths=[1.4, 4.2, 6.8, 3.6], font=11.0, center_cols=(0,))

    r.h3("5.6.2. Ưu điểm")
    r.bullets([
        "Triển khai gói gọn trong tệp `shoestore-app.jar`, tự khởi tạo 11 bảng, 6 chỉ mục, chế độ WAL và dữ liệu mẫu.",
        "Giao dịch bán hàng và nhập kho chống tranh chấp nhờ chế độ `IMMEDIATE` cùng câu `UPDATE` tồn kho, điểm có điều kiện.",
        "Phân quyền ba vai trò (`ADMIN`, `STAFF`, `CUSTOMER`) được kiểm soát đồng thời ở giao diện và tầng DAO.",
        "Năm chức năng nâng cao (Apriori, dự báo nhập kho, hạng + khuyến mãi + đổi điểm, Code 128, `.xlsx` đa sheet) "
        "được tự cài đặt không phụ thuộc POI/ZXing và đạt 36/36 ca kiểm thử JUnit 5.",
    ])

    r.h3("5.6.3. Hạn chế")
    r.p("Trong phạm vi đồ án học phần vận hành cục bộ tại một điểm bán, phiên bản hiện tại còn các giới hạn sau:",
        keep=True)
    r.bullets([
        "Biên lai và tem mã vạch in qua hộp thoại hệ điều hành, chưa phát trực tiếp lệnh ESC/POS ra máy in nhiệt/ngăn kéo.",
        "Mật khẩu có muối 16 byte ngẫu nhiên nhưng dùng SHA-256 thay vì hàm lặp chậm như PBKDF2 hay bcrypt.",
        "Giá vốn ghi nhận theo `import_price` gần nhất, chưa tính bình quân gia quyền hoặc FIFO theo lô nhập.",
        "Apriori chỉ xét luật cặp 1 → 1; dự báo nhập hàng dùng trung bình động phẳng, chưa xét hệ số mùa vụ.",
        "Chưa có nghiệp vụ đổi cỡ/hoàn trả hóa đơn; SQLite nhúng chỉ phù hợp cho một cửa hàng đơn lẻ.",
    ])


# =====================================================================================
def ch6(r, F):
    r.h1("CHƯƠNG 6. KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN")

    r.h2("6.1. Kết quả đạt được")
    r.p("Đề tài đã hoàn thành mục tiêu xây dựng phần mềm quản lý bán hàng cho cửa hàng giày dép chạy trên nền Java 21 "
        "và SQLite. Các kết quả đo đạc cụ thể trên bản bàn giao gồm:")
    r.bullets([
        f"**Phân tích và thiết kế:** xác định 17 yêu cầu chức năng (CN01–CN17), 18 quy tắc nghiệp vụ (QT01–QT18), phân "
        f"quyền 3 vai trò (`ADMIN`, `STAFF`, `CUSTOMER`); thiết kế CSDL {F['db_tables']} bảng chuẩn 3NF kèm 6 chỉ mục.",
        f"**Cài đặt mã nguồn:** xây dựng {F['main_files']} lớp Java chính ({F['main_loc']} dòng mã) trong 7 gói chức "
        "năng, gồm 11 lớp DAO, 4 lớp nghiệp vụ gói `service` và 15 cửa sổ/màn hình/hộp thoại Swing dùng FlatLaf.",
        f"**Chức năng nâng cao:** cài đặt khai phá luật kết hợp Apriori ({F['apriori_seed_rules']} luật ở ngưỡng mặc định "
        f"support 5%, confidence 30% trên {F['seed_invoices']} hóa đơn mẫu), gợi ý nhập hàng ({F['restock_seed_count']} "
        "mặt hàng đề xuất), hạng Đồng/Bạc/Vàng kèm 3 loại khuyến mãi và đổi điểm, mã vạch Code 128 và xuất `.xlsx`.",
        f"**Kiểm thử và đóng gói:** viết {F['test_files']} lớp kiểm thử JUnit 5 ({F['test_loc']} dòng mã) đạt "
        f"{F['junit_total']}/{F['junit_total']} ca, thực thi 34 ca kiểm thử chức năng/biên và đóng gói tập lệnh chạy 1 bước.",
    ])

    r.h2("6.2. Hạn chế")
    r.p("Bên cạnh kết quả đạt được, phần mềm còn các hạn chế đã phân tích ở Mục 5.6.3, chủ yếu liên quan đến việc điều "
        "khiển trực tiếp máy in nhiệt ESC/POS, hàm dẫn xuất khóa mật khẩu chậm, nghiệp vụ đổi cỡ/trả hàng và tính giá "
        "vốn theo lô, phạm vi luật kết hợp hai sản phẩm cùng mô hình SQLite nhúng cho một cửa hàng đơn lẻ.")

    r.h2("6.3. Hướng phát triển")
    r.numbered([
        "**Kết nối thiết bị quầy thu ngân:** bổ sung giao tiếp USB/LAN gửi lệnh ESC/POS tới máy in hóa đơn nhiệt "
        "80 mm, máy in tem chuyên dụng và xung mở ngăn kéo tiền sau khi thanh toán.",
        "**Tăng cường mật mã xác thực:** nâng cấp `PasswordUtils` sang thuật toán dẫn xuất khóa chậm "
        "`PBKDF2WithHmacSHA256` (lớp `SecretKeyFactory` có sẵn trong JDK) với số vòng lặp cấu hình được.",
        "**Mở rộng nghiệp vụ bán lẻ giày dép:** bổ sung phiếu đổi cỡ/trả hàng có hoàn kho và điều chỉnh điểm tích lũy "
        "trong giao dịch; quản lý mẫu giày cha – biến thể cỡ/màu và tính giá vốn bình quân gia quyền.",
        "**Xuất báo cáo trực tiếp:** kết xuất biên lai và báo cáo thẳng ra tệp PDF không qua hộp thoại in; tích hợp mã "
        "QR thanh toán theo chuẩn VietQR trên hóa đơn.",
        "**Khai phá dữ liệu sâu hơn:** mở rộng Apriori hoặc FP-Growth lên tập từ 3 sản phẩm trở lên để gợi ý gói combo "
        "phụ kiện, và đưa hệ số mùa vụ theo tháng vào công thức dự báo nhập hàng.",
        "**Kiến trúc đa quầy, đa chi nhánh:** tách tầng dịch vụ thành REST API làm việc với PostgreSQL hoặc MySQL/SQL "
        "Server (tận dụng các script lược đồ đã chuẩn bị sẵn) và quản lý vùng kết nối bằng HikariCP.",
    ])

    r.h2("6.4. Lời kết")
    r.p("Quá trình thực hiện đề tài giúp em đi trọn các bước xây dựng một phần mềm quản lý dữ liệu: từ khảo sát nghiệp "
        "vụ cửa hàng giày dép, chuẩn hóa lược đồ CSDL, tách tầng DAO – nghiệp vụ – giao diện, xử lý giao dịch chống "
        "tranh chấp cho đến viết kiểm thử tự động và đóng gói bàn giao. Sản phẩm đáp ứng được nhu cầu vận hành tại một "
        "cửa hàng quy mô nhỏ và có cấu trúc đủ rõ để tiếp tục phát triển theo các hướng đã nêu.")


# =====================================================================================
def references(r):
    r.h1("TÀI LIỆU THAM KHẢO")
    r.p("Tài liệu tiếng Việt", indent=False, align="left", bold=True, keep=True, after=3, line_spacing=1.25)
    vn_refs = [
        ("[1]", "Trường Đại học Nam Cần Thơ (2016), __Quyết định số 309/QĐ-ĐHNCT ngày 08/12/2016 về việc ban hành quy định "
                "cách trình bày chuyên đề, tiểu luận, khóa luận tốt nghiệp, đồ án tốt nghiệp__, Cần Thơ."),
        ("[2]", "Nguyễn Văn Ất (2019), __Giáo trình Lập trình hướng đối tượng với Java__, NXB Đại học Quốc gia TP. Hồ Chí Minh."),
        ("[3]", "Đỗ Trung Tuấn (2018), __Cơ sở dữ liệu__, NXB Giáo dục Việt Nam."),
    ]
    for tag, text in vn_refs:
        r.ref_item(tag, text)

    r.p("Tài liệu tiếng Anh", indent=False, align="left", bold=True, keep=True, before=6, after=3, line_spacing=1.25)
    en_refs = [
        ("[4]", "Agrawal, R., Srikant, R. (1994), “Fast Algorithms for Mining Association Rules in Large Databases”, "
                "__Proceedings of the 20th International Conference on Very Large Data Bases (VLDB)__, Santiago, Chile, tr. 487–499."),
        ("[5]", "ISO/IEC 15417:2007, __Information technology – Automatic identification and data capture techniques – "
                "Code 128 bar code symbology specification__, International Organization for Standardization."),
        ("[6]", "Ecma International (2021), __ECMA-376: Office Open XML File Formats – Part 1: Fundamentals and Markup "
                "Language Reference__, 5th Edition, https://ecma-international.org/publications-and-standards/standards/ecma-376/"),
        ("[7]", "Oracle Corporation (2023), __Java Platform, Standard Edition 21 API Specification__ (java.sql, javax.swing, "
                "java.security, java.util.zip), https://docs.oracle.com/en/java/javase/21/docs/api/"),
        ("[8]", "Oracle Corporation, __The Java Tutorials – Creating a GUI With Swing & JDBC Database Access__, "
                "https://docs.oracle.com/javase/tutorial/"),
        ("[9]", "SQLite Consortium, __SQLite Documentation: Write-Ahead Logging, Foreign Key Support, Partial Indexes__, "
                "https://www.sqlite.org/docs.html"),
        ("[10]", "FormDev Software GmbH, __FlatLaf – Flat Look and Feel for Java Swing Desktop Applications__, "
                 "https://www.formdev.com/flatlaf/"),
        ("[11]", "Horstmann, C. S. (2022), __Core Java, Volume I: Fundamentals__, 12th Edition, Pearson."),
        ("[12]", "Bloch, J. (2018), __Effective Java__, 3rd Edition, Addison-Wesley."),
        ("[13]", "Fowler, M. (2003), __UML Distilled: A Brief Guide to the Standard Object Modeling Language__, 3rd Edition, "
                 "Addison-Wesley."),
    ]
    for tag, text in en_refs:
        r.ref_item(tag, text)


# =====================================================================================
def appendix_a(r, F):
    r.set_appendix("A")
    r.h1("PHỤ LỤC")
    r.h2("Phụ lục A. Hướng dẫn cài đặt và sử dụng")

    r.h3("A.1. Yêu cầu môi trường và khởi chạy nhanh")
    r.p("Ứng dụng chạy trên **Java 21** và SQLite nhúng, không cần cài máy chủ CSDL. Trên Windows, lần đầu chạy "
        "`setup.bat` để tự kiểm tra (hoặc tải cục bộ) JDK 21, biên dịch `target/shoestore-app.jar` và khởi tạo "
        "`shoestore.db` mẫu, sau đó mở ứng dụng bằng `run.bat`; trên Linux/macOS chạy `./run.sh`. Thư mục `scripts/` "
        "cung cấp thêm `test` (chạy 36 ca JUnit 5) và `reset-db -y` (tái tạo CSDL mẫu).", after=4)

    r.h3("A.2. Tài khoản mẫu theo vai trò")
    r.p("Bốn tài khoản mẫu dùng chung mật khẩu `123456`: `admin` (`ADMIN` – Trần Minh Quân), `staff` và `nam.le` "
        "(`STAFF` – thu ngân/bán hàng), `khachhang` (`CUSTOMER` – gắn `KH002` Nguyễn Văn An, hạng Bạc, 1.127 điểm).",
        after=4)

    r.h3("A.3. Hướng dẫn thao tác các chức năng chính")
    r.table("Hướng dẫn thao tác các chức năng chính của phần mềm", ["Công việc", "Các bước thực hiện"], [
        ("Đăng nhập hệ thống", "Chạy `./run.sh` hoặc `run.bat` → nhập tên đăng nhập, mật khẩu → nhấn Enter hoặc **Đăng nhập**."),
        ("Bán hàng và quét mã POS", "Mở **Hóa đơn & Bán hàng** → quét mã (hoặc gõ `SP001` / `8936000000011` + Enter) để thêm giỏ; chọn phụ kiện từ bảng **Gợi ý mua kèm**."),
        ("Áp dụng ưu đãi & thanh toán", "Chọn khách thành viên để tự tính khuyến mãi và giảm hạng → nhập giảm thêm, đổi điểm, tiền khách đưa → thanh toán và in biên lai."),
        ("In tem mã vạch Code 128", "Mở **Sản phẩm giày dép** → chọn sản phẩm → **In tem mã vạch** → chỉnh số tem, số cột → **In tem** hoặc **Lưu PNG**."),
        ("Lập phiếu nhập kho", "Đăng nhập `admin` → mở **Nhập hàng vào kho** → chọn nhà cung cấp → thêm các dòng hàng (số lượng, giá nhập) → lưu phiếu."),
        ("Phân tích Apriori & nhập hàng", "Đăng nhập `admin` → mở **Phân tích** → Thẻ 1 chỉnh ngày, ngưỡng support/confidence xem luật; Thẻ 2 chọn dòng gợi ý và tạo phiếu nhập."),
        ("Quản lý khuyến mãi", "Đăng nhập `admin` → mở **Khuyến mãi** → chọn loại (Giảm % SP, Mua X tặng Y, Giảm % HĐ), nhập tham số, thời hạn → lưu hoặc bật/tắt."),
        ("Xuất Excel và In / PDF", "Nhấn **Xuất Excel** để lưu `.xlsx` (Thống kê xuất 1 tệp 4 sheet); nhấn **In / PDF** và chọn máy in ảo PDF của hệ điều hành."),
        ("Đặt hàng cổng khách hàng", "Đăng nhập `khachhang` / `123456` → lọc mẫu giày theo danh mục/cỡ → thêm giỏ → kiểm tra ưu đãi, tích đổi điểm → gửi đơn."),
    ], widths=[4.3, 11.7], font=11.0)
