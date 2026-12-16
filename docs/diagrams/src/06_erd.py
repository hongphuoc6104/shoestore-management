"""Hình 4.2: Sơ đồ liên kết thực thể (ERD) cơ sở dữ liệu cửa hàng giày dép (11 bảng)."""
from matplotlib.patches import Rectangle
from _mpl import canvas, save, text, label_on, crows_foot_end, INK, BORDER

W, H = 15.5, 11.5
fig, ax = canvas(W, H)

# Màu thanh tiêu đề theo đúng 5 nhóm nghiệp vụ trong Mục 4.2.1
C_HR = "#1976D2"     # Nhân sự & tài khoản: employees, customers, users
C_CAT = "#00796B"    # Danh mục: categories, products
C_PROMO = "#7B1FA2"  # Khuyến mãi: promotions
C_SALE = "#2E7D32"   # Bán hàng: invoices, invoice_items
C_IMP = "#C62828"    # Nhập kho: stock_imports, stock_import_items
C_LOG = "#455A64"    # Kiểm toán: activity_logs


def entity_card(x, y_top, w, name, rows, hdr_fc, hdr_h=0.42, row_h=0.295, title_size=8.0, row_size=7.0):
    """Vẽ thẻ thực thể ERD nền trắng thuần, tiêu đề màu, không cột kiểu dữ liệu SQL."""
    h = hdr_h + len(rows) * row_h + 0.08
    y_bot = y_top - h
    x0 = x - w / 2
    ax.add_patch(Rectangle((x0, y_bot), w, h, fc="white", ec=BORDER, lw=0.95, zorder=3))
    ax.add_patch(Rectangle((x0, y_top - hdr_h), w, hdr_h, fc=hdr_fc, ec=BORDER, lw=0.95, zorder=4))
    text(ax, x, y_top - hdr_h / 2, name, size=title_size, weight="bold", color="white", z=5)
    row_y = {}
    for i, (kind, label) in enumerate(rows):
        ry = y_top - hdr_h - 0.04 - (i + 0.5) * row_h
        if kind == "PK":
            t = text(ax, x0 + 0.11, ry, f"{label}  PK", size=row_size, weight="bold", color=INK, ha="left", z=5)
            # Gạch chân khóa chính chuẩn ERD
            ax.plot([x0 + 0.11, x0 + 0.36], [ry - 0.10, ry - 0.10], color=INK, lw=0.85, zorder=5)
        elif kind == "FK":
            text(ax, x0 + 0.11, ry, f"{label}", size=row_size, color=INK, ha="left", z=5)
        else:
            text(ax, x0 + 0.11, ry, label, size=row_size, color=INK, ha="left", z=5)
        row_y[i] = ry
        row_y[label] = ry
    return dict(x=x, x0=x0, x1=x0 + w, y_top=y_top, y_bot=y_bot, yc=(y_top + y_bot) / 2, w=w, h=h, row_y=row_y)


def rel(pts, dir_start, kind_start, dir_end, kind_end, verb, vx, vy, rot=0):
    """Vẽ đường quan hệ trực giao kèm ký hiệu chân chim ở hai đầu và động từ tiếng Việt."""
    xs, ys = zip(*pts)
    ax.plot(xs, ys, color=BORDER, lw=0.95, zorder=2)
    crows_foot_end(ax, pts[0], dir_start, kind=kind_start, color=BORDER, lw=0.95)
    crows_foot_end(ax, pts[-1], dir_end, kind=kind_end, color=BORDER, lw=0.95)
    label_on(ax, vx, vy, verb, size=6.9, color=INK, rotation=rot, bg="white", style="italic")


# ══════════════════ CỘT 1 (TRÁI): KIỂM TOÁN & NHÂN SỰ / TÀI KHOẢN ══════════════════
X1, W1 = 2.52, 4.04
t_logs = entity_card(X1, 11.36, W1, "activity_logs", [
    ("PK", "id"),
    ("FK", "user_id  FK (null)"),
    ("", "username, employee_name, role"),
    ("", "action_type, module_name"),
    ("", "target_code, description, created_at"),
], C_LOG, row_size=6.45)

t_users = entity_card(X1, 8.48, W1, "users", [
    ("PK", "id"),
    ("", "username (UQ), password_hash"),
    ("", "role, active"),
    ("FK", "employee_id  FK (null)"),
    ("FK", "customer_id  FK (null)"),
], C_HR)

t_cust = entity_card(X1, 5.60, W1, "customers", [
    ("PK", "id"),
    ("", "customer_code (UQ), full_name"),
    ("", "phone, address"),
    ("", "loyalty_points, total_spent"),
], C_HR)

t_emp = entity_card(X1, 3.10, W1, "employees", [
    ("PK", "id"),
    ("", "employee_code (UQ), full_name"),
    ("", "phone, address"),
    ("", "position, status"),
], C_HR)

# ══════════════════ CỘT 2 (GIỮA): BÁN HÀNG & NHẬP KHO ══════════════════
X2, W2 = 7.82, 4.26
t_inv = entity_card(X2, 11.36, W2, "invoices", [
    ("PK", "id"),
    ("", "invoice_code (UQ), created_at"),
    ("FK", "customer_id  FK (null)"),
    ("FK", "employee_id  FK"),
    ("", "subtotal_amount, total_amount"),
    ("", "promo_discount, tier_discount"),
    ("", "manual_discount, points_discount"),
    ("", "points_used, points_earned"),
    ("", "amount_paid, change_amount"),
    ("", "promotion_note"),
], C_SALE, row_h=0.275, row_size=6.7)

t_inv_it = entity_card(X2, 7.36, W2, "invoice_items", [
    ("PK", "id"),
    ("FK", "invoice_id  FK"),
    ("FK", "product_id  FK"),
    ("", "quantity, unit_price, subtotal"),
], C_SALE)

t_imp_it = entity_card(X2, 4.98, W2, "stock_import_items", [
    ("PK", "id"),
    ("FK", "import_id  FK"),
    ("FK", "product_id  FK"),
    ("", "quantity, import_price, subtotal"),
], C_IMP)

t_imp = entity_card(X2, 2.48, W2, "stock_imports", [
    ("PK", "id"),
    ("", "import_code (UQ), supplier_name"),
    ("FK", "employee_id  FK"),
    ("", "created_at, total_cost"),
], C_IMP)

# ══════════════════ CỘT 3 (PHẢI): KHUYẾN MÃI & DANH MỤC SẢN PHẨM ══════════════════
X3, W3 = 13.25, 4.22
t_promo = entity_card(X3, 11.36, W3, "promotions", [
    ("PK", "id"),
    ("", "name, type"),
    ("FK", "product_id  FK (null)"),
    ("", "percent, buy_qty, free_qty"),
    ("", "min_invoice_total"),
    ("", "start_date, end_date, active"),
], C_PROMO)

t_prod = entity_card(X3, 8.26, W3, "products", [
    ("PK", "id"),
    ("", "product_code (UQ), barcode (UQ)"),
    ("FK", "category_id  FK"),
    ("", "name, brand, size, color"),
    ("", "import_price, selling_price"),
    ("", "stock_quantity, reorder_level"),
    ("", "status, image_path"),
], C_CAT)

t_cat = entity_card(X3, 4.82, W3, "categories", [
    ("PK", "id"),
    ("", "category_code (UQ), name"),
    ("", "brand, description"),
], C_CAT)

# ══════════════════ 12 QUAN HỆ CHÂN CHIM (0 CẮT CHÉO, ĐỘNG TỪ TIẾNG VIỆT NHẤT QUÁN) ══════════════════
# 1. users (0..1) ──< activity_logs (ghi nhận)
rel([(X1, t_users["y_top"]), (X1, t_logs["y_bot"])],
    "D", "zero_one", "U", "many", "ghi nhận", X1 + 0.62, (t_users["y_top"] + t_logs["y_bot"]) / 2)

# 2. customers (0..1) ──< users (tài khoản)
rel([(X1, t_cust["y_top"]), (X1, t_users["y_bot"])],
    "D", "zero_one", "U", "many", "tài khoản", X1 + 0.66, (t_cust["y_top"] + t_users["y_bot"]) / 2)

# 3. employees (0..1) ──< users (tài khoản — vòng biên trái x = 0.14)
y_emp_pk = t_emp["row_y"][0]
y_usr_emp = t_users["row_y"][3]
rel([(t_emp["x0"], y_emp_pk), (0.14, y_emp_pk), (0.14, y_usr_emp), (t_users["x0"], y_usr_emp)],
    "R", "zero_one", "R", "many", "tài khoản", 0.16, 4.60, rot=90)

# 4. customers (0..1) ──< invoices (mua — hành lang x = 4.95)
y_cus_pk = t_cust["row_y"][0]
y_inv_cus = t_inv["row_y"][2]
rel([(t_cust["x1"], y_cus_pk), (4.95, y_cus_pk), (4.95, y_inv_cus), (t_inv["x0"], y_inv_cus)],
    "L", "zero_one", "R", "many", "mua", 4.95, 7.65, rot=90)

# 5. employees (1) ──< invoices (lập — hành lang x = 5.32, không cắt cạnh 4)
y_inv_emp = t_inv["row_y"][3]
rel([(t_emp["x1"], y_emp_pk + 0.08), (5.32, y_emp_pk + 0.08), (5.32, y_inv_emp), (t_inv["x0"], y_inv_emp)],
    "L", "one", "R", "many", "lập", 5.32, 6.15, rot=90)

# 6. employees (1) ──< stock_imports (lập — hành lang x = 5.05 phía dưới)
y_imp_emp = t_imp["row_y"][2]
rel([(t_emp["x1"], y_emp_pk - 0.35), (5.05, y_emp_pk - 0.35), (5.05, y_imp_emp), (t_imp["x0"], y_imp_emp)],
    "L", "one", "R", "many", "lập", 5.05, 1.72, rot=90)

# 7. invoices (1) ──< invoice_items (gồm)
rel([(X2, t_inv["y_bot"]), (X2, t_inv_it["y_top"])],
    "U", "one", "D", "many", "gồm", X2 + 0.48, (t_inv["y_bot"] + t_inv_it["y_top"]) / 2)

# 8. stock_imports (1) ──< stock_import_items (gồm)
rel([(X2, t_imp["y_top"]), (X2, t_imp_it["y_bot"])],
    "D", "one", "U", "many", "gồm", X2 + 0.48, (t_imp["y_top"] + t_imp_it["y_bot"]) / 2)

# 9. products (1) ──< invoice_items (được bán — hành lang x = 10.42)
y_prd_pk = t_prod["row_y"][0]
y_iit_prd = t_inv_it["row_y"][2]
rel([(t_prod["x0"], y_prd_pk + 0.06), (10.42, y_prd_pk + 0.06), (10.42, y_iit_prd), (t_inv_it["x1"], y_iit_prd)],
    "R", "one", "L", "many", "được bán", 10.42, 7.05, rot=90)

# 10. products (1) ──< stock_import_items (được nhập — hành lang x = 10.78, không cắt cạnh 9)
y_sit_prd = t_imp_it["row_y"][2]
rel([(t_prod["x0"], y_prd_pk - 0.32), (10.78, y_prd_pk - 0.32), (10.78, y_sit_prd), (t_imp_it["x1"], y_sit_prd)],
    "R", "one", "L", "many", "được nhập", 10.78, 5.45, rot=90)

# 11. products (0..1) ──< promotions (áp dụng)
rel([(X3, t_prod["y_top"]), (X3, t_promo["y_bot"])],
    "D", "zero_one", "U", "many", "áp dụng", X3 + 0.65, (t_prod["y_top"] + t_promo["y_bot"]) / 2)

# 12. categories (1) ──< products (thuộc)
rel([(X3, t_cat["y_top"]), (X3, t_prod["y_bot"])],
    "D", "one", "U", "many", "thuộc", X3 + 0.55, (t_cat["y_top"] + t_prod["y_bot"]) / 2)

save(fig, "06_erd.png")
