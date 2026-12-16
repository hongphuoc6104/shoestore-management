"""Hình 3.2: Sơ đồ luồng dữ liệu (DFD) mức ngữ cảnh (mức 0)."""
import math
from matplotlib.patches import Circle, Rectangle
from _mpl import canvas, save, text, arrow, INK, PASTEL_BLUE, PASTEL_GREEN

W, H = 14.5, 6.5
fig, ax = canvas(W, H)

# Tiến trình trung tâm mức 0 (không gạch ngang chia ô, nền xanh bạc hà, viền đen)
CX, CY, R = 7.25, 3.25, 1.56
ax.add_patch(Circle((CX, CY), R, fc=PASTEL_GREEN, ec=INK, lw=1.1, zorder=3))
text(ax, CX, CY, "0\nHỆ THỐNG\nQUẢN LÝ CỬA HÀNG\nGIÀY DÉP", size=7.8, weight="bold", color=INK, z=4)


def entity(x, y, label, w=2.48, h=0.94):
    """Thực thể ngoài hình chữ nhật góc vuông nền xanh dương pastel."""
    ax.add_patch(Rectangle((x - w / 2, y - h / 2), w, h, fc=PASTEL_BLUE, ec=INK, lw=1.0, zorder=3))
    text(ax, x, y, label, size=8.3, weight="bold", color=INK, z=4)
    return (x, y, w, h)


def circle_pt(deg):
    rad = math.radians(deg)
    return (CX + R * math.cos(rad), CY + R * math.sin(rad))


NV = entity(1.36, 5.18, "Nhân viên\nbán hàng")
QT = entity(1.36, 1.32, "Quản trị viên")
KH = entity(13.14, 5.18, "Khách hàng")
NCC = entity(13.14, 1.32, "Nhà cung cấp")

AKW = dict(color=INK, lw=1.0, head="-|>", mscale=10)
FS = 7.3

# 1. Nhân viên bán hàng (trái trên) <-> Hệ thống
arrow(ax, (NV[0] + NV[2] / 2, NV[1] + 0.24), circle_pt(136), rad=-0.12, **AKW)
text(ax, 4.25, 5.86, "thông tin đăng nhập,\nđơn hàng, mã vạch", size=FS, color=INK)

arrow(ax, circle_pt(152), (NV[0] + NV[2] / 2, NV[1] - 0.14), rad=0.06, **AKW)
text(ax, 3.92, 3.74, "hóa đơn, gợi ý mua kèm,\nkết quả xử lý", size=FS, color=INK)

# 2. Quản trị viên (trái dưới) <-> Hệ thống
arrow(ax, (QT[0] + QT[2] / 2, QT[1] + 0.14), circle_pt(208), rad=0.06, **AKW)
text(ax, 3.92, 2.76, "danh mục SP, phiếu nhập,\nkhuyến mãi, tài khoản", size=FS, color=INK)

arrow(ax, circle_pt(224), (QT[0] + QT[2] / 2, QT[1] - 0.24), rad=-0.12, **AKW)
text(ax, 4.46, 0.58, "báo cáo doanh thu, tồn kho,\ngợi ý nhập, nhật ký", size=FS, color=INK)

# 3. Khách hàng (phải trên) <-> Hệ thống
arrow(ax, (KH[0] - KH[2] / 2, KH[1] + 0.24), circle_pt(44), rad=0.12, **AKW)
text(ax, 10.25, 5.86, "đăng ký, đăng nhập,\nđơn đặt hàng", size=FS, color=INK)

arrow(ax, circle_pt(28), (KH[0] - KH[2] / 2, KH[1] - 0.14), rad=-0.06, **AKW)
text(ax, 10.58, 3.74, "danh sách giày, xác nhận đơn,\nhạng & điểm", size=FS, color=INK)

# 4. Nhà cung cấp (phải dưới) <-> Hệ thống
arrow(ax, (NCC[0] - NCC[2] / 2, NCC[1] + 0.14), circle_pt(332), rad=-0.06, **AKW)
text(ax, 10.58, 2.74, "hàng hóa nhập, chứng từ", size=FS, color=INK)

arrow(ax, circle_pt(316), (NCC[0] - NCC[2] / 2, NCC[1] - 0.24), rad=0.12, **AKW)
text(ax, 10.25, 0.72, "đề xuất nhập hàng", size=FS, color=INK)

save(fig, "02_dfd_ngu_canh.png")
