"""Hình 4.1: Sơ đồ kiến trúc phân tầng của phần mềm quản lý cửa hàng giày dép."""
from matplotlib.patches import Ellipse, FancyBboxPatch, Rectangle
from _mpl import (canvas, save, arrow, polyline, text, label_on,
                  INK, PASTEL_BLUE, PASTEL_GREEN, PASTEL_YELLOW, PASTEL_PURPLE, PASTEL_PINK, PASTEL_GREY)

W, H = 14.5, 7.5
fig, ax = canvas(W, H)

XC = 7.25
AKW = dict(color=INK, lw=0.95, head="-|>", mscale=9.5)


def layer_box(x, y, w, h, title, classes, fc, title_size=8.1, sub_size=7.2):
    ax.add_patch(FancyBboxPatch((x - w / 2, y - h / 2), w, h,
                                boxstyle="round,pad=0,rounding_size=0.16",
                                fc=fc, ec=INK, lw=0.95, zorder=3))
    if "\n" in classes:
        text(ax, x, y + h / 2 - 0.26, title, size=title_size, weight="bold", color=INK, z=4)
        text(ax, x, y - 0.16, classes, size=sub_size, color=INK, z=4)
    else:
        text(ax, x, y + 0.18, title, size=title_size, weight="bold", color=INK, z=4)
        text(ax, x, y - 0.21, classes, size=sub_size, color=INK, z=4)


def cylinder(x, y, w, h, label):
    eh = 0.26
    ax.add_patch(Rectangle((x - w / 2, y - h / 2 + eh / 2), w, h - eh,
                           fc=PASTEL_PINK, ec="none", zorder=2))
    ax.plot([x - w / 2, x - w / 2], [y - h / 2 + eh / 2, y + h / 2 - eh / 2], color=INK, lw=0.95, zorder=4)
    ax.plot([x + w / 2, x + w / 2], [y - h / 2 + eh / 2, y + h / 2 - eh / 2], color=INK, lw=0.95, zorder=4)
    ax.add_patch(Ellipse((x, y - h / 2 + eh / 2), w, eh, fc=PASTEL_PINK, ec=INK, lw=0.95, zorder=1))
    ax.add_patch(Rectangle((x - w / 2 + 0.02, y - h / 2 + eh / 2), w - 0.04, eh / 2 + 0.03,
                           fc=PASTEL_PINK, ec="none", zorder=2))
    ax.add_patch(Ellipse((x, y + h / 2 - eh / 2), w, eh, fc="#F5C6C1", ec=INK, lw=0.95, zorder=3))
    text(ax, x, y - 0.05, label, size=7.7, weight="bold", color=INK, z=5)


# Hàng 1: Tầng giao diện
layer_box(XC, 6.84, 9.80, 0.96,
          "Tầng giao diện (com.shoestore.ui · App)",
          "LoginFrame, MainFrame, CustomerStoreFrame, InvoicePanel, AnalyticsPanel, ...",
          PASTEL_BLUE)

# Hàng 2: Tầng nghiệp vụ / thuật toán
layer_box(XC, 5.26, 8.20, 0.96,
          "Tầng nghiệp vụ / thuật toán (com.shoestore.service)",
          "DiscountService, LoyaltyTier, AprioriService, RestockService",
          PASTEL_PURPLE)

# Hàng 3: Tầng truy cập dữ liệu
layer_box(XC, 3.68, 8.90, 0.96,
          "Tầng truy cập dữ liệu (com.shoestore.dao)",
          "InvoiceDao, ProductDao, CustomerDao, PromotionDao, AnalyticsDao, ...",
          PASTEL_GREEN)

# Hàng 4: 3 khối ngang (Model | Config & JDBC | Util)
layer_box(2.38, 2.02, 4.44, 1.12,
          "Tầng mô hình (model)",
          "Product, Customer, Invoice,\nPromotion, StockImport, ...",
          PASTEL_YELLOW, title_size=7.8, sub_size=6.95)

layer_box(XC, 2.02, 4.48, 1.12,
          "Cấu hình & JDBC (config)",
          "DatabaseConnection, SQLite JDBC,\nDatabaseInitializer, SampleDataSeeder",
          PASTEL_PINK, title_size=7.8, sub_size=6.8)

layer_box(12.12, 2.02, 4.44, 1.12,
          "Tiện ích & bảo mật (util)",
          "SessionManager, PermissionGuard,\nPasswordUtils, Code128, XlsxWriter",
          PASTEL_GREY, title_size=7.8, sub_size=6.85)

# Hàng 5: Hình trụ CSDL SQLite
cylinder(XC, 0.56, 7.35, 0.88, "CSDL nhúng SQLite: shoestore.db (11 bảng · WAL)")

# ── Mũi tên tương tác giữa các tầng ──
# ui -> service
arrow(ax, (XC, 6.36), (XC, 5.74), **AKW)
label_on(ax, XC - 0.45, 6.05, "gọi", size=7.4, color=INK)

# ui -> dao (đi thẳng bên phải hộp service x=11.50 > 11.35)
arrow(ax, (11.50, 6.36), (11.50, 4.16), **AKW)
label_on(ax, 12.22, 5.26, "gọi CRUD", size=7.3, color=INK)

# service <-> dao
arrow(ax, (6.35, 4.78), (6.35, 4.16), **AKW)
label_on(ax, 5.38, 4.47, "đọc dữ liệu", size=7.2, color=INK)

arrow(ax, (8.15, 4.16), (8.15, 4.78), color=INK, lw=0.95, ls=(0, (4, 2.5)), head="->", mscale=9.5)
label_on(ax, 9.30, 4.47, "tính giảm giá", size=7.2, color=INK)

# service -> model & dao -> model (bên trái)
polyline(ax, [(3.15, 5.26), (1.75, 5.26), (1.75, 2.58)], color=INK, lw=0.9, ls=(0, (4, 2.5)), head="->", mscale=9)
polyline(ax, [(3.35, 3.20), (3.35, 2.58)], color=INK, lw=0.9, head="-|>", mscale=9)
label_on(ax, 2.55, 2.90, "trả về", size=7.2, color=INK)

# ui -> util & dao -> util (bên phải — nhãn 2 dòng nằm gọn giữa x=11.15 và x=13.25)
polyline(ax, [(12.15, 6.84), (13.25, 6.84), (13.25, 2.58)], color=INK, lw=0.9, ls=(0, (4, 2.5)), head="->", mscale=9)
polyline(ax, [(11.10, 3.20), (11.10, 2.58)], color=INK, lw=0.9, ls=(0, (4, 2.5)), head="->", mscale=9)
text(ax, 12.18, 2.94, "phân quyền /\nxuất tệp", size=6.7, color=INK)

# dao -> config -> SQLite
arrow(ax, (XC, 3.20), (XC, 2.58), **AKW)
label_on(ax, XC + 1.05, 2.90, "kết nối JDBC", size=7.2, color=INK)

arrow(ax, (XC, 1.46), (XC, 1.00), **AKW)

save(fig, "05_kien_truc_phan_tang.png")
