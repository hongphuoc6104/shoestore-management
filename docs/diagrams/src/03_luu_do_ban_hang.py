"""Hình 3.3: Lưu đồ quy trình bán hàng và thanh toán tại quầy (POS)."""
from matplotlib.patches import Ellipse, Rectangle
from _mpl import (canvas, save, diamond, arrow, polyline, text, label_on,
                  INK, PASTEL_BLUE, PASTEL_GREEN, PASTEL_YELLOW, PASTEL_PINK, PASTEL_GREY)

W, H = 8.5, 11.5
fig, ax = canvas(W, H)

XC = 4.25
FS = 7.3
AKW = dict(color=INK, lw=0.95, head="-|>", mscale=9.0)


def oval(x, y, w, h, label):
    ax.add_patch(Ellipse((x, y), w, h, fc=PASTEL_BLUE, ec=INK, lw=0.95, zorder=3))
    text(ax, x, y, label, size=7.8, weight="bold", color=INK, z=4)


def rect(x, y, w, h, label, fc=PASTEL_GREY, weight="normal", size=FS):
    ax.add_patch(Rectangle((x - w / 2, y - h / 2), w, h, fc=fc, ec=INK, lw=0.95, zorder=3))
    ax.text(x, y, label, fontsize=size, fontweight=weight, color=INK,
            ha="center", va="center", zorder=4, linespacing=1.18)


# 1. Bắt đầu
oval(XC, 11.14, 2.25, 0.50, "Bắt đầu")

# 2. Quét mã vạch / chọn sản phẩm
arrow(ax, (XC, 10.89), (XC, 10.55), **AKW)
rect(XC, 10.18, 5.50, 0.72, "Quét mã vạch / chọn sản phẩm,\nnhập số lượng")

# 3. Kiểm tra trạng thái & tồn kho
arrow(ax, (XC, 9.82), (XC, 9.48), **AKW)
diamond(ax, XC, 8.94, 4.10, 1.06, "Đang bán &\ntồn kho ≥ SL?",
        fc=PASTEL_YELLOW, ec=INK, size=7.2)

# Nhánh Có (trái) & Không (phải)
X_L, X_R = 2.02, 6.52
rect(X_L, 7.62, 3.22, 0.80, "Thêm vào giỏ hàng\n& hiện gợi ý mua kèm", size=7.15)
rect(X_R, 7.62, 2.84, 0.80, "Báo lỗi: hết hàng\nhoặc ngừng bán", fc=PASTEL_PINK, size=7.15)

polyline(ax, [(XC - 2.05, 8.94), (X_L, 8.94), (X_L, 8.02)], color=INK, lw=0.95, head="-|>", mscale=9.0)
label_on(ax, 1.68, 9.14, "Có", size=7.1, weight="bold", color=INK)

polyline(ax, [(XC + 2.05, 8.94), (X_R, 8.94), (X_R, 8.02)], color=INK, lw=0.95, head="-|>", mscale=9.0)
label_on(ax, 6.82, 9.14, "Không", size=7.1, weight="bold", color=INK)

# Nhánh báo lỗi vòng bên phải quay lên bước 2
polyline(ax, [(X_R + 1.42, 7.62), (8.28, 7.62), (8.28, 10.28), (XC + 2.75, 10.28)],
         color=INK, lw=0.95, head="-|>", mscale=9.0)

# 4. Còn mua tiếp?
diamond(ax, XC, 6.42, 3.45, 0.88, "Còn mua tiếp?", fc=PASTEL_YELLOW, ec=INK, size=7.25)
polyline(ax, [(X_L, 7.22), (X_L, 7.02), (XC, 7.02), (XC, 6.86)], color=INK, lw=0.95, head="-|>", mscale=9.0)

# Nhánh Có vòng bên trái quay lên bước 2
polyline(ax, [(XC - 1.725, 6.42), (0.20, 6.42), (0.20, 10.18), (XC - 2.75, 10.18)],
         color=INK, lw=0.95, head="-|>", mscale=9.0)
label_on(ax, 1.42, 6.62, "Có", size=7.1, weight="bold", color=INK)

# 5. Chọn khách hàng & nhập tiền
arrow(ax, (XC, 5.98), (XC, 5.56), **AKW)
label_on(ax, XC + 0.50, 5.78, "Không", size=7.1, weight="bold", color=INK)
rect(XC, 5.12, 6.85, 0.86,
     "Chọn khách hàng (áp dụng KM → hạng → giảm thêm → điểm)\nNhập tiền khách đưa & xác nhận đủ tiền",
     size=6.65)

# 6. Giao dịch nguyên tử BEGIN TRANSACTION
arrow(ax, (XC, 4.69), (XC, 4.35), **AKW)
rect(XC, 3.55, 6.85, 1.58,
     "BEGIN TRANSACTION\n"
     "1. Tính lại ưu đãi, ghi hóa đơn & chi tiết\n"
     "2. Trừ tồn kho có điều kiện (tồn ≥ SL)\n"
     "3. Cập nhật điểm & tổng chi tiêu khách",
     fc=PASTEL_GREEN, size=7.1)

# 7. Kiểm tra kết quả giao dịch
arrow(ax, (XC, 2.76), (XC, 2.42), **AKW)
diamond(ax, XC, 1.98, 3.90, 0.88, "Mọi bước thành công?", fc=PASTEL_YELLOW, ec=INK, size=7.15)

# 8. COMMIT (trái) & ROLLBACK (phải) — nằm hẳn dưới đáy hình thoi (y_bot thoi = 1.54, y_top hộp = 1.32)
X_CM, X_RB = 2.05, 6.58
rect(X_CM, 0.94, 3.45, 0.76, "COMMIT → ghi nhật ký,\nhiển thị & in / xuất PDF", fc=PASTEL_GREEN, size=7.0)
rect(X_RB, 0.94, 2.78, 0.76, "ROLLBACK →\nbáo lỗi giao dịch", fc=PASTEL_PINK, size=7.0)

polyline(ax, [(XC - 1.95, 1.98), (X_CM, 1.98), (X_CM, 1.32)], color=INK, lw=0.95, head="-|>", mscale=9.0)
label_on(ax, 1.70, 2.16, "Có", size=7.1, weight="bold", color=INK)

polyline(ax, [(XC + 1.95, 1.98), (X_RB, 1.98), (X_RB, 1.32)], color=INK, lw=0.95, head="-|>", mscale=9.0)
label_on(ax, 6.84, 2.16, "Không", size=7.1, weight="bold", color=INK)

# 9. Kết thúc
oval(XC, 0.28, 2.15, 0.46, "Kết thúc")
polyline(ax, [(X_CM, 0.56), (X_CM, 0.28), (XC - 1.075, 0.28)], color=INK, lw=0.95, head="-|>", mscale=9.0)
polyline(ax, [(X_RB, 0.56), (X_RB, 0.28), (XC + 1.075, 0.28)], color=INK, lw=0.95, head="-|>", mscale=9.0)

save(fig, "03_luu_do_ban_hang.png")
