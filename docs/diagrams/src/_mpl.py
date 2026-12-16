"""Tiện ích vẽ sơ đồ bằng matplotlib với đơn vị centimet (in đúng khổ 16 cm).

Phông Noto Sans (có đủ dấu tiếng Việt) lấy từ src/main/resources/fonts của dự án.
"""
import os
import sys
import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt  # noqa: E402
from matplotlib import font_manager  # noqa: E402
from matplotlib.patches import Ellipse, FancyBboxPatch, Rectangle, FancyArrowPatch, Circle, Polygon  # noqa: E402

HERE = os.path.dirname(os.path.abspath(__file__))
FONT_DIR = os.path.normpath(os.path.join(HERE, "..", "..", "..", "src", "main", "resources", "fonts"))
for name in ("NotoSans-Regular.ttf", "NotoSans-Bold.ttf", "NotoSans-SemiBold.ttf", "NotoSans-Medium.ttf"):
    path = os.path.join(FONT_DIR, name)
    if os.path.exists(path):
        font_manager.fontManager.addfont(path)
plt.rcParams["font.family"] = ["Noto Sans", "DejaVu Sans"]
plt.rcParams["font.size"] = 8

CM = 1 / 2.54
TEAL = "#00796B"
TEAL_BG = "#E0F2F1"
DARK = "#263238"
GREY = "#455A64"
ORANGE = "#E65100"
ORANGE_BG = "#FFF3E0"
BLUE = "#1565C0"
BLUE_BG = "#E3F2FD"
PURPLE = "#6A1B9A"
PURPLE_BG = "#F3E5F5"
YELLOW_BG = "#FFFDE7"

INK = "#111111"
BORDER = "#222222"
PASTEL_BLUE = "#DCEBFF"
PASTEL_GREEN = "#D9F2E6"
PASTEL_YELLOW = "#FFF2CC"
PASTEL_PURPLE = "#EADCF8"
PASTEL_PINK = "#FADBD8"
PASTEL_GREY = "#F4F6FA"


def canvas(width_cm, height_cm):
    fig = plt.figure(figsize=(width_cm * CM, height_cm * CM))
    ax = fig.add_axes([0, 0, 1, 1])
    ax.set_xlim(0, width_cm)
    ax.set_ylim(0, height_cm)
    ax.set_aspect("equal")
    ax.axis("off")
    return fig, ax


def save(fig, filename):
    out_dir = sys.argv[1] if len(sys.argv) > 1 else os.path.dirname(HERE)
    os.makedirs(out_dir, exist_ok=True)
    path = os.path.join(out_dir, filename)
    fig.savefig(path, dpi=250, facecolor="white")
    plt.close(fig)
    print(path)


def text(ax, x, y, s, size=8, weight="normal", color=DARK, ha="center", va="center", style="normal", z=5, **kw):
    return ax.text(x, y, s, fontsize=size, fontweight=weight, color=color, ha=ha, va=va,
                   fontstyle=style, zorder=z, linespacing=1.25, **kw)


def box(ax, x, y, w, h, label="", fc=TEAL_BG, ec=TEAL, size=8, weight="normal", lw=1.0, round_=0.15,
        ls="-", z=2, color=DARK, va="center", ha="center", pad_top=None):
    """Hộp bo góc với tâm (x, y)."""
    patch = FancyBboxPatch((x - w / 2, y - h / 2), w, h, boxstyle=f"round,pad=0,rounding_size={round_}",
                           fc=fc, ec=ec, lw=lw, ls=ls, zorder=z)
    ax.add_patch(patch)
    if label:
        if pad_top is not None:
            text(ax, x, y + h / 2 - pad_top, label, size=size, weight=weight, color=color, va="top", z=z + 1)
        else:
            text(ax, x, y, label, size=size, weight=weight, color=color, ha=ha, va=va, z=z + 1)
    return patch


def frame(ax, x0, y0, x1, y1, title="", ec=GREY, fc="none", lw=1.0, size=8.5, ls="-", z=1, title_pos="top"):
    ax.add_patch(FancyBboxPatch((x0, y0), x1 - x0, y1 - y0, boxstyle="round,pad=0,rounding_size=0.2",
                                fc=fc, ec=ec, lw=lw, ls=ls, zorder=z))
    if title:
        text(ax, (x0 + x1) / 2, y1 - 0.35, title, size=size, weight="bold", color=DARK, z=z + 1)


def usecase(ax, x, y, label, w=3.3, h=1.05, size=7.6, fc=TEAL_BG, ec=TEAL, lw=1.0, color=DARK):
    ax.add_patch(Ellipse((x, y), w, h, fc=fc, ec=ec, lw=lw, zorder=3))
    text(ax, x, y, label, size=size, color=color, z=4)
    return (x, y, w, h)


def ellipse_edge(uc, toward):
    """Điểm trên biên ellipse uc=(x,y,w,h) theo hướng tới điểm toward."""
    import math
    x, y, w, h = uc
    dx, dy = toward[0] - x, toward[1] - y
    if dx == 0 and dy == 0:
        return x, y
    a, b = w / 2, h / 2
    t = 1 / math.sqrt((dx / a) ** 2 + (dy / b) ** 2)
    return x + dx * t, y + dy * t


def actor(ax, x, y, label, size=8, scale=1.0, head_fc=None, line_color=None, label_color=None):
    s = scale
    hfc = TEAL_BG if head_fc is None else head_fc
    lc = TEAL if line_color is None else line_color
    tc = DARK if label_color is None else label_color
    ax.add_patch(Circle((x, y + 0.75 * s), 0.22 * s, fc=hfc, ec=lc, lw=1.1, zorder=4))
    kw = dict(color=lc, lw=1.1, zorder=4, solid_capstyle="round")
    ax.plot([x, x], [y + 0.53 * s, y - 0.05 * s], **kw)
    ax.plot([x - 0.35 * s, x + 0.35 * s], [y + 0.35 * s, y + 0.35 * s], **kw)
    ax.plot([x, x - 0.3 * s], [y - 0.05 * s, y - 0.5 * s], **kw)
    ax.plot([x, x + 0.3 * s], [y - 0.05 * s, y - 0.5 * s], **kw)
    text(ax, x, y - 0.62 * s, label, size=size, va="top", weight="bold", color=tc, z=7,
         bbox=dict(boxstyle="round,pad=0.08", fc="white", ec="none"))


def arrow(ax, p0, p1, color=GREY, lw=1.0, ls="-", head="-|>", mscale=9, rad=0.0, z=2, shrink=0):
    patch = FancyArrowPatch(p0, p1, arrowstyle=head, mutation_scale=mscale, color=color, lw=lw, ls=ls,
                            connectionstyle=f"arc3,rad={rad}", zorder=z, shrinkA=shrink, shrinkB=shrink)
    ax.add_patch(patch)
    return patch


def polyline(ax, pts, color=GREY, lw=1.0, ls="-", head="->", mscale=10, z=2):
    """Đường gấp khúc; đoạn cuối có mũi tên kiểu `head` (False = không mũi tên)."""
    xs, ys = zip(*pts)
    if not head:
        ax.plot(xs, ys, color=color, lw=lw, ls=ls, zorder=z)
        return
    ax.plot(xs[:-1], ys[:-1], color=color, lw=lw, ls=ls, zorder=z)
    arrow(ax, pts[-2], pts[-1], color=color, lw=lw, ls=ls, mscale=mscale, z=z, head=head)


def label_on(ax, x, y, s, size=6.8, color=DARK, rotation=0, bg="white", style="normal", weight="normal"):
    return ax.text(x, y, s, fontsize=size, color=color, ha="center", va="center", rotation=rotation,
                   fontstyle=style, fontweight=weight, zorder=6, linespacing=1.2,
                   bbox=dict(boxstyle="round,pad=0.15", fc=bg, ec="none") if bg else None)


def pill(ax, x, y, w, h, label, fc="#CFD8DC", ec=DARK, size=8, weight="bold", color=DARK, z=3):
    """Hình bầu dục đầu/cuối lưu đồ (terminator)."""
    patch = FancyBboxPatch((x - w / 2, y - h / 2), w, h,
                           boxstyle=f"round,pad=0,rounding_size={h / 2}",
                           fc=fc, ec=ec, lw=1.1, zorder=z)
    ax.add_patch(patch)
    text(ax, x, y, label, size=size, weight=weight, color=color, z=z + 1)
    return (x, y, w, h)


def diamond(ax, x, y, w, h, label, fc=ORANGE_BG, ec=ORANGE, size=7.4, weight="normal", z=3):
    """Hình thoi điều kiện với tâm (x, y), rộng w, cao h."""
    pts = [(x, y + h / 2), (x + w / 2, y), (x, y - h / 2), (x - w / 2, y)]
    ax.add_patch(Polygon(pts, closed=True, fc=fc, ec=ec, lw=1.05, zorder=z))
    text(ax, x, y, label, size=size, weight=weight, z=z + 1)
    return (x, y, w, h)


def table_card(ax, x, y_top, w, title, cols, hdr_fc=TEAL, hdr_tc="white", ec=TEAL,
               body_fc="#FFFFFF", row_h=0.36, hdr_h=0.52, title_size=7.8, row_size=6.8, z=3):
    """Thẻ bảng ERD / lớp với đỉnh tại y_top và tâm ngang tại x.
    `cols` là list tuple (badge, name, typ) hoặc chuỗi đơn.
    Trả về dict toạ độ hữu ích (x, y_top, y_bot, w, h, row_y)."""
    n = len(cols)
    h = hdr_h + n * row_h + 0.12
    y_bot = y_top - h
    x0 = x - w / 2
    ax.add_patch(Rectangle((x0, y_bot), w, h, fc=body_fc, ec=ec, lw=1.1, zorder=z))
    ax.add_patch(Rectangle((x0, y_top - hdr_h), w, hdr_h, fc=hdr_fc, ec=ec, lw=1.1, zorder=z + 1))
    text(ax, x, y_top - hdr_h / 2, title, size=title_size, weight="bold", color=hdr_tc, z=z + 2)
    row_y = {}
    for i, c in enumerate(cols):
        ry = y_top - hdr_h - 0.06 - (i + 0.5) * row_h
        if i % 2 == 1:
            ax.add_patch(Rectangle((x0 + 0.02, ry - row_h / 2), w - 0.04, row_h,
                                   fc="#F5F7F8", ec="none", zorder=z))
        if isinstance(c, tuple):
            badge, cname, ctype = c
            if badge:
                bc = "#C62828" if "PK" in badge else ("#1565C0" if "FK" in badge else "#6A1B9A")
                text(ax, x0 + 0.10, ry, badge, size=row_size - 0.5, weight="bold", color=bc, ha="left", z=z + 2)
            text(ax, x0 + 0.72, ry, cname, size=row_size,
                 weight="bold" if ("PK" in badge) else "normal", color=DARK, ha="left", z=z + 2)
            if ctype:
                text(ax, x0 + w - 0.10, ry, ctype, size=row_size - 0.5, color=GREY, ha="right", z=z + 2)
            row_y[cname] = ry
        else:
            text(ax, x0 + 0.12, ry, c, size=row_size, color=DARK, ha="left", z=z + 2)
            row_y[i] = ry
    return dict(x=x, x0=x0, x1=x0 + w, y_top=y_top, y_bot=y_bot, yc=(y_top + y_bot) / 2,
                w=w, h=h, row_y=row_y)


def crows_foot_end(ax, pt, direction, kind="many", color=BORDER, lw=0.95, z=5):
    """Vẽ ký hiệu chân chim ERD tại điểm `pt` trên biên thẻ bảng.
    `direction` ∈ ('L','R','U','D') là hướng đường quan hệ đi VÀO biên bảng.
    `kind` ∈ ('one', 'zero_one', 'many')."""
    dirs = {"R": (1.0, 0.0), "L": (-1.0, 0.0), "U": (0.0, 1.0), "D": (0.0, -1.0)}
    ux, uy = dirs[direction]
    px, py = pt

    def back(d):
        return (px - ux * d, py - uy * d)

    def perp(s, p):
        return (p[0] - uy * s, p[1] + ux * s)

    if kind == "many":
        fork = back(0.21)
        p_a = perp(0.115, pt)
        p_b = perp(-0.115, pt)
        ax.plot([fork[0], p_a[0]], [fork[1], p_a[1]], color=color, lw=lw, zorder=z, solid_capstyle="round")
        ax.plot([fork[0], p_b[0]], [fork[1], p_b[1]], color=color, lw=lw, zorder=z, solid_capstyle="round")
    elif kind in ("one", "zero_one"):
        tpt = back(0.10)
        t_a = perp(0.11, tpt)
        t_b = perp(-0.11, tpt)
        ax.plot([t_a[0], t_b[0]], [t_a[1], t_b[1]], color=color, lw=lw, zorder=z, solid_capstyle="round")
        if kind == "zero_one":
            cpt = back(0.225)
            ax.add_patch(Circle(cpt, 0.068, fc="white", ec=color, lw=lw, zorder=z + 1))
