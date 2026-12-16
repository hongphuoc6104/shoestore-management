"""Hình 4: Lưu đồ đặt hàng trực tuyến trên cổng mua sắm khách hàng (CustomerStoreFrame)."""
from matplotlib.patches import Circle
from _mpl import (canvas, save, box, frame, pill, diamond, arrow, polyline, text, label_on,
                  TEAL, TEAL_BG, DARK, ORANGE, ORANGE_BG, BLUE, BLUE_BG, YELLOW_BG)

W, H = 16.0, 17.6
fig, ax = canvas(W, H)

RED = "#C62828"
RED_BG = "#FFEBEE"
GREEN = "#2E7D32"
GREEN_BG = "#C8E6C9"

frame(ax, 0.20, 0.25, 7.80, 17.35, "A. Chọn giày & xem báo giá (CustomerStoreFrame)",
      ec=TEAL, fc="#FAFEFD", lw=1.2, size=8.0)
frame(ax, 8.20, 0.25, 15.80, 17.35, "B. Xác nhận & giao dịch đặt hàng (InvoiceDao)",
      ec=BLUE, fc="#F9FBFF", lw=1.2, size=8.0)

# ══════════════════ CỘT A ══════════════════
XA = 4.08
pill(ax, XA, 16.35, 5.8, 0.64, "Bắt đầu (Đăng nhập vai trò CUSTOMER)", fc="#CFD8DC", ec=DARK, size=7.3)

arrow(ax, (XA, 16.03), (XA, 15.56))
box(ax, XA, 15.08, 6.4, 0.94,
    "Duyệt / lọc danh mục, tìm kiếm giày\nProductDao.findAll()",
    fc=TEAL_BG, ec=TEAL, size=7.0)

arrow(ax, (XA, 14.61), (XA, 14.16))
box(ax, XA, 13.70, 6.4, 0.90,
    "Chọn giày, số lượng → kiểm tra tồn mới nhất\nProductDao.findById(productId)",
    fc=TEAL_BG, ec=TEAL, size=6.95)

arrow(ax, (XA, 13.25), (XA, 12.82))
diamond(ax, XA, 12.18, 4.8, 1.26, "Đang kinh doanh &\ntồn kho ≥ SL chọn?", size=6.85)

X_YES, X_NO = 2.48, 6.20
box(ax, X_YES, 10.45, 3.60, 1.08,
    "Cập nhật giỏ hàng\n(cartItems) & tổng SL",
    fc=TEAL_BG, ec=TEAL, size=6.9)
box(ax, X_NO, 10.45, 2.90, 1.08,
    "Cảnh báo hết hàng\nhoặc vượt tồn kho",
    fc=RED_BG, ec=RED, size=6.8)

polyline(ax, [(XA - 2.40, 12.18), (X_YES, 12.18), (X_YES, 10.99)])
label_on(ax, 1.30, 12.38, "Có", size=6.7, color=GREEN, weight="bold", bg="#FAFEFD")
polyline(ax, [(XA + 2.40, 12.18), (X_NO, 12.18), (X_NO, 10.99)])
label_on(ax, 6.85, 12.38, "Không", size=6.7, color=RED, weight="bold", bg="#FAFEFD")

diamond(ax, XA, 8.80, 4.4, 1.08, "Tiếp tục chọn giày?", size=7.0)
polyline(ax, [(X_YES, 9.91), (X_YES, 9.58), (XA, 9.58), (XA, 9.34)])
polyline(ax, [(X_NO, 9.91), (X_NO, 9.58), (XA, 9.58)], head=False)

polyline(ax, [(XA - 2.20, 8.80), (0.42, 8.80), (0.42, 15.08), (XA - 3.20, 15.08)])
label_on(ax, 1.20, 9.00, "Có", size=6.7, color=TEAL, weight="bold", bg="#FAFEFD")

arrow(ax, (XA, 8.26), (XA, 7.72))
label_on(ax, XA + 0.45, 8.00, "Không", size=6.6, bg="#FAFEFD")

box(ax, XA, 7.14, 6.5, 1.14,
    "Mở Giỏ hàng & Thanh toán: nhập Họ tên, SĐT,\nĐịa chỉ nhận, PT thanh toán; tích \"Dùng điểm\"",
    fc=TEAL_BG, ec=TEAL, size=6.85)

arrow(ax, (XA, 6.57), (XA, 6.12))
box(ax, XA, 4.82, 6.55, 2.58,
    "Tính hóa đơn tạm bằng DiscountService.quote():\n"
    "• Khuyến mãi hiệu lực (PromotionDao.findActive)\n"
    "• Ưu đãi hạng (Đồng 0% · Bạc 3% · Vàng 5%)\n"
    "• Đổi điểm tích lũy (manualDiscount = 0)\n"
    "⇒ Hiển thị Khách phải trả & Điểm sẽ tích",
    fc=YELLOW_BG, ec="#F9A825", size=6.75, lw=1.1)

arrow(ax, (XA, 3.53), (XA, 2.66))
box(ax, XA, 2.18, 6.2, 0.94,
    "Nhấn \"Đặt hàng ngay\"\nplaceCustomerOrder()",
    fc=BLUE_BG, ec=BLUE, size=7.0, weight="bold")

arrow(ax, (XA, 1.71), (XA, 1.16))
ax.add_patch(Circle((XA, 0.83), 0.32, fc=ORANGE_BG, ec=ORANGE, lw=1.2, zorder=4))
text(ax, XA, 0.83, "A", size=8.5, weight="bold", color=ORANGE)

# ══════════════════ CỘT B ══════════════════
XB = 11.20
X_RB = 14.70

ax.add_patch(Circle((XB, 16.38), 0.32, fc=ORANGE_BG, ec=ORANGE, lw=1.2, zorder=4))
text(ax, XB, 16.38, "A", size=8.5, weight="bold", color=ORANGE)

arrow(ax, (XB, 16.06), (XB, 15.58))
diamond(ax, XB, 14.94, 4.6, 1.26, "Giỏ hàng ≠ rỗng & đủ\nHọ tên, SĐT, Địa chỉ?", size=6.75)

# Nhánh thiếu thông tin
box(ax, X_RB, 14.94, 1.95, 1.05, "Cảnh báo\nthiếu dữ liệu", fc=RED_BG, ec=RED, size=6.6)
arrow(ax, (XB + 2.30, 14.94), (X_RB - 0.975, 14.94), color=RED)
label_on(ax, 13.56, 15.32, "Không", size=6.4, color=RED, weight="bold", bg="#F9FBFF")

arrow(ax, (XB, 14.31), (XB, 13.84))
label_on(ax, XB - 0.32, 14.08, "Có", size=6.6, color=GREEN, weight="bold", bg="#F9FBFF")
box(ax, XB, 13.32, 5.1, 1.02,
    "Đồng bộ hồ sơ nhận hàng nếu thay đổi\nCustomerDao.updateOwnProfile(...)",
    fc=TEAL_BG, ec=TEAL, size=6.75)

arrow(ax, (XB, 12.81), (XB, 12.36))
box(ax, XB, 11.82, 5.4, 1.06,
    "Đọc lại khách hàng, báo giá lại & gọi\nInvoiceDao.createInvoice(order, items, 0, pts)",
    fc=BLUE_BG, ec=BLUE, size=6.3, weight="bold")

# Khung giao dịch JDBC
frame(ax, 8.42, 4.55, 15.58, 11.05, "", ec=BLUE, fc="#F2F7FD", lw=1.0, ls=(0, (5, 3)))
text(ax, 8.58, 10.82, "Giao dịch JDBC", size=6.5, style="italic", weight="bold", color=BLUE, ha="left")

arrow(ax, (XB, 11.29), (XB, 10.56))
box(ax, XB, 10.14, 4.95, 0.84, "BEGIN TRANSACTION\nconnection.setAutoCommit(false)",
    fc="#B2DFDB", ec=TEAL, size=6.6, weight="bold")

arrow(ax, (XB, 9.72), (XB, 9.32))
box(ax, XB, 8.68, 5.15, 1.28,
    "Kiểm tra tồn kho, Đang KD, khớp giá niêm yết;\ntính lại quote(); INSERT invoices & invoice_items;\nUPDATE có điều kiện products & customers",
    fc="#FFFFFF", ec=BLUE, size=6.05)

arrow(ax, (XB, 8.05), (XB, 7.62))
diamond(ax, XB, 6.98, 4.45, 1.26, "Đủ tồn kho, đủ điểm đổi\n& không lỗi ràng buộc?", size=6.6)

X_CM, X_RB_BOX = 10.55, 14.35
box(ax, X_CM, 5.12, 2.75, 0.80, "COMMIT\nconnection.commit()",
    fc=GREEN_BG, ec=GREEN, size=6.9, weight="bold")
box(ax, X_RB_BOX, 5.12, 2.15, 0.82, "ROLLBACK\nkhôi phục CSDL",
    fc=RED_BG, ec=RED, size=6.8, weight="bold")

polyline(ax, [(XB, 6.35), (XB, 5.85), (X_CM, 5.85), (X_CM, 5.52)], color=GREEN)
label_on(ax, XB - 0.35, 6.10, "Có", size=6.6, color=GREEN, weight="bold", bg="#F2F7FD")

polyline(ax, [(XB + 2.225, 6.98), (X_RB_BOX, 6.98), (X_RB_BOX, 5.53)], color=RED)
label_on(ax, 13.85, 7.18, "Không", size=6.6, color=RED, weight="bold", bg="#F2F7FD")

# Sau giao dịch
arrow(ax, (X_CM, 4.72), (X_CM, 3.98))
box(ax, X_CM, 3.56, 4.35, 0.82,
    "Ghi nhật ký ĐƠN HÀNG ONLINE\nActivityLogDao.log()",
    fc=TEAL_BG, ec=TEAL, size=6.7)

arrow(ax, (X_CM, 3.15), (X_CM, 2.72))
box(ax, X_CM, 2.08, 4.45, 1.26,
    "Hiện xác nhận đơn (giảm giá, điểm);\nxóa giỏ, mở tab Đơn hàng & Hồ sơ",
    fc=TEAL_BG, ec=TEAL, size=6.3)

arrow(ax, (X_RB_BOX, 4.71), (X_RB_BOX, 3.30), color=RED)
box(ax, X_RB_BOX, 2.75, 2.30, 1.06, "Hiện hộp thoại\n\"Lỗi đặt hàng\"", fc=RED_BG, ec=RED, size=6.7)

X_END = 12.55
pill(ax, X_END, 0.65, 2.6, 0.56, "Kết thúc", fc="#CFD8DC", ec=DARK, size=7.4)
polyline(ax, [(X_CM, 1.45), (X_CM, 0.65), (X_END - 1.30, 0.65)])
polyline(ax, [(X_RB_BOX, 2.22), (X_RB_BOX, 0.65), (X_END + 1.30, 0.65)])
# Nhánh thiếu dữ liệu ở trên cũng đi theo biên phải xuống Kết thúc
polyline(ax, [(X_RB, 14.41), (15.68, 14.41), (15.68, 0.65), (X_END + 1.30, 0.65)], color=RED, ls=(0, (4, 2)))

save(fig, "04_luu_do_dat_hang_online.png")
