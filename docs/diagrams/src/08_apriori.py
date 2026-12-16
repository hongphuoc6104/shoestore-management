"""Hình 8: Quy trình khai phá luật kết hợp Apriori và gợi ý mua kèm tại quầy POS."""
from _mpl import (canvas, save, box, frame, arrow, polyline, text, label_on,
                  TEAL, TEAL_BG, DARK, ORANGE, BLUE, BLUE_BG,
                  PURPLE, PURPLE_BG, YELLOW_BG)

W, H = 16.0, 15.2
fig, ax = canvas(W, H)

frame(ax, 0.15, 0.18, 15.85, 15.02,
      "Quy trình khai phá luật kết hợp Apriori & gợi ý mua kèm (AprioriService)",
      ec=DARK, fc="#FAFAFA", lw=1.25, size=8.3)

# ── Giai đoạn 1: Pipeline 4 bước khai phá luật từ CSDL ──
frame(ax, 0.35, 6.65, 15.65, 14.30,
      "Giai đoạn 1 — Khai phá tập phổ biến & sinh luật kết hợp từ lịch sử hóa đơn",
      ec=PURPLE, fc="#FAF6FC", lw=1.1, size=7.5)

YC, CH, YH = 10.65, 5.20, 12.92
# Bước 1
box(ax, 2.25, YC, 3.35, CH, "", fc="#FFFFFF", ec=BLUE, lw=1.1)
box(ax, 2.25, YH, 3.35, 0.66, "Bước 1. Trích xuất giao dịch", fc=BLUE, ec=BLUE,
    color="white", size=6.6, weight="bold", round_=0.06)
text(ax, 2.25, 10.28,
     "AnalyticsDao\n.transactionsForPos(from, to)\n\n"
     "• Cửa sổ: DEFAULT_DAYS = 90\n"
     "• JOIN invoices & invoice_items\n"
     "• Gom mỗi HĐ thành tập mã SP\n"
     "  phân biệt Set<Integer>\n\n"
     "Ví dụ D (N giao dịch):\n"
     "T₁ = {SP003, SP015}\n"
     "T₂ = {SP003, SP015, SP017}\n"
     "T₃ = {SP001, SP015} ...",
     size=5.65, color=DARK)

# Bước 2
box(ax, 6.08, YC, 3.35, CH, "", fc="#FFFFFF", ec=TEAL, lw=1.1)
box(ax, 6.08, YH, 3.35, 0.66, "Bước 2. Tập phổ biến L₁", fc=TEAL, ec=TEAL,
    color="white", size=6.6, weight="bold", round_=0.06)
text(ax, 6.08, 10.28,
     "Quét D lần 1, đếm số giao dịch\n"
     "chứa từng sản phẩm x:\n\n"
     "support(x) = count(x) / N\n\n"
     "• Giữ các phần tử thỏa:\n"
     "  support(x) ≥ minSupport\n"
     "  (mặc định minSupport = 5%)\n\n"
     "• Loại sớm sản phẩm hiếm\n"
     "  ⇒ thu hẹp tổ hợp ứng viên.",
     size=5.65, color=DARK)

# Bước 3
box(ax, 9.92, YC, 3.35, CH, "", fc="#FFFFFF", ec=PURPLE, lw=1.1)
box(ax, 9.92, YH, 3.35, 0.66, "Bước 3. Mở rộng Cₖ → Lₖ", fc=PURPLE, ec=PURPLE,
    color="white", size=6.6, weight="bold", round_=0.06)
text(ax, 9.92, 10.28,
     "Lặp k = 2, 3, ... đến khi Lₖ = ∅:\n\n"
     "1) Kết nối: Lₖ₋₁ ⋈ Lₖ₋₁ → Cₖ\n"
     "2) Cắt tỉa Apriori:\n"
     "   Loại c ∈ Cₖ nếu có tập con\n"
     "   (k−1) phần tử ∉ Lₖ₋₁\n"
     "   (tính chất đóng xuống)\n"
     "3) Quét D đếm support(c):\n"
     "   Lₖ = {c ∈ Cₖ | sup(c) ≥ 5%}\n\n"
     "⇒ Thu được tập phổ biến Lₖ.",
     size=5.65, color=DARK)

# Bước 4
box(ax, 13.75, YC, 3.35, CH, "", fc="#FFFFFF", ec=ORANGE, lw=1.1)
box(ax, 13.75, YH, 3.35, 0.66, "Bước 4. Sinh & xếp hạng luật", fc=ORANGE, ec=ORANGE,
    color="white", size=6.55, weight="bold", round_=0.06)
text(ax, 13.75, 10.28,
     "Từ mỗi cặp {A, B} ∈ L₂,\n"
     "xét A ⇒ B và B ⇒ A:\n\n"
     "conf(A⇒B) = sup(A∪B) / sup(A)\n"
     "lift(A⇒B) = conf(A⇒B) / sup(B)\n\n"
     "• Lọc: conf ≥ minConfidence\n"
     "  (mặc định 30%)\n"
     "• Sắp xếp RULE_ORDER:\n"
     "  lift ↓ → conf ↓ → sup ↓\n"
     "⇒ List<AssociationRule>",
     size=5.65, color=DARK)

arrow(ax, (3.93, YC), (4.40, YC), color=DARK, lw=1.2, mscale=10)
arrow(ax, (7.76, YC), (8.24, YC), color=DARK, lw=1.2, mscale=10)
arrow(ax, (11.60, YC), (12.07, YC), color=DARK, lw=1.2, mscale=10)

# Mũi tên lặp k dưới Bước 3
polyline(ax, [(10.75, 8.05), (10.75, 7.25), (9.10, 7.25), (9.10, 8.05)], color=PURPLE, lw=0.95)
label_on(ax, 9.92, 6.98, "lặp tăng k khi Lₖ ≠ ∅", size=5.75, color=PURPLE, bg="#FAF6FC", style="italic")

# ── Giai đoạn 2: Ứng dụng luật kết hợp ──
frame(ax, 0.35, 0.42, 15.65, 5.95,
      "Giai đoạn 2 — Gợi ý mua kèm thời gian thực tại quầy POS & bảng phân tích quản trị",
      ec=TEAL, fc="#F2FBF9", lw=1.1, size=7.5)

Y2 = 2.95
box(ax, 2.22, Y2, 3.22, 2.75,
    "Giỏ hàng hiện tại tại POS\n(InvoicePanel)\n\n"
    "cartIds = {SP003, ...}\n"
    "excludeIds = {\n"
    "  SP hết hàng,\n"
    "  SP ngừng kinh doanh\n}",
    fc=BLUE_BG, ec=BLUE, size=5.8)

box(ax, 6.52, Y2, 4.22, 2.90,
    "AprioriService.suggestForCart(\nrules, cartIds, excludeIds, max)\n\n"
    "1. Chọn luật có antecedent ∈ cartIds\n"
    "2. Loại consequent ∈ cartIds (đã có)\n"
    "3. Loại consequent ∈ excludeIds\n"
    "4. Ưu tiên theo lift ↓, lấy tối đa\n"
    "   max mã sản phẩm phân biệt",
    fc=YELLOW_BG, ec="#F9A825", size=5.75, lw=1.1)

box(ax, 10.62, Y2, 2.86, 2.75,
    "Khung \"Gợi ý mua kèm\"\ntrên InvoicePanel\n\n"
    "• Hiện tên SP, giá bán,\n  nút \"+ Thêm\" 1 chạm\n"
    "• Ví dụ: Giày chạy bộ\n  ⇒ gợi ý Tất Dri-FIT",
    fc=TEAL_BG, ec=TEAL, size=5.75)

arrow(ax, (3.83, Y2), (4.41, Y2), color=TEAL, lw=1.15)
arrow(ax, (8.63, Y2), (9.19, Y2), color=TEAL, lw=1.15)

box(ax, 13.95, Y2, 3.00, 2.90,
    "Màn hình Phân tích\n(AnalyticsPanel — ADMIN)\n\n"
    "• Tùy chỉnh số ngày,\n  minSupport, minConfidence\n"
    "• Bảng luật: SP gốc → gợi ý,\n  Số HĐ, Support, Conf, Lift\n"
    "• Xuất Excel (.xlsx) / In PDF",
    fc=PURPLE_BG, ec=PURPLE, size=5.65)

# Luồng từ Bước 4 đi bên phải tiêu đề Giai đoạn 2 rồi phân nhánh ở y = 4.90 (dưới tiêu đề!)
ax.plot([13.95, 13.95], [8.05, 4.90], color=ORANGE, lw=1.15, zorder=2)
label_on(ax, 11.05, 6.30, "tập luật AssociationRule(antecedent, consequent, count, support, confidence, lift)",
         size=5.8, color=ORANGE, weight="bold", bg="#FAFAFA")
arrow(ax, (13.95, 4.90), (13.95, 4.40), color=PURPLE, lw=1.1)
polyline(ax, [(13.95, 4.90), (6.52, 4.90), (6.52, 4.40)], color=ORANGE, lw=1.1)

text(ax, 8.0, 0.90,
     "Kết quả trên dữ liệu mẫu (418 hóa đơn / 90 ngày, minSupport = 5%, minConfidence = 30%): "
     "thu được 18 luật kết hợp có lift > 1.",
     size=6.05, style="italic", weight="bold", color=DARK)

save(fig, "08_apriori.png")
