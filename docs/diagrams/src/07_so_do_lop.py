"""Hình 4.3: Sơ đồ lớp rút gọn (các tầng service, dao, config và model)."""
from matplotlib.patches import Rectangle, Polygon
from _mpl import (canvas, save, arrow, polyline, text, label_on,
                  INK, BORDER, PASTEL_YELLOW, PASTEL_PURPLE, PASTEL_PINK, PASTEL_GREY)

W, H = 15.0, 10.5
fig, ax = canvas(W, H)


def uml_box(x, y_top, w, name, attrs, methods, fc, stereo=None,
            row_h=0.255, title_size=7.8, row_size=6.45):
    """Hộp lớp UML chuẩn 3 ngăn dọc, nền pastel theo tầng, viền đen mảnh."""
    hdr_h = 0.56 if stereo else 0.42
    a_h = len(attrs) * row_h + 0.08 if attrs else 0.0
    m_h = len(methods) * row_h + 0.08 if methods else 0.0
    h = hdr_h + a_h + m_h
    y_bot = y_top - h
    x0 = x - w / 2
    ax.add_patch(Rectangle((x0, y_bot), w, h, fc=fc, ec=BORDER, lw=0.9, zorder=3))
    if stereo:
        text(ax, x, y_top - 0.16, f"«{stereo}»", size=row_size - 0.3, style="italic", color=INK, z=5)
        text(ax, x, y_top - 0.40, name, size=title_size, weight="bold", color=INK, z=5)
    else:
        text(ax, x, y_top - hdr_h / 2, name, size=title_size, weight="bold", color=INK, z=5)

    cur_y = y_top - hdr_h
    if attrs or methods:
        ax.plot([x0, x0 + w], [cur_y, cur_y], color=BORDER, lw=0.8, zorder=4)
    if attrs:
        for i, line in enumerate(attrs):
            ry = cur_y - 0.04 - (i + 0.5) * row_h
            text(ax, x0 + 0.09, ry, line, size=row_size, color=INK, ha="left", z=5)
        cur_y -= a_h
        if methods:
            ax.plot([x0, x0 + w], [cur_y, cur_y], color=BORDER, lw=0.8, zorder=4)
    if methods:
        for i, line in enumerate(methods):
            ry = cur_y - 0.04 - (i + 0.5) * row_h
            text(ax, x0 + 0.09, ry, line, size=row_size, color=INK, ha="left", z=5)

    return dict(x=x, x0=x0, x1=x0 + w, y_top=y_top, y_bot=y_bot, yc=(y_top + y_bot) / 2, w=w, h=h)


def composition_v(p_whole, p_part, mult="1..*"):
    """Quan hệ hợp thành dọc (hình thoi đặc tại p_whole hướng xuống p_part)."""
    s = 0.13
    pts = [p_whole, (p_whole[0] + s * 0.62, p_whole[1] - s),
           (p_whole[0], p_whole[1] - 2 * s), (p_whole[0] - s * 0.62, p_whole[1] - s)]
    ax.add_patch(Polygon(pts, closed=True, fc=INK, ec=INK, lw=0.85, zorder=5))
    arrow(ax, (p_whole[0], p_whole[1] - 2 * s), p_part, color=INK, lw=0.95, head="->", mscale=8.5)
    text(ax, p_part[0] + 0.35, p_part[1] + 0.16, mult, size=6.6, weight="bold", color=INK)


# ══════════════════ CỘT 1 (TRÁI): TẦNG SERVICE & DATABASE CONNECTION ══════════════════
X1, W1 = 2.20, 4.18
s_disc = uml_box(X1, 10.35, W1, "DiscountService", [], [
    "+ promotionDiscount(lines, promos)",
    "+ calculate(sub, promo, tier, ...)",
    "+ quote(lines, promos, d, cust, ...)",
], PASTEL_PURPLE)

s_tier = uml_box(X1, 8.20, W1, "LoyaltyTier", [
    "DONG (0%), BAC (3%), VANG (5%)",
], [
    "+ fromTotalSpent(spent)",
    "+ next(), amountToNext(spent)",
], PASTEL_PURPLE, stereo="enum")

s_apr = uml_box(X1, 6.08, W1, "AprioriService", [], [
    "+ mine(tx, minSup, minConf)",
    "+ suggestForCart(rules, cart, ...)",
    "+ rulesFromDatabase(days, s, c)",
], PASTEL_PURPLE)

s_res = uml_box(X1, 4.12, W1, "RestockService", [], [
    "+ suggest(prods, sold, d, h)",
    "+ suggestFromDatabase(d, h)",
], PASTEL_PURPLE)

s_db = uml_box(X1, 1.85, W1, "DatabaseConnection", [], [
    "+ getConnection() : Connection",
], PASTEL_PINK)

# ══════════════════ CỘT 2 (GIỮA): TẦNG DAO ══════════════════
X2, W2 = 7.42, 4.42
d_inv = uml_box(X2, 10.35, W2, "InvoiceDao", [], [
    "+ createInvoice(inv, items, m, pts)",
    "+ findAll() / findByCustomerId(id)",
    "+ findItemsByInvoiceId(id)",
], PASTEL_GREY)

d_promo = uml_box(X2, 8.58, W2, "PromotionDao", [], [
    "+ findAll() / findActive(date)",
    "+ insert / update / delete / setActive",
], PASTEL_GREY)

d_ana = uml_box(X2, 7.05, W2, "AnalyticsDao", [], [
    "+ transactions(from, to)",
    "+ transactionsForPos(from, to)",
    "+ soldQuantities(days, asOf)",
], PASTEL_GREY)

d_prod = uml_box(X2, 5.26, W2, "ProductDao", [], [
    "+ findByCodeOrBarcode(code)",
    "+ search(kw, catId) / findBelowReorder",
    "+ insert / update / delete",
], PASTEL_GREY)

d_cust = uml_box(X2, 3.48, W2, "CustomerDao", [], [
    "+ findAll() / search(kw)",
    "+ insert / update / updateOwnProfile",
], PASTEL_GREY)

d_imp = uml_box(X2, 1.96, W2, "StockImportDao & UserDao", [], [
    "+ createStockImport(imp, items)",
    "+ authenticate(user, pass)",
    "+ registerCustomerAccount(...)",
], PASTEL_GREY)

# ══════════════════ CỘT 3 (PHẢI): TẦNG MODEL ══════════════════
X3, W3 = 12.42, 4.16
m_inv = uml_box(X3, 10.35, W3, "Invoice", [
    "id, invoiceCode, customerId, empId",
    "subtotal, promo/tier/manual/ptsDisc",
    "totalAmount, ptsUsed, ptsEarned",
], [
    "+ getTotalDiscount()",
], PASTEL_YELLOW)

m_item = uml_box(X3, 8.05, W3, "InvoiceItem", [
    "id, invoiceId, productId",
    "quantity, unitPrice, subtotal",
], [], PASTEL_YELLOW)

m_cust = uml_box(X3, 6.70, W3, "Customer", [
    "id, customerCode, fullName, phone",
    "loyaltyPoints, totalSpent",
], [
    "+ getTier()",
], PASTEL_YELLOW)

m_promo = uml_box(X3, 5.02, W3, "Promotion (+PromotionType)", [
    "id, name, type, productId",
    "percent, buyQty, freeQty, dates",
], [
    "+ isActiveOn(date), describeRule()",
], PASTEL_YELLOW)

m_prod = uml_box(X3, 3.22, W3, "Product (+Category)", [
    "id, productCode, barcode, name",
    "categoryId, brand, size, color",
    "importPrice, sellingPrice, stockQty",
], [
    "+ isBelowReorderLevel()",
], PASTEL_YELLOW)

m_simp = uml_box(X3, 1.24, W3, "StockImport (+Item) & User", [
    "importCode, empId, supplier, cost",
    "User: username, role, active",
], [], PASTEL_YELLOW)

# ══════════════════ MŨI TÊN PHỤ THUỘC & LIÊN KẾT UML CHUẨN (0 CẮT QUA HỘP) ══════════════════
DEP = dict(color="#333333", lw=0.9, ls=(0, (3.5, 2.5)), head="->", mscale=8.5)

# 1. DiscountService ..> LoyaltyTier (dọc Cột 1)
arrow(ax, (X1, s_disc["y_bot"]), (X1, s_tier["y_top"]), **DEP)

# 2. InvoiceDao ..> DiscountService («use» quote() — ngang trên hành lang 1-2)
arrow(ax, (d_inv["x0"], 9.85), (s_disc["x1"], 9.85), **DEP)
label_on(ax, 4.75, 10.08, "«use»", size=6.6, color=INK)

# 3. AprioriService ..> AnalyticsDao & RestockService ..> ProductDao / AnalyticsDao (qua x = 4.62)
polyline(ax, [(s_apr["x1"], s_apr["yc"]), (4.62, s_apr["yc"]), (4.62, d_ana["yc"] + 0.12),
              (d_ana["x0"], d_ana["yc"] + 0.12)],
         color="#333333", lw=0.9, ls=(0, (3.5, 2.5)), head="->", mscale=8.5)

polyline(ax, [(s_res["x1"], s_res["yc"]), (4.62, s_res["yc"]), (4.62, d_prod["yc"] + 0.12),
              (d_prod["x0"], d_prod["yc"] + 0.12)],
         color="#333333", lw=0.9, ls=(0, (3.5, 2.5)), head="->", mscale=8.5)

# 4. Bus dọc gọn gàng từ các lớp DAO ..> DatabaseConnection tại x = 4.92 (dưới đường «use» 9.85!)
X_DB_BUS = 4.92
dao_taps = [
    d_inv["y_bot"] + 0.18,
    d_promo["y_bot"] + 0.18,
    d_ana["y_bot"] + 0.18,
    d_prod["y_bot"] + 0.18,
    d_cust["y_bot"] + 0.18,
    s_db["yc"],
]
for dao_box, yt in zip((d_inv, d_promo, d_ana, d_prod, d_cust, d_imp), dao_taps):
    ax.plot([X_DB_BUS, dao_box["x0"]], [yt, yt], color="#555555", lw=0.8, ls=(0, (3, 2.5)), zorder=2)
polyline(ax, [(X_DB_BUS, dao_taps[0]), (X_DB_BUS, s_db["yc"]), (s_db["x1"], s_db["yc"])],
         color="#333333", lw=0.9, ls=(0, (3.5, 2.5)), head="->", mscale=8.5)

# 5. DAO ..> Model ngang qua hành lang 2-3 (x = 9.63 .. 10.42)
arrow(ax, (d_inv["x1"], 9.75), (m_inv["x0"], 9.75), **DEP)
polyline(ax, [(d_inv["x1"], 9.45), (10.05, 9.45), (10.05, m_item["yc"]), (m_item["x0"], m_item["yc"])],
         color="#333333", lw=0.85, ls=(0, (3.5, 2.5)), head="->", mscale=8.5)
polyline(ax, [(d_promo["x1"], d_promo["yc"]), (9.90, d_promo["yc"]), (9.90, m_promo["yc"] + 0.15),
              (m_promo["x0"], m_promo["yc"] + 0.15)],
         color="#333333", lw=0.85, ls=(0, (3.5, 2.5)), head="->", mscale=8.5)
polyline(ax, [(d_prod["x1"], d_prod["yc"] - 0.15), (10.18, d_prod["yc"] - 0.15), (10.18, m_prod["yc"] + 0.15),
              (m_prod["x0"], m_prod["yc"] + 0.15)],
         color="#333333", lw=0.85, ls=(0, (3.5, 2.5)), head="->", mscale=8.5)
polyline(ax, [(d_cust["x1"], d_cust["yc"]), (9.76, d_cust["yc"]), (9.76, m_cust["yc"]),
              (m_cust["x0"], m_cust["yc"])],
         color="#333333", lw=0.85, ls=(0, (3.5, 2.5)), head="->", mscale=8.5)
polyline(ax, [(d_imp["x1"], d_imp["yc"] - 0.15), (10.05, d_imp["yc"] - 0.15), (10.05, m_simp["yc"]),
              (m_simp["x0"], m_simp["yc"])],
         color="#333333", lw=0.85, ls=(0, (3.5, 2.5)), head="->", mscale=8.5)

# 6. Hợp thành Invoice 1 ◆──> 1..* InvoiceItem (dọc giữa 2 hộp đầu Cột 3)
composition_v((X3, m_inv["y_bot"]), (X3, m_item["y_top"]), mult="1..*")

# 7. Liên kết nội bộ Model sát hành lang phải (x = 14.88)
polyline(ax, [(m_inv["x1"], 9.60), (14.88, 9.60), (14.88, m_cust["yc"]), (m_cust["x1"], m_cust["yc"])],
         color=INK, lw=0.9, head="->", mscale=8.5)
text(ax, 14.54, m_cust["yc"] + 0.20, "0..1", size=5.9, color=INK, ha="left")

polyline(ax, [(m_promo["x1"], m_promo["yc"]), (14.88, m_promo["yc"]), (14.88, m_prod["yc"]), (m_prod["x1"], m_prod["yc"])],
         color=INK, lw=0.9, head="->", mscale=8.5)
text(ax, 14.54, m_prod["yc"] + 0.20, "0..1", size=5.9, color=INK, ha="left")

save(fig, "07_so_do_lop.png")
