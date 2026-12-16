"""CHƯƠNG 1 – 3."""


def build(r, F, img):
    ch1(r, F)
    ch2(r, F)
    ch3(r, F, img)


# =====================================================================================
def ch1(r, F):
    r.h1("CHƯƠNG 1. TỔNG QUAN VỀ ĐỀ TÀI")
    r.h2("1.1. Lý do chọn đề tài")
    r.p("Một cửa hàng giày dép quy mô nhỏ thường bày bán vài trăm mã hàng, và mỗi mẫu giày lại tách thành "
        "nhiều biến thể theo cỡ (size 35–45) và màu. Cùng một mẫu Nike Air Force 1 có thể là sáu đến tám dòng "
        "tồn kho khác nhau. Khi quản lý bằng sổ tay hoặc bảng tính, người bán phải lục kho để biết cỡ 42 màu trắng "
        "còn hay hết, và chỉ phát hiện thiếu hàng khi khách hỏi mua.")
    r.p("Đơn giá giày dép cao hơn hàng tạp hóa nhiều lần (dữ liệu mẫu của đề tài có giá bán từ "
        f"{F['price_min']} đ đến {F['price_max']} đ một đôi), nên một lần tính nhầm hay thất thoát một đôi giày đã là "
        "khoản lỗ đáng kể. Khách mua giày cũng có xu hướng quay lại theo mùa, vì vậy chương trình khách hàng thân thiết "
        "và khuyến mãi theo mẫu (mua 2 tặng 1 tất, giảm 10% một dòng sản phẩm) là công cụ bán hàng thường gặp; làm thủ "
        "công thì khó áp dụng nhất quán ở quầy.")
    r.p("Ứng dụng máy tính để bàn (desktop) chạy trực tiếp trên máy thu ngân phù hợp với cửa hàng một điểm bán: "
        "không phụ thuộc đường truyền Internet, không có phí thuê bao, làm việc được với máy quét mã vạch loại giả lập "
        "bàn phím và máy in của hệ điều hành. Java 21 cùng thư viện Swing và chuẩn JDBC là các nội dung đã học trong "
        "chương trình Kỹ thuật phần mềm, chạy được trên Windows, Linux và macOS.")
    r.p("Từ các lý do trên, em chọn đề tài “Xây dựng phần mềm quản lý bán hàng cho cửa hàng giày dép” làm sản phẩm "
        "của học phần Kỹ năng nghề nghiệp. Đề tài cho phép vận dụng lập trình hướng đối tượng, lập trình giao diện, "
        "thiết kế cơ sở dữ liệu, phân tích thiết kế hệ thống và kiểm thử phần mềm trên một bài toán có dữ liệu thật.")

    r.h2("1.2. Mục tiêu của đề tài")
    r.h3("1.2.1. Mục tiêu tổng quát")
    r.p("Xây dựng phần mềm desktop số hóa các nghiệp vụ của cửa hàng giày dép: bán hàng tại quầy, quản lý sản "
        "phẩm theo cỡ và màu, danh mục và thương hiệu, nhập kho, khách hàng thân thiết, nhân viên và tài khoản, "
        "thống kê doanh thu, nhật ký hoạt động, cùng một cổng mua sắm để khách hàng tự đặt hàng.")
    r.h3("1.2.2. Mục tiêu cụ thể")
    r.bullets([
        "Khảo sát quy trình bán hàng thủ công của cửa hàng giày dép, xác định yêu cầu chức năng và phi chức năng.",
        "Mô hình hóa hệ thống bằng sơ đồ use case, sơ đồ luồng dữ liệu (DFD), lưu đồ, mô hình thực thể – quan hệ "
        "(ERD) và sơ đồ lớp.",
        f"Thiết kế CSDL quan hệ {F['db_tables']} bảng có khóa chính, khóa ngoại, ràng buộc UNIQUE, CHECK và chỉ mục; "
        "chạy trên SQLite nhúng, kèm script cho MySQL và SQL Server.",
        "Cài đặt bằng Java 21, Swing và FlatLaf theo kiến trúc phân tầng giao diện – nghiệp vụ – truy cập dữ liệu "
        "(mẫu DAO) – mô hình.",
        "Bảo đảm toàn vẹn dữ liệu khi bán hàng, nhập kho và đổi điểm bằng giao dịch và câu UPDATE có điều kiện; "
        "băm mật khẩu SHA-256 với muối ngẫu nhiên; truy vấn tham số hóa bằng PreparedStatement; phân quyền ba vai trò "
        "ADMIN, STAFF, CUSTOMER ở cả giao diện và tầng DAO.",
        "Bổ sung năm nhóm chức năng nâng cao: gợi ý mua kèm bằng thuật toán Apriori; gợi ý nhập hàng theo tốc độ bán "
        "trung bình; hạng thành viên Đồng/Bạc/Vàng, tích và đổi điểm cùng ba loại khuyến mãi; in tem và quét mã vạch "
        "Code 128; xuất Excel (.xlsx) và in/PDF.",
        "Viết kiểm thử tự động bằng JUnit 5 cho thuật toán và tầng DAO, kiểm thử chức năng theo kịch bản và ghi lại "
        "kết quả thực tế.",
    ])

    r.h2("1.3. Đối tượng và phạm vi nghiên cứu")
    r.h3("1.3.1. Đối tượng")
    r.p("Đối tượng nghiệp vụ là quy trình bán lẻ của một cửa hàng giày dép một điểm bán với ba nhóm người dùng: "
        "quản trị viên (chủ cửa hàng), nhân viên bán hàng và khách hàng; nhà cung cấp là tác nhân bên ngoài chỉ xuất "
        "hiện trong phiếu nhập. Đối tượng công nghệ gồm Java 21, Swing, FlatLaf, MigLayout, JDBC, SQLite và Maven.")
    r.h3("1.3.2. Phạm vi")
    r.p("**Trong phạm vi:** ứng dụng vận hành cho một cửa hàng đơn lẻ trên một tệp CSDL tập trung đặt tại máy thu ngân, "
        "phục vụ ba vai trò người dùng với trọn bộ 17 chức năng nghiệp vụ cốt lõi, cổng mua sắm khách hàng và năm nhóm "
        "chức năng phân tích – tự động hóa được đặc tả tại Bảng 3.2.")
    r.p("**Ngoài phạm vi:** điều khiển trực tiếp máy in nhiệt và ngăn kéo tiền (hiện in qua hộp thoại in của hệ "
        "điều hành), thanh toán không tiền mặt (QR, thẻ), giao hàng và theo dõi vận chuyển, đổi trả và hủy hóa đơn, "
        "nhiều chi nhánh, kế toán và thuế. Các nội dung này được nêu lại ở hướng phát triển (Chương 6).")

    r.h2("1.4. Phương pháp thực hiện")
    r.p("Đề tài thực hiện theo quy trình phát triển lặp: mỗi vòng lặp đi qua phân tích, thiết kế, cài đặt và kiểm thử "
        "cho một nhóm chức năng, sau đó quay lại hiệu chỉnh khi phát hiện sai sót.")
    r.numbered([
        "**Khảo sát và thu thập yêu cầu:** quan sát quy trình bán hàng, nhập hàng tại cửa hàng giày dép; tham khảo "
        "chức năng của các phần mềm bán hàng thương mại; lập danh sách yêu cầu.",
        "**Phân tích:** lập sơ đồ use case, đặc tả use case, DFD, lưu đồ và bảng quy tắc nghiệp vụ.",
        "**Thiết kế:** kiến trúc phân tầng, CSDL, lớp, thuật toán (thanh toán, Apriori, nhập hàng, khuyến mãi, mã "
        "vạch, xuất Excel) và giao diện.",
        "**Cài đặt:** lập trình Java 21 với Maven (Maven Wrapper đi kèm dự án), quản lý phiên bản bằng Git.",
        "**Kiểm thử và đánh giá:** kiểm thử đơn vị và tích hợp bằng JUnit 5 trên CSDL SQLite tạm, kiểm thử chức "
        "năng theo kịch bản, ghi nhận kết quả và đối chiếu với yêu cầu.",
    ])

    r.h2("1.5. Kế hoạch thực hiện")
    r.p("Đề tài thực hiện trong 10 tuần; nội dung từng tuần và sản phẩm bàn giao được trình bày trong Bảng 1.1.")
    r.table("Kế hoạch thực hiện theo tuần", ["Tuần", "Giai đoạn", "Nội dung công việc", "Sản phẩm"], [
        ("Tuần 1", "Khảo sát", "Chốt đề tài với GVHD; quan sát quy trình bán hàng, nhập hàng tại cửa hàng giày dép",
         "Đề cương, biên bản khảo sát"),
        ("Tuần 2", "Phân tích", "Yêu cầu chức năng, phi chức năng; use case; quy tắc nghiệp vụ",
         "Tài liệu đặc tả yêu cầu"),
        ("Tuần 3", "Thiết kế", "Thiết kế CSDL, ERD, từ điển dữ liệu", "schema_sqlite.sql bản đầu"),
        ("Tuần 4", "Thiết kế", "Kiến trúc phân tầng, sơ đồ lớp, phác thảo giao diện", "Sơ đồ lớp, bản vẽ giao diện"),
        ("Tuần 5", "Cài đặt", "Tầng config, model, DAO; đăng nhập, phân quyền; sản phẩm, danh mục",
         "Mã nguồn dao, model, LoginFrame"),
        ("Tuần 6", "Cài đặt", "Bán hàng tại quầy, hóa đơn, nhập kho có giao dịch", "InvoicePanel, StockImportPanel"),
        ("Tuần 7", "Cài đặt", "Khách hàng, nhân viên, thống kê, nhật ký hoạt động, cổng mua sắm khách hàng",
         "StatisticsPanel, CustomerStoreFrame"),
        ("Tuần 8", "Cài đặt nâng cao", "Apriori, gợi ý nhập hàng, hạng thành viên và khuyến mãi, Code 128, "
         "xuất Excel", "Gói service, PromotionPanel, Code128, XlsxWriter"),
        ("Tuần 9", "Kiểm thử", "Kiểm thử JUnit, kiểm thử chức năng theo kịch bản, sửa lỗi", "Bộ kiểm thử, bảng ca kiểm thử"),
        ("Tuần 10", "Hoàn thiện", "Viết báo cáo, đóng gói mã nguồn và tệp chạy", "Báo cáo, mã nguồn, tệp hướng dẫn"),
    ], widths=[1.8, 2.6, 7.0, 4.6], font=12.0)

    r.h2("1.6. Khảo sát các giải pháp hiện có")
    r.p("Các cửa hàng giày dép nhỏ hiện quản lý bán hàng theo ba hướng chính: ghi chép thủ công (sổ tay, bảng tính "
        "Excel), thuê bao phần mềm bán hàng đám mây (như KiotViet, Sapo POS) hoặc tự phát triển ứng dụng chạy cục bộ. "
        "Đề tài đi theo hướng thứ ba nhằm thực hành trọn vẹn quy trình xây dựng phần mềm quản lý dữ liệu và tích hợp "
        "các thuật toán khai phá dữ liệu bán hàng ngay trên máy cửa hàng mà không phát sinh chi phí định kỳ hay phụ "
        "thuộc kết nối mạng. Bảng 1.2 đối chiếu ba hướng tiếp cận theo các tiêu chí vận hành.")
    r.table("So sánh các cách quản lý bán hàng", ["Tiêu chí", "Ghi chép thủ công", "Phần mềm thương mại",
                                                   "Phần mềm của đề tài"], [
        ("Chi phí", "Không", "Thuê bao định kỳ", "Không phí bản quyền (thư viện mã nguồn mở)"),
        ("Nơi lưu dữ liệu", "Sổ giấy, tệp rời", "Máy chủ nhà cung cấp", "Tệp SQLite shoestore.db trên máy cửa hàng"),
        ("Cần Internet", "Không", "Có", "Không"),
        ("Tồn kho theo cỡ, màu", "Kiểm đếm tay", "Có (biến thể)", "Có, mỗi biến thể là một sản phẩm; trừ kho trong giao dịch"),
        ("Bán hàng, mã vạch", "Viết tay", "Có", "Có; quét mã Code 128 hoặc gõ mã + Enter"),
        ("Thống kê, xuất báo cáo", "Hạn chế", "Có", "Doanh thu ngày/tháng, tồn kho; xuất .xlsx, in/PDF"),
        ("Gợi ý mua kèm, gợi ý nhập", "Không", "Tùy gói", "Có (Apriori; tốc độ bán trung bình)"),
        ("Khách thân thiết, khuyến mãi", "Không", "Có", "3 hạng thành viên, tích/đổi điểm, 3 loại khuyến mãi"),
        ("Tùy biến mã nguồn", "Không áp dụng", "Không", "Có"),
    ], widths=[3.6, 3.2, 3.6, 5.6], font=12.0)

    r.h2("1.7. Bố cục của báo cáo")
    r.p("Ngoài phần mở đầu, tài liệu tham khảo và phụ lục, báo cáo gồm sáu chương:")
    r.bullets([
        "**Chương 1 – Tổng quan về đề tài:** lý do chọn đề tài, mục tiêu, phạm vi, phương pháp, kế hoạch và khảo sát "
        "giải pháp hiện có.",
        "**Chương 2 – Cơ sở lý thuyết:** Java 21, Swing, JDBC, SQLite, giao dịch, kiến trúc phân tầng, băm mật khẩu, "
        "UML và lý thuyết của năm chức năng nâng cao.",
        "**Chương 3 – Khảo sát và phân tích hệ thống:** hiện trạng, yêu cầu, use case, luồng dữ liệu, quy tắc nghiệp "
        "vụ, phân quyền và truy vết yêu cầu.",
        "**Chương 4 – Thiết kế hệ thống:** kiến trúc, CSDL, lớp, thuật toán, giao diện, bảo mật và xử lý lỗi.",
        "**Chương 5 – Cài đặt và kiểm thử:** môi trường, cấu trúc dự án, mã nguồn tiêu biểu, giao diện, kiểm thử và "
        "đánh giá.",
        "**Chương 6 – Kết luận và hướng phát triển.**",
    ])


# =====================================================================================
def ch2(r, F):
    r.h1("CHƯƠNG 2. CƠ SỞ LÝ THUYẾT")
    r.h2("2.1. Ngôn ngữ lập trình Java 21")
    r.p("Java là ngôn ngữ lập trình hướng đối tượng biên dịch mã nguồn ra bytecode chạy trên máy ảo JVM, cho phép cùng "
        "một tệp JAR hoạt động trên nhiều hệ điều hành. Java 21 là phiên bản hỗ trợ dài hạn (LTS, tháng 9/2023); dự án "
        "khai báo `maven.compiler.release = 21` và khai thác các đặc tính ngôn ngữ sau:")
    r.bullets([
        "**Record** (Java 16): cú pháp khai báo lớp dữ liệu bất biến ngắn gọn, tự sinh constructor, accessor, equals, "
        "hashCode, toString; được dùng cho các đối tượng kết quả của tầng nghiệp vụ (luật kết hợp, gợi ý nhập hàng, "
        "cơ cấu giảm giá).",
        "**Cú pháp rút gọn (Text block, Switch expression, Pattern matching):** chuỗi nhiều dòng `\"\"\"…\"\"\"` giúp "
        "câu lệnh SQL dễ đọc; biểu thức `switch` với nhãn `case … ->` và `instanceof` kèm biến mẫu rút gọn mã rẽ nhánh.",
        "**Try-with-resources:** tự động đóng Connection, PreparedStatement và ResultSet ngay khi ra khỏi khối lệnh, "
        "ngăn rò rỉ tài nguyên kết nối.",
        "**Thư viện chuẩn mở rộng:** `java.util.HexFormat` chuyển đổi mảng byte sang chuỗi hex, kết hợp `java.time` và "
        "`java.util.zip` giúp xử lý thời gian, mã băm và nén tệp mà không cần thư viện ngoài.",
    ])

    r.h2("2.2. Thư viện giao diện Java Swing")
    r.h3("2.2.1. Giới thiệu")
    r.p("Swing (`javax.swing`) là bộ thư viện giao diện đồ họa gồm các thành phần nhẹ (lightweight) được vẽ hoàn toàn "
        "bằng Java nên hiển thị đồng nhất giữa các hệ điều hành. Hệ thống xây dựng giao diện trên các lớp chuẩn như "
        "JFrame, JDialog, JPanel, JTable, JComboBox, JSpinner và JTabbedPane.")
    r.h3("2.2.2. Mô hình sự kiện và Event Dispatch Thread")
    r.p("Swing vận hành theo hướng sự kiện: thao tác chuột, bàn phím hoặc máy quét mã vạch giả lập bàn phím (gõ dãy ký "
        "tự rồi gửi phím Enter) kích hoạt các bộ lắng nghe tương ứng. Để tránh xung đột trạng thái vẽ, mọi thao tác khởi "
        "tạo và cập nhật cây giao diện đều được điều phối trên luồng Event Dispatch Thread qua `SwingUtilities.invokeLater`.")
    r.h3("2.2.3. Quản lý bố cục và MigLayout")
    r.p("Thay vì đặt tọa độ cứng, Swing dùng các bộ quản lý bố cục (BorderLayout, FlowLayout, CardLayout) để cửa sổ tự "
        "co giãn theo độ phân giải. Với biểu mẫu nhập liệu nhiều cột và thanh điều hướng, dự án kết hợp thêm MigLayout "
        "(miglayout-swing 11.4) định nghĩa lưới bằng chuỗi ràng buộc ngắn gọn thay cho nhiều lớp JPanel lồng nhau.")
    r.h3("2.2.4. Bảng dữ liệu JTable và TableModel")
    r.p("JTable tách riêng dữ liệu (`TableModel`) khỏi cách vẽ từng ô (cell renderer). Ứng dụng khóa sửa trực tiếp trên "
        "ô bảng (`isCellEditable` trả về `false`) để buộc dữ liệu đi qua hộp thoại kiểm tra hợp lệ, đồng thời dùng bộ "
        "vẽ ô riêng cho cột tiền tệ căn phải và nhãn trạng thái.")
    r.h3("2.2.5. FlatLaf và vẽ thành phần tùy biến")
    r.p("FlatLaf (3.5.2) là giao diện phẳng mã nguồn mở cho Swing, hỗ trợ khử răng cưa chữ và đồng bộ bảng màu qua "
        "`UIManager`. Với các thành phần đồ họa chuyên biệt như biểu đồ doanh thu, biểu tượng vector hay dãy vạch mã "
        "Code 128, ứng dụng ghi đè `paintComponent(Graphics)` và vẽ trực tiếp bằng `Graphics2D`.")

    r.h2("2.3. Chuẩn kết nối cơ sở dữ liệu JDBC")
    r.p("JDBC là API chuẩn của Java làm việc với CSDL quan hệ thông qua trình điều khiển `org.xerial:sqlite-jdbc` "
        "(3.47.0.0). Mọi truy vấn có tham số trong dự án đều dùng `PreparedStatement` để gửi dữ liệu tách khỏi câu lệnh "
        "SQL, chặn tấn công SQL Injection; riêng ký tự đại diện `%` và `_` trong từ khóa tìm kiếm được thoát qua "
        "`ValidationUtils.escapeLikePattern` kèm mệnh đề `ESCAPE`. Bảng 2.1 tóm tắt các thành phần JDBC chính.")
    r.table("Các thành phần JDBC chính được sử dụng", ["Thành phần", "Vai trò trong ứng dụng"], [
        ("DriverManager", "Mở kết nối `jdbc:sqlite:shoestore.db` kèm cấu hình SQLiteConfig trong `DatabaseConnection`"),
        ("Connection", "Đại diện phiên kết nối; dùng `setAutoCommit(false)`, `commit()`, `rollback()` điều khiển giao dịch"),
        ("PreparedStatement", "Câu lệnh SQL tham số hóa; chống SQL Injection; trả số dòng tác động cho UPDATE có điều kiện"),
        ("ResultSet", "Duyệt tập kết quả theo từng dòng và ánh xạ cột sang đối tượng model"),
        ("RETURN_GENERATED_KEYS", "Thu nhận khóa chính tự tăng vừa chèn của hóa đơn, phiếu nhập để ghi bảng chi tiết"),
        ("SQLException", "Ngoại lệ truy cập CSDL; được tầng DAO bắt và chuyển thành thông báo lỗi tiếng Việt"),
    ], widths=[4.8, 11.2], font=12.0)

    r.h2("2.4. Hệ quản trị cơ sở dữ liệu SQLite")
    r.p("SQLite là thư viện CSDL quan hệ nhúng lưu toàn bộ lược đồ, chỉ mục và dữ liệu trong một tệp duy nhất "
        "(`shoestore.db`) ngay trong tiến trình ứng dụng, không cần cài đặt dịch vụ máy chủ. Khi khởi động, hệ thống bật "
        "kiểm tra khóa ngoại (`PRAGMA foreign_keys = ON`) và chế độ nhật ký ghi trước WAL (`PRAGMA journal_mode = WAL`) "
        "để luồng đọc không chặn luồng ghi. Do SQLite khóa ghi ở mức tệp CSDL, các kết nối dùng chế độ giao dịch "
        "`IMMEDIATE` kèm thời gian chờ `busy_timeout = 5000` ms để xếp hàng tuần tự khi có tranh chấp.")
    r.p("**Khả năng chuyển đổi hệ quản trị.** Tầng DAO thao tác qua SQL chuẩn; thư mục `database/` cung cấp sẵn ba tệp "
        "lược đồ tương đương cho SQLite, MySQL 8 và Microsoft SQL Server. Khi cần chuyển sang mô hình máy khách – máy "
        "chủ, chỉ cần thay trình điều khiển JDBC, chuỗi kết nối và hàm tách ngày trong truy vấn thống kê.")

    r.h2("2.5. Giao dịch và tính chất ACID")
    r.p("Giao dịch là một nhóm thao tác CSDL được thực hiện như một đơn vị không chia cắt, thỏa bốn tính chất:")
    r.bullets([
        "**Atomicity (nguyên tử):** mọi thao tác cùng thành công, hoặc không thao tác nào có hiệu lực.",
        "**Consistency (nhất quán):** giao dịch đưa CSDL từ trạng thái hợp lệ sang trạng thái hợp lệ (tồn kho và điểm "
        "tích lũy không âm).",
        "**Isolation (cô lập):** các giao dịch đồng thời không thấy trạng thái dở dang của nhau.",
        "**Durability (bền vững):** dữ liệu đã commit được giữ lại kể cả khi mất điện.",
    ])
    r.p("Khi lập hóa đơn hoặc nhập kho, hệ thống tắt tự cam kết bằng `setAutoCommit(false)`, chỉ `commit()` khi tất cả "
        "bước ghi phiếu, trừ/cộng kho và cập nhật điểm đều thành công, ngược lại gọi `rollbackQuietly` để hoàn tác.")

    r.h2("2.6. Kiến trúc phân tầng và mẫu thiết kế DAO")
    r.p("Kiến trúc phân tầng tách ứng dụng thành các tầng chỉ phụ thuộc một chiều từ trên xuống (`ui` → `service` → "
        "`dao` → `model`, cùng `config` và `util`). Mẫu thiết kế Data Access Object (DAO) gom toàn bộ SQL của từng thực "
        "thể vào một lớp riêng biệt, còn gói `service` chứa các thuật toán thuần độc lập giao diện và JDBC để kiểm thử "
        "đơn vị trực tiếp bằng JUnit.")

    r.h2("2.7. Băm mật khẩu bằng SHA-256 có muối ngẫu nhiên")
    r.p("Thay vì lưu mật khẩu dạng văn bản rõ, hệ thống sử dụng hàm băm mật mã một chiều SHA-256 (đầu ra 256 bit) kết "
        "hợp muối ngẫu nhiên (salt) sinh riêng cho từng tài khoản trong lớp `PasswordUtils`. Muối khiến hai người dùng "
        "đặt trùng mật khẩu vẫn có chuỗi băm khác nhau, vô hiệu hóa tấn công tra bảng băm dựng sẵn (rainbow table); "
        "bước xác thực dùng phép so sánh mảng byte thời gian hằng để tránh rò rỉ thông tin. Do SHA-256 có tốc độ tính "
        "nhanh hơn các hàm dẫn xuất khóa lặp chậm như PBKDF2 hay bcrypt, việc nâng cấp sang PBKDF2 được định hướng ở "
        "Chương 6.")

    r.h2("2.8. Phân tích thiết kế hướng đối tượng và UML")
    r.p("UML (Unified Modeling Language) là ngôn ngữ mô hình hóa trực quan cho hệ thống hướng đối tượng. Báo cáo sử dụng "
        "sơ đồ use case để xác định ranh giới chức năng theo tác nhân, sơ đồ lớp để biểu diễn cấu trúc tĩnh giữa tầng mô "
        "hình – DAO – nghiệp vụ, lưu đồ hoạt động để mô tả thuật toán giao dịch, kết hợp với sơ đồ luồng dữ liệu (DFD) "
        "và mô hình thực thể – quan hệ (ERD) cho thiết kế cơ sở dữ liệu.")

    r.h2("2.9. Cơ sở lý thuyết cho các chức năng nâng cao")
    r.p("Mục này trình bày lý thuyết của năm chức năng nâng cao: phân tích giỏ hàng, dự báo nhập hàng, khách hàng "
        "thân thiết và khuyến mãi, mã vạch, xuất báo cáo.")
    r.h3("2.9.1. Khai phá luật kết hợp và thuật toán Apriori")
    r.p("Khai phá luật kết hợp tìm các quan hệ “nếu – thì” giữa các hạng mục trong tập giao dịch; bài toán điển hình "
        "là phân tích giỏ hàng. Trong đề tài, mỗi hóa đơn là một giao dịch, mỗi sản phẩm (một biến thể cỡ/màu) là một "
        "hạng mục. Luật có dạng A → B, với D là tập hóa đơn, được đánh giá bằng ba chỉ số:")
    r.bullets([
        "**Độ hỗ trợ:** support(A → B) = số hóa đơn chứa cả A và B / |D|.",
        "**Độ tin cậy:** confidence(A → B) = support(A và B) / support(A), tức tỉ lệ hóa đơn có B trong các hóa đơn có A.",
        "**Độ nâng:** lift(A → B) = confidence(A → B) / support(B). Lift > 1: A và B đi cùng nhau nhiều hơn mức ngẫu "
        "nhiên; lift = 1: độc lập; lift < 1: ít đi cùng nhau.",
    ])
    r.p("Apriori (Agrawal và Srikant, 1994) dựa trên tính chất đóng xuống: mọi tập con của một tập phổ biến đều phổ "
        "biến, nên một sản phẩm không phổ biến thì mọi cặp chứa nó cũng không phổ biến. Thuật toán duyệt theo mức: (1) "
        "đếm từng sản phẩm, giữ tập L1 có support ≥ minSupport; (2) chỉ sinh cặp ứng viên từ L1, đếm và giữ L2; (3) từ "
        "mỗi cặp phổ biến sinh hai luật và giữ luật có confidence ≥ minConfidence. Đề tài cài đặt đến mức hai hạng mục "
        "(luật một sản phẩm → một sản phẩm), đủ cho gợi ý “khách lấy A thì gợi ý B” tại quầy.")
    r.h3("2.9.2. Dự báo nhu cầu nhập hàng bằng tốc độ bán trung bình")
    r.p("Mô hình trung bình động ước lượng tốc độ tiêu thụ hằng ngày `v` từ tổng lượng bán trong `N` ngày gần nhất "
        "(`v = sold / N`), suy ra số ngày còn đủ hàng `cover = stock / v`. Khi kết hợp kỳ dự trữ mong muốn `H` ngày và "
        "ngưỡng tồn kho an toàn `m` (`reorder_level`), lượng hàng cần bù là `ceil(v × H) + m − stock`. Mô hình dễ diễn "
        "giải với chủ cửa hàng trên tập dữ liệu ngắn hạn (công thức xử lý ngưỡng sàn cụ thể nêu tại QT17 và Mục 4.4.7).")
    r.h3("2.9.3. Chương trình khách hàng thân thiết và khuyến mãi")
    r.p("Chính sách giữ chân khách hàng kết hợp ba cơ chế: phân hạng thành viên (Đồng, Bạc, Vàng) theo tổng chi tiêu lũy "
        "kế; tích điểm theo giá trị thanh toán và quy đổi điểm thành tiền giảm; cùng ba dạng khuyến mãi có thời hạn "
        "(giảm phần trăm theo sản phẩm, mua X tặng Y theo công thức `floor(số lượng / (X + Y)) × Y`, và giảm phần trăm "
        "theo ngưỡng hóa đơn). Để tránh chồng chéo ưu đãi và bảo đảm số tiền phải trả không âm, hệ thống áp dụng thứ tự "
        "xếp chồng cố định: khuyến mãi → hạng thành viên → giảm thủ công → đổi điểm (chi tiết ngưỡng tại Mục 3.8 và 4.4.8).")
    r.h3("2.9.4. Mã vạch Code 128")
    r.p("Code 128 (ISO/IEC 15417) là mã vạch một chiều mật độ cao mã hóa trọn bộ 128 ký tự ASCII. Một mã gồm vùng yên "
        "tĩnh (10 module), ký tự Start, chuỗi ký tự dữ liệu, ký tự kiểm tra, ký tự Stop (13 module) và vùng yên tĩnh. "
        "Mỗi ký tự thông thường rộng 11 module gồm ba vạch đen và ba khoảng trắng xen kẽ (độ rộng 1–4 module). Ở bảng "
        "mã B (ASCII 32–126), giá trị ký hiệu là `v = ASCII(c) − 32`, Start B = 104, Stop = 106, và ký tự kiểm tra tính "
        "theo `check = (104 + Σ v_i × i) mod 103` (với `i` tính từ 1). Ví dụ với chuỗi `\"A\"`: `v_1 = 65 − 32 = 33`, "
        "`check = (104 + 33 × 1) mod 103 = 34`.")
    r.h3("2.9.5. Xuất báo cáo: Excel Office Open XML và PDF")
    r.p("Tệp `.xlsx` là gói nén ZIP chứa cây tài liệu XML theo chuẩn ECMA-376 (`[Content_Types].xml`, `xl/workbook.xml`, "
        "`xl/styles.xml`, `xl/worksheets/sheetN.xml`). Nhờ định dạng mở này, lớp `XlsxWriter` tự đóng gói tệp `.xlsx` "
        "nhiều trang tính chỉ bằng `java.util.zip`: chuỗi ghi dạng `inlineStr`, còn số nguyên và số thực gắn mã định "
        "dạng `#,##0` và `#,##0.00` để Excel tính toán được ngay. Với PDF, hệ thống gọi `JTable.print()` đưa bảng dữ "
        "liệu qua hộp thoại máy in ảo PDF của hệ điều hành nhằm bảo toàn dấu tiếng Việt.")

    r.h2("2.10. Công cụ và môi trường phát triển")
    r.p("Bảng 2.2 liệt kê các công cụ và thư viện sử dụng trong quá trình phát triển.")
    r.table("Công cụ và môi trường phát triển", ["Công cụ / Thư viện", "Phiên bản", "Mục đích sử dụng"], [
        ("JDK (Eclipse Temurin)", "21 LTS", "Biên dịch và thực thi ứng dụng Java 21"),
        ("Apache Maven / Wrapper", f"{F['maven_version']} / {F['mvnw_version']}", "Quản lý phụ thuộc, kiểm thử, đóng gói JAR"),
        ("FlatLaf & FlatLaf Extras", "3.5.2", "Giao diện phẳng Look and Feel cho Java Swing"),
        ("MigLayout Swing", "11.4", "Bố cục lưới cho biểu mẫu và thanh điều hướng"),
        ("SQLite JDBC (Xerial)", "3.47.0.0", "Trình điều khiển JDBC và CSDL SQLite nhúng"),
        ("JUnit Jupiter", "5.10.2", "Kiểm thử tự động thuật toán, DAO và phân quyền"),
        ("VS Code / IntelliJ IDEA", "Community", "Soạn thảo, gỡ lỗi mã nguồn Java"),
        ("Git & DB Browser SQLite", "2.x / 3.12", "Quản lý phiên bản mã nguồn và đối soát CSDL"),
        ("LibreOffice / MS Word", "24.2 / 2019", "Soạn thảo văn bản và kết xuất báo cáo PDF"),
    ], widths=[4.9, 2.3, 8.8], font=12.0)


# =====================================================================================
def ch3(r, F, img):
    r.h1("CHƯƠNG 3. KHẢO SÁT VÀ PHÂN TÍCH HỆ THỐNG")
    r.h2("3.1. Khảo sát hiện trạng")
    r.h3("3.1.1. Quy trình bán hàng thủ công tại cửa hàng giày dép")
    r.p("Quan sát tại các cửa hàng giày dép nhỏ cho thấy quy trình hiện tại như sau:")
    r.numbered([
        "Khách chọn mẫu, nhân viên vào kho tìm đúng cỡ và màu; nếu hết cỡ, nhân viên chỉ biết sau khi tìm.",
        "Nhân viên tra giá trên tem dán hộp giày, cộng bằng máy tính bỏ túi, tự trừ khuyến mãi (nếu nhớ chương "
        "trình đang chạy) rồi thu tiền, thối tiền.",
        "Hóa đơn ghi tay hoặc không ghi; khách quen được giảm giá theo trí nhớ của người bán.",
        "Cuối ngày, chủ cửa hàng cộng sổ để biết doanh thu; tồn kho được kiểm đếm định kỳ theo tuần hoặc tháng.",
        "Khi một cỡ bán hết, việc nhập lại dựa vào cảm nhận của chủ cửa hàng; phiếu nhập ghi trong sổ riêng.",
    ])
    r.h3("3.1.2. Những tồn tại của hiện trạng")
    r.table("Các vấn đề của quy trình thủ công và hệ quả", ["STT", "Vấn đề", "Hệ quả"], [
        ("1", "Tồn kho không tách theo cỡ, màu và không cập nhật khi bán", "Báo còn hàng nhưng hết cỡ; tồn đọng cỡ ít bán"),
        ("2", "Tính tiền và trừ khuyến mãi thủ công", "Sai tiền với hàng đơn giá cao; khuyến mãi áp dụng không đồng đều"),
        ("3", "Không lưu lịch sử mua của khách", "Không phân hạng, không tích điểm; không biết khách quen"),
        ("4", "Không có dữ liệu bán hàng tập trung", "Không biết doanh thu theo ngày, tháng; không biết mẫu nào hay được mua cùng nhau"),
        ("5", "Nhập hàng theo cảm tính", "Hết hàng mẫu bán chạy, dư hàng mẫu bán chậm"),
        ("6", "Không phân quyền, không ghi vết thao tác", "Khó xác định trách nhiệm khi lệch tiền hoặc lệch kho"),
        ("7", "Khách không tự xem được sản phẩm còn hàng", "Phải gọi điện hỏi từng cỡ, cửa hàng mất khách ngoài giờ"),
    ], widths=[1.2, 7.4, 7.4], font=12.0, center_cols=(0,))
    r.h3("3.1.3. Kết luận về hiện trạng")
    r.p("Cửa hàng cần một công cụ: (1) theo dõi tồn kho đến từng biến thể cỡ/màu và trừ kho ngay khi bán; (2) tính "
        "tiền, khuyến mãi, hạng và điểm tự động theo cùng một quy tắc; (3) lưu dữ liệu bán hàng để thống kê và gợi ý; "
        "(4) chạy trên một máy tính không cần Internet. Đây là cơ sở của giải pháp ở mục 3.2.")

    r.h2("3.2. Giải pháp đề xuất")
    r.p("Đề tài đề xuất ứng dụng desktop chạy cục bộ trên tệp CSDL SQLite, trong đó mỗi biến thể cỡ/màu được định danh "
        "bằng một mã sản phẩm và mã vạch riêng để kiểm soát tồn kho chính xác đến từng đôi giày. Mọi giao dịch bán hàng "
        "tại quầy, đặt đơn từ cổng khách hàng và nhập kho đều thực thi nguyên tử kèm cơ chế tự động tính ưu đãi, phân "
        "quyền ba vai trò và ghi vết kiểm toán. Toàn bộ 17 yêu cầu chức năng (bao gồm 5 nhóm chức năng nâng cao) được "
        "tổng hợp tại Bảng 3.2; hệ thống chỉ cần máy tính phổ thông cài Java 21, máy quét mã vạch USB là tùy chọn.")

    r.h2("3.3. Yêu cầu chức năng")
    r.table("Danh sách yêu cầu chức năng", ["Mã", "Chức năng", "Mô tả", "Tác nhân"], [
        ("CN01", "Đăng nhập, đăng xuất", "Xác thực tài khoản; chặn tài khoản bị khóa; ghi nhật ký; mở giao diện theo vai trò", "Tất cả"),
        ("CN02", "Đăng ký khách hàng", "Khách tự tạo tài khoản kèm hồ sơ khách hàng (họ tên, số điện thoại, địa chỉ)", "Khách hàng"),
        ("CN03", "Quản lý sản phẩm", "CRUD và lọc sản phẩm theo cỡ, màu, thương hiệu, giá, tồn kho, mã vạch, mức đặt lại", "QTV (NV xem)"),
        ("CN04", "Quản lý danh mục", "Thêm, sửa, xóa danh mục & thương hiệu; chặn xóa danh mục còn sản phẩm", "QTV (NV xem)"),
        ("CN05", "Quản lý khách hàng", "Thêm, sửa, tìm kiếm khách hàng (xóa: QTV); xem điểm, hạng thành viên, tổng chi tiêu", "QTV, NV"),
        ("CN06", "Quản lý nhân viên", "CRUD hồ sơ nhân viên; cấp tài khoản, đổi mật khẩu, khóa/mở khóa tài khoản", "QTV"),
        ("CN07", "Bán hàng tại quầy (POS)", "Giỏ hàng, kiểm tra tồn, chọn khách, tính ưu đãi/tiền thối, lưu giao dịch và in hóa đơn", "QTV, NV"),
        ("CN08", "Nhập kho", "Lập phiếu nhập nhiều dòng trong một giao dịch (cộng tồn, cập nhật giá nhập); tra cứu lịch sử", "QTV (NV xem)"),
        ("CN09", "Tra cứu hóa đơn", "Tìm kiếm hóa đơn theo mã, khách, nhân viên; xem chi tiết dòng hàng và các khoản giảm", "QTV, NV"),
        ("CN10", "Thống kê", "Tổng hợp KPI, biểu đồ doanh thu ngày/tháng và danh sách sản phẩm tồn kho thấp", F['cn10_actor']),
        ("CN11", "Nhật ký hoạt động", "Ghi và lọc lịch sử đăng nhập, thêm/sửa/xóa, bán hàng, nhập kho theo người dùng/vai trò", F['cn11_actor']),
        ("CN12", "Cổng mua sắm khách", "Duyệt mẫu giày theo danh mục/cỡ, giỏ hàng áp dụng ưu đãi/đổi điểm, đặt đơn, sửa hồ sơ", "Khách hàng"),
        ("CN13", "Gợi ý mua kèm (Apriori)", "Khai phá luật kết hợp để gợi ý phụ kiện/mẫu mua kèm tại POS; bảng phân tích support/conf/lift", "NV (POS), QTV"),
        ("CN14", "Gợi ý nhập hàng", "Tính tốc độ bán trung bình, ngày đủ hàng, số lượng đề xuất và tạo phiếu nhập trực tiếp", F['cn14_actor']),
        ("CN15", "Hạng & khuyến mãi", "Hạng Đồng/Bạc/Vàng (0/3/5%), tích 1đ/10.000đ, đổi 1đ = 100đ; 3 loại khuyến mãi tự động", "Tất cả (KM: QTV)"),
        ("CN16", "Mã vạch Code 128", "Sinh mã vạch, xem trước/in tem Code 128 hoặc lưu PNG; quét mã + Enter tại quầy POS", "QTV, NV"),
        ("CN17", "Xuất Excel, In / PDF", "Xuất bảng dữ liệu ra tệp .xlsx (đơn hoặc đa sheet); in bảng hoặc lưu PDF qua máy in ảo", "QTV, NV"),
    ], widths=[1.4, 3.5, 8.3, 2.8], font=11.0, center_cols=(0,))
    r.p("Ghi chú: QTV – quản trị viên (ADMIN); NV – nhân viên bán hàng (STAFF); “NV xem” là nhân viên chỉ có quyền tra cứu.",
        indent=False, size=12, italic=True)

    r.h2("3.4. Yêu cầu phi chức năng")
    r.bullets([
        "**Hiệu năng:** thêm sản phẩm vào giỏ và tính lại tiền phản hồi tức thì trên máy cấu hình phổ thông; thanh toán "
        "một hóa đơn là một giao dịch SQLite cục bộ.",
        "**Đúng đắn dữ liệu:** tồn kho và điểm tích lũy không bao giờ âm (CHECK ở CSDL và UPDATE có điều kiện); hóa đơn, "
        "tồn kho, điểm luôn nhất quán nhờ giao dịch.",
        "**Bảo mật:** mật khẩu băm SHA-256 có muối; truy vấn tham số hóa; mỗi thao tác ghi kiểm tra vai trò ở tầng DAO "
        "qua `PermissionGuard`, không chỉ ẩn nút trên giao diện; khách hàng chỉ đọc được dữ liệu của chính mình.",
        "**Dễ dùng:** giao diện tiếng Việt, bố cục thống nhất giữa các màn hình, thông báo lỗi nêu rõ nguyên nhân; "
        "phím Enter dùng cho đăng nhập, tìm kiếm và quét mã.",
        "**Bảo trì, mở rộng:** mã phân tầng; thuật toán nằm trong tầng service có kiểm thử tự động; thêm chức năng "
        "mới chỉ cần bổ sung DAO/service và panel.",
        "**Tương thích, triển khai:** chạy trên Windows, Linux, macOS có Java 21; một lệnh build/chạy qua Maven "
        "Wrapper; CSDL tự tạo ở lần chạy đầu.",
    ])

    r.h2("3.5. Xác định tác nhân và sơ đồ use case")
    r.p("Hệ thống có ba tác nhân. **Nhân viên bán hàng** (STAFF) thực hiện nghiệp vụ hằng ngày: bán hàng, quản lý "
        "khách hàng, tra cứu sản phẩm, hóa đơn, phiếu nhập, in tem mã vạch. **Quản trị viên** (ADMIN) kế thừa mọi use "
        "case của nhân viên, thêm quản lý sản phẩm, danh mục, nhập kho, nhân viên và tài khoản, khuyến mãi, thống kê, "
        "phân tích và nhật ký. **Khách hàng** (CUSTOMER) đăng ký, xem sản phẩm, đặt hàng, xem đơn hàng và điểm. Nhà "
        "cung cấp chỉ là nguồn dữ liệu của phiếu nhập, không đăng nhập hệ thống. Quan hệ được thể hiện ở Hình 3.1.")
    r.figure(img("docs", "diagrams", "01_usecase_tong_quat.png"), "Sơ đồ use case tổng quát của hệ thống",
             width_cm=15.0, max_height_cm=11.5)

    r.h2("3.6. Đặc tả use case")
    uc_w = (4.2, 11.8)

    r.h3("3.6.1. Use case “Bán hàng tại quầy”")
    r.uc_table("Đặc tả use case Bán hàng tại quầy", [
        ("Tên use case", "Bán hàng tại quầy và in hóa đơn"),
        ("Tác nhân", "Nhân viên bán hàng, quản trị viên"),
        ("Tiền điều kiện", "Đã đăng nhập vai trò nhân viên hoặc quản trị; kho có sản phẩm đang kinh doanh còn hàng"),
        ("Luồng chính", "1. Quét mã vạch (hoặc nhập mã rồi nhấn Enter) hay chọn sản phẩm từ danh sách kèm số lượng.\n"
                        "2. Hệ thống đối chiếu tồn kho, thêm sản phẩm vào giỏ (cộng dồn nếu trùng mã), cập nhật tổng tiền và làm mới danh sách gợi ý mua kèm.\n"
                        "3. Chọn khách hàng thành viên (mặc định khách lẻ); hệ thống tự tính khuyến mãi và giảm theo hạng; thu ngân có thể nhập giảm thêm, chọn đổi điểm và nhập tiền khách đưa.\n"
                        "4. Xác nhận thanh toán: hệ thống tính lại toàn bộ ưu đãi, lưu hóa đơn và chi tiết, trừ tồn kho, cập nhật điểm và tổng chi tiêu trong cùng một giao dịch.\n"
                        "5. Hiển thị biên lai chi tiết từng khoản giảm để in và làm mới giỏ hàng."),
        ("Luồng ngoại lệ", "2a. Mã không khớp hoặc vượt tồn kho: thông báo nguyên nhân và số lượng còn lại, giữ nguyên giỏ.\n"
                           "4a. Giỏ trống hoặc tiền khách đưa nhỏ hơn số phải trả: từ chối thanh toán và báo lỗi.\n"
                           "4b. Tồn kho hoặc điểm tích lũy vừa biến động không còn đủ: hoàn tác toàn bộ giao dịch."),
        ("Hậu điều kiện", "Hóa đơn mới được ghi nhận; tồn kho, điểm tích lũy và tổng chi tiêu cập nhật nhất quán"),
    ], widths=uc_w, font=12.0)

    r.h3("3.6.2. Use case “Gợi ý mua kèm và phân tích luật kết hợp”")
    r.uc_table("Đặc tả use case Gợi ý mua kèm", [
        ("Tên use case", "Gợi ý mua kèm bằng luật kết hợp Apriori"),
        ("Tác nhân", "Nhân viên bán hàng (nhận gợi ý tại quầy), quản trị viên (phân tích và điều chỉnh ngưỡng)"),
        ("Tiền điều kiện", "Đã đăng nhập; cơ sở dữ liệu có lịch sử hóa đơn bán hàng"),
        ("Luồng chính", f"1. Khi mở màn hình bán hàng, hệ thống khai phá luật kết hợp trên hóa đơn {F['apriori_days']} ngày gần nhất với ngưỡng mặc định support ≥ {F['apriori_support']}, confidence ≥ {F['apriori_conf']}.\n"
                        "2. Khi giỏ hàng thay đổi, hệ thống lọc tối đa 5 sản phẩm hệ quả có tiền đề nằm trong giỏ (loại trừ mặt hàng đã có trong giỏ hoặc hết hàng) để thu ngân chọn thêm nhanh.\n"
                        "3. Tại màn hình Phân tích, quản trị viên chọn khoảng ngày và ngưỡng tùy chỉnh để xem bảng luật (số hóa đơn, support, confidence, lift) hoặc xuất ra Excel."),
        ("Luồng ngoại lệ", "2a/3a. Không có cặp sản phẩm nào đạt ngưỡng hoặc khoảng ngày không có hóa đơn: danh sách rỗng."),
        ("Hậu điều kiện", "Không làm thay đổi dữ liệu giao dịch"),
    ], widths=uc_w, font=12.0)

    r.h3("3.6.3. Use case “Khuyến mãi, hạng thành viên và đổi điểm”")
    r.uc_table("Đặc tả use case Khuyến mãi, hạng thành viên và đổi điểm", [
        ("Tên use case", "Quản lý khuyến mãi và áp dụng hạng thành viên, đổi điểm khi thanh toán"),
        ("Tác nhân", "Quản trị viên (cấu hình khuyến mãi); nhân viên và khách hàng (thụ hưởng khi thanh toán)"),
        ("Tiền điều kiện", "Chương trình khuyến mãi đang bật và nằm trong hạn hiệu lực; khách có hồ sơ thành viên"),
        ("Luồng chính", "1. Quản trị viên tạo chương trình thuộc một trong ba loại (giảm % sản phẩm, mua X tặng Y, giảm % hóa đơn), thiết lập tham số và khoảng ngày áp dụng.\n"
                        "2. Khi lập đơn, hệ thống tự chọn khuyến mãi có lợi nhất, tính tiếp mức giảm theo hạng thành viên, trừ khoản giảm thủ công và quy đổi số điểm khách yêu cầu.\n"
                        "3. Sau thanh toán, hóa đơn lưu tách bạch từng khoản giảm; khách được trừ điểm đã đổi, cộng điểm mới tích và cộng dồn tổng chi tiêu để xét hạng cho lần mua kế tiếp."),
        ("Luồng ngoại lệ", "1a. Tham số ngoài miền hợp lệ (phần trăm ngoài 1–100, X hoặc Y ≤ 0, ngày kết thúc trước ngày bắt đầu): báo lỗi.\n"
                           "2a. Khách lẻ vãng lai: chỉ hưởng khuyến mãi, không áp dụng giảm hạng hay tích/đổi điểm.\n"
                           "3a. Tranh chấp đổi điểm đồng thời vượt số dư: hủy giao dịch, giữ nguyên điểm của khách."),
        ("Hậu điều kiện", "Các khoản giảm trên hóa đơn, số dư điểm và tổng chi tiêu của khách hoàn toàn khớp nhau"),
    ], widths=uc_w, font=12.0)

    r.h3("3.6.4. Use case “Đăng nhập”")
    r.uc_table("Đặc tả use case Đăng nhập", [
        ("Tên use case", "Đăng nhập hệ thống"),
        ("Tác nhân", "Quản trị viên, nhân viên bán hàng, khách hàng"),
        ("Tiền điều kiện", "Tài khoản đã tồn tại và đang ở trạng thái hoạt động"),
        ("Luồng chính", "1. Người dùng nhập tên đăng nhập và mật khẩu trên màn hình đăng nhập rồi nhấn Enter.\n"
                        "2. Hệ thống đối chiếu mật khẩu băm có muối, kiểm tra cờ hoạt động, khởi tạo phiên làm việc và ghi nhật ký đăng nhập thành công.\n"
                        "3. Mở khung quản trị/bán hàng đối với quản trị viên và nhân viên, hoặc mở cổng mua sắm đối với khách hàng."),
        ("Luồng ngoại lệ", "2a. Sai thông tin hoặc tài khoản bị khóa: báo lỗi xác thực, ghi nhận sự kiện đăng nhập thất bại.\n"
                           "1a. Khách mới chưa có tài khoản: mở hộp thoại tự đăng ký tài khoản khách hàng."),
        ("Hậu điều kiện", "Phiên người dùng được thiết lập làm căn cứ kiểm tra phân quyền cho mọi thao tác tiếp theo"),
    ], widths=uc_w, font=12.0)

    r.h3("3.6.5. Use case “Nhập kho”")
    r.uc_table("Đặc tả use case Nhập kho", [
        ("Tên use case", "Lập phiếu nhập hàng vào kho"),
        ("Tác nhân", "Quản trị viên"),
        ("Tiền điều kiện", "Đã đăng nhập với vai trò quản trị viên; danh mục sản phẩm đã được khai báo"),
        ("Luồng chính", "1. Mở màn hình nhập kho, chọn hoặc nhập tên nhà cung cấp.\n"
                        "2. Chọn từng mặt hàng, nhập số lượng và đơn giá nhập để đưa vào danh sách chờ của phiếu.\n"
                        "3. Xác nhận lưu phiếu: hệ thống ghi phiếu nhập, chi tiết dòng nhập, cộng tồn kho và cập nhật giá nhập mới cho từng sản phẩm trong một giao dịch."),
        ("Luồng ngoại lệ", "2a/3a. Số lượng hoặc giá nhập ≤ 0, hay danh sách phiếu đang rỗng: cảnh báo và không lưu.\n"
                           "3b. Phát sinh lỗi ghi dữ liệu giữa chừng: hoàn tác toàn bộ phiếu, tồn kho không thay đổi."),
        ("Hậu điều kiện", "Phiếu nhập mới được lưu trữ; số lượng tồn và giá nhập của sản phẩm tăng tương ứng"),
    ], widths=uc_w, font=12.0)

    r.h3("3.6.6. Use case “Khách hàng đặt hàng trực tuyến”")
    r.uc_table("Đặc tả use case Khách hàng đặt hàng trực tuyến", [
        ("Tên use case", "Duyệt sản phẩm và đặt đơn trên cổng mua sắm khách hàng"),
        ("Tác nhân", "Khách hàng"),
        ("Tiền điều kiện", "Đã đăng nhập tài khoản vai trò khách hàng gắn với hồ sơ thành viên"),
        ("Luồng chính", "1. Khách lọc mẫu giày theo danh mục hoặc cỡ giày, xem chi tiết và thêm sản phẩm còn hàng vào giỏ.\n"
                        "2. Tại giỏ hàng, hệ thống tự áp dụng khuyến mãi và mức giảm hạng thành viên; khách tùy chọn tích dùng điểm tích lũy và gửi đơn đặt hàng.\n"
                        "3. Hệ thống thực thi giao dịch lập đơn (không có khoản giảm thủ công), trừ tồn kho, cập nhật điểm và hiển thị đơn trong lịch sử mua hàng cá nhân."),
        ("Luồng ngoại lệ", "1a/3a. Sản phẩm vừa hết hàng trong lúc đặt: hoàn tác giao dịch và thông báo số lượng tồn thực tế."),
        ("Hậu điều kiện", "Đơn hàng trực tuyến được ghi nhận đồng bộ vào danh sách hóa đơn chung của cửa hàng"),
    ], widths=uc_w, font=12.0)

    r.h2("3.7. Sơ đồ luồng dữ liệu và quy trình nghiệp vụ")
    r.p("Sơ đồ luồng dữ liệu mức ngữ cảnh (Hình 3.2) biểu diễn hệ thống như một tiến trình trung tâm trao đổi thông tin "
        "với bốn tác nhân ngoài gồm nhân viên bán hàng, quản trị viên, khách hàng và nhà cung cấp.")
    r.figure(img("docs", "diagrams", "02_dfd_ngu_canh.png"), "Sơ đồ luồng dữ liệu mức ngữ cảnh (DFD mức 0)",
             width_cm=14.5, max_height_cm=8.0)
    r.p("Lưu đồ Hình 3.3 mô tả quy trình bán hàng và thanh toán tại quầy với hai chốt kiểm soát là đối chiếu tồn kho "
        "khi thêm giỏ và giao dịch nguyên tử khi chốt đơn (luồng khách tự đặt đơn trực tuyến tuân theo đặc tả ở Bảng 3.8 "
        "và dùng chung cơ chế giao dịch thanh toán này).")
    r.figure(img("docs", "diagrams", "03_luu_do_ban_hang.png"), "Lưu đồ quy trình bán hàng và thanh toán tại quầy",
             width_cm=8.5, max_height_cm=11.5)

    r.h2("3.8. Quy tắc nghiệp vụ")
    r.table("Các quy tắc nghiệp vụ của hệ thống", ["Mã", "Quy tắc"], [
        ("QT01", "Mã sản phẩm, mã danh mục, mã khách hàng, mã nhân viên, mã hóa đơn, mã phiếu nhập là duy nhất; tên đăng "
                 "nhập duy nhất, không phân biệt hoa thường (COLLATE NOCASE)."),
        ("QT02", "Số lượng bán không vượt tồn kho; tồn kho không bao giờ âm (CHECK stock_quantity ≥ 0 và UPDATE có điều kiện "
                 "stock_quantity ≥ số lượng)."),
        ("QT03", "Đơn giá được chốt vào invoice_items.unit_price lúc bán; đổi giá sau đó không làm đổi hóa đơn cũ."),
        ("QT04", "Khách lẻ: customer_id của hóa đơn là NULL. Xóa khách hàng thì hóa đơn cũ được giữ, customer_id chuyển "
                 "thành NULL (ON DELETE SET NULL)."),
        ("QT05", "Không xóa được danh mục còn sản phẩm và nhân viên đã lập hóa đơn (ON DELETE RESTRICT)."),
        ("QT06", "Tài khoản có active = 0 không đăng nhập được; mật khẩu tối thiểu 6 ký tự; tên đăng nhập 3–50 ký tự gồm "
                 "chữ, số, dấu chấm, gạch dưới, gạch ngang."),
        ("QT07", "Số điện thoại bắt đầu bằng 0, gồm 10–11 chữ số."),
        ("QT08", "Nhập kho: số lượng là số nguyên dương; tồn kho tăng đúng số lượng nhập và giá nhập của sản phẩm cập nhật "
                 "theo lần nhập mới nhất; toàn bộ phiếu ghi trong một giao dịch."),
        ("QT09", f"Hạng thành viên theo tổng chi tiêu trước hóa đơn: Đồng (< {F['tier_bac']} đ, 0%), Bạc (≥ {F['tier_bac']} đ, 3%), "
                 f"Vàng (≥ {F['tier_vang']} đ, 5%)."),
        ("QT10", "Thứ tự giảm: khuyến mãi → hạng thành viên (trên phần còn lại) → giảm thủ công → đổi điểm; mỗi khoản bị "
                 "chặn bởi số tiền còn lại, số tiền phải trả ≥ 0."),
        ("QT11", "Điểm tích = floor(số tiền phải trả / 10.000), chỉ với khách có hồ sơ. Đổi 1 điểm = 100 đ; số điểm đổi ≤ "
                 "điểm hiện có và ≤ floor(số tiền còn lại / 100)."),
        ("QT12", "Khuyến mãi chỉ áp dụng khi active = 1 và ngày bắt đầu ≤ hôm nay ≤ ngày kết thúc (tính cả hai đầu). Mỗi "
                 "dòng nhận tối đa một khuyến mãi sản phẩm (khoản giảm lớn nhất); mỗi hóa đơn tối đa một khuyến mãi hóa đơn."),
        ("QT13", "Mua X tặng Y: số đơn vị miễn phí = floor(số lượng / (X + Y)) × Y. Giảm % hóa đơn chỉ khi tổng tiền hàng ≥ ngưỡng tối thiểu."),
        ("QT14", "Khách hàng không được giảm giá thủ công; khách chỉ đọc và đặt hàng trên dữ liệu của chính mình."),
        ("QT15", "Tiền khách đưa tại quầy phải ≥ số tiền phải trả; tiền thối = tiền khách đưa − số phải trả."),
        ("QT16", "Luật kết hợp chỉ giữ cặp đạt ngưỡng support và confidence; gợi ý loại sản phẩm đã có trong giỏ và sản phẩm hết hàng."),
        ("QT17", "Số lượng đề xuất nhập = max(ceil(v × H) + m − tồn, (tồn ≤ m) ? 2m − tồn : 0); bỏ qua sản phẩm “Ngừng kinh doanh”."),
        ("QT18", "Mã vạch chỉ gồm ký tự ASCII 32–126, là duy nhất (chỉ mục duy nhất có điều kiện); bỏ trống thì hệ thống tự "
                 "sinh “8936” + 9 chữ số của id sản phẩm."),
    ], widths=[1.5, 14.5], font=11.0, center_cols=(0,))

    r.h2("3.9. Phân quyền chức năng theo vai trò")
    r.p("Ba vai trò người dùng (`ADMIN`, `STAFF`, `CUSTOMER`) được kiểm soát ở cả hai tầng: giao diện ẩn hoặc khóa các "
        "điều khiển không thuộc thẩm quyền, đồng thời tầng DAO/nghiệp vụ gọi `PermissionGuard` chặn trực tiếp mọi lệnh "
        "trái quyền bằng ngoại lệ `IllegalStateException` (Bảng 3.10).")
    r.table("Ma trận phân quyền chức năng", ["Chức năng", "ADMIN", "STAFF", "CUSTOMER"],
            F["perm_rows"] if isinstance(F["perm_rows"], list) else [("⟨perm_rows⟩", "", "", "")],
            widths=[7.6, 2.8, 2.8, 2.8], font=12.0, center_cols=(1, 2, 3))
    r.p("Ghi chú: Mọi thao tác không có quyền (“Không”, “Chỉ xem”, ngoài phạm vi “Của mình”) đều bị chặn cứng ở tầng DAO.",
        indent=False, size=12, italic=True)

    r.h2("3.10. Truy vết yêu cầu")
    r.p("Bảng 3.11 ánh xạ các nhóm yêu cầu chức năng (CN01–CN17) sang các lớp cài đặt và bảng dữ liệu tương ứng.")
    r.table("Truy vết nhóm yêu cầu chức năng sang lớp cài đặt và dữ liệu",
            ["Nhóm yêu cầu", "Lớp cài đặt chính", "Bảng dữ liệu chính"],
            F["trace_rows"] if isinstance(F["trace_rows"], list) else [("⟨trace_rows⟩", "", "")],
            widths=[4.4, 7.0, 4.6], font=12.0)
