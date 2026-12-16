"""Hình 3.1: Sơ đồ use case tổng quát của hệ thống quản lý cửa hàng giày dép."""
from _mpl import (canvas, save, frame, usecase, actor, arrow, polyline, text, label_on,
                  INK, PASTEL_BLUE, PASTEL_YELLOW, PASTEL_PURPLE, PASTEL_GREY)

W, H = 15.0, 10.0
fig, ax = canvas(W, H)

BLUE_TITLE = "#1976D2"
ACTOR_NV = "#1565C0"
ACTOR_QT = "#C62828"
ACTOR_KH = "#00695C"
LINE = "#444444"

# Khung ranh giới hệ thống duy nhất (nền trắng thuần)
frame(ax, 2.15, 0.74, 12.85, 9.82, "Hệ thống Quản lý cửa hàng giày dép",
      ec=BLUE_TITLE, fc="white", lw=1.3, size=9.6)
# Tô màu xanh dương cho tiêu đề khung giống mẫu
ax.texts[-1].set_color(BLUE_TITLE)


def uc(x, y, s, fc, w=2.92, h=0.74, size=6.75):
    return usecase(ax, x, y, s, w=w, h=h, size=size, fc=fc, ec="#333333", lw=0.9, color=INK)


# ── Cột 1 (trái): 5 use case Nhân viên + 4 use case Quản trị ──
X1 = 3.84
u_lookup = uc(X1, 8.44, "Tra cứu SP & hóa đơn", PASTEL_GREY, h=0.70)
u_pos = uc(X1, 7.58, "Bán hàng & in hóa đơn", PASTEL_GREY, h=0.70)
u_cus = uc(X1, 6.72, "Quản lý khách hàng", PASTEL_GREY, h=0.70)
u_barcode = uc(X1, 5.86, "In tem & quét mã vạch", PASTEL_GREY, h=0.70)
u_export = uc(X1, 5.00, "Xuất Excel / In PDF", PASTEL_GREY, h=0.70)

u_prod = uc(X1, 3.94, "Quản lý SP & danh mục", PASTEL_PURPLE, h=0.70)
u_imp = uc(X1, 3.10, "Nhập kho & gợi ý nhập", PASTEL_PURPLE, h=0.70)
u_promo = uc(X1, 2.26, "Quản lý khuyến mãi", PASTEL_PURPLE, h=0.70)
u_emp = uc(X1, 1.42, "Quản lý NV & tài khoản", PASTEL_PURPLE, h=0.70)

# ── Cột 2 (giữa): Đăng nhập chung + 2 tính năng thông minh POS + Thống kê/phân tích/nhật ký ──
X2 = 7.50
u_login = uc(X2, 8.76, "Đăng nhập / Đăng xuất", PASTEL_GREY, w=3.08, h=0.74)
u_xsell = uc(X2, 7.58, "Gợi ý mua kèm\n(Apriori)", PASTEL_YELLOW, w=2.92, h=0.86)
u_disc = uc(X2, 6.12, "Áp dụng KM,\nhạng & điểm", PASTEL_YELLOW, w=2.92, h=0.86)
u_stat = uc(X2, 1.54, "Thống kê, phân tích\n& nhật ký", PASTEL_PURPLE, w=3.06, h=0.88)

# ── Cột 3 (phải): 6 use case Khách hàng ──
X3 = 11.16
u_reg = uc(X3, 8.05, "Đăng ký tài khoản", PASTEL_BLUE, h=0.74)
u_browse = uc(X3, 6.94, "Duyệt & tìm kiếm giày", PASTEL_BLUE, h=0.74)
u_order = uc(X3, 5.83, "Đặt hàng trực tuyến", PASTEL_BLUE, h=0.74)
u_cart = uc(X3, 4.72, "Quản lý giỏ hàng", PASTEL_BLUE, h=0.74)
u_myord = uc(X3, 3.61, "Xem đơn, hạng & điểm", PASTEL_BLUE, h=0.74)
u_prof = uc(X3, 2.50, "Cập nhật hồ sơ", PASTEL_BLUE, h=0.74)

# ── 3 Tác nhân (người que UML đầu trắng nét đen) ──
NV = (1.05, 7.15)
QT = (1.05, 2.55)
KH = (13.95, 5.05)
actor(ax, *NV, "Nhân viên\nbán hàng", size=8.3, scale=0.92, head_fc="white", line_color=INK, label_color=ACTOR_NV)
actor(ax, *QT, "Quản trị\nviên", size=8.3, scale=0.92, head_fc="white", line_color=INK, label_color=ACTOR_QT)
actor(ax, *KH, "Khách\nhàng", size=8.3, scale=0.92, head_fc="white", line_color=INK, label_color=ACTOR_KH)

# Kế thừa: Quản trị viên ──▷ Nhân viên bán hàng
gen = arrow(ax, (QT[0], QT[1] + 0.92), (NV[0], NV[1] - 1.65), color=ACTOR_QT, lw=1.15, z=8)
gen.set_arrowstyle("-|>", head_length=0.45, head_width=0.28)
gen.set_facecolor("white")
text(ax, 7.50, 0.34,
     "Quản trị viên kế thừa mọi quyền của Nhân viên bán hàng (quan hệ tổng quát hóa)",
     size=7.4, style="italic", color=ACTOR_QT)


def assoc_left(src, target, dy=0.25):
    p0 = (src[0] + 0.36, src[1] + dy)
    p1 = (target[0] - target[2] / 2, target[1])
    ax.plot([p0[0], p1[0]], [p0[1], p1[1]], color=LINE, lw=0.85, zorder=2)


def assoc_right(src, target, dy=0.25):
    p0 = (src[0] - 0.36, src[1] + dy)
    p1 = (target[0] + target[2] / 2, target[1])
    ax.plot([p0[0], p1[0]], [p0[1], p1[1]], color=LINE, lw=0.85, zorder=2)


# Liên kết Nhân viên bán hàng
for t in (u_lookup, u_pos, u_cus, u_barcode, u_export):
    assoc_left(NV, t)
# Nhân viên -> Đăng nhập (đi vòng trên Cột 1 không cắt ellipse nào)
polyline(ax, [(NV[0] + 0.25, NV[1] + 0.72), (2.40, 9.02), (u_login[0] - u_login[2] / 2, 8.82)],
         color=LINE, lw=0.85, head=False)

# Liên kết Quản trị viên
for t in (u_prod, u_imp, u_promo, u_emp):
    assoc_left(QT, t)
# Quản trị viên -> Thống kê, phân tích & nhật ký (qua hành lang đáy y=0.92 không cắt Cột 1)
polyline(ax, [(QT[0] + 0.36, QT[1] - 0.10), (2.42, 0.92), (5.55, 0.92), (u_stat[0] - u_stat[2] / 2, u_stat[1] - 0.10)],
         color=LINE, lw=0.85, head=False)

# Liên kết Khách hàng
for t in (u_reg, u_browse, u_order, u_cart, u_myord, u_prof):
    assoc_right(KH, t)
# Khách hàng -> Đăng nhập (đi dọc lên mép trên không cắt Cột 3)
polyline(ax, [(KH[0], KH[1] + 0.92), (KH[0], 8.76), (u_login[0] + u_login[2] / 2, 8.76)],
         color=LINE, lw=0.85, head=False)

# Quan hệ «extend» và «include» (ngắn, trực tiếp qua khe cột, 0 cắt chéo)
# 1. Gợi ý mua kèm --«extend»--> Bán hàng & in hóa đơn
arrow(ax, (u_xsell[0] - u_xsell[2] / 2, u_xsell[1]), (u_pos[0] + u_pos[2] / 2, u_pos[1]),
      color=LINE, lw=0.9, ls=(0, (3, 2.5)), head="->", mscale=9)
text(ax, 5.68, 7.82, "«extend»", size=6.4, color=INK)

# 2. Bán hàng & in hóa đơn --«include»--> Áp dụng KM, hạng & điểm
arrow(ax, (u_pos[0] + u_pos[2] / 2, u_pos[1] - 0.10), (u_disc[0] - u_disc[2] / 2, u_disc[1] + 0.12),
      color=LINE, lw=0.9, ls=(0, (3, 2.5)), head="->", mscale=9)
label_on(ax, 5.70, 6.84, "«include»", size=6.4, color=INK, bg="white")

# 3. Đặt hàng trực tuyến --«include»--> Áp dụng KM, hạng & điểm
arrow(ax, (u_order[0] - u_order[2] / 2, u_order[1] + 0.06), (u_disc[0] + u_disc[2] / 2, u_disc[1] - 0.06),
      color=LINE, lw=0.9, ls=(0, (3, 2.5)), head="->", mscale=9)
text(ax, 9.36, 6.22, "«include»", size=6.4, color=INK)

save(fig, "01_usecase_tong_quat.png")
