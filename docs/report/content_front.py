"""Covers, LỜI CẢM ƠN, NHẬN XÉT, MỤC LỤC, DANH MỤC BẢNG/HÌNH/TỪ VIẾT TẮT."""
import os
from docx.enum.section import WD_SECTION
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.shared import Cm, Pt
from docx.oxml import OxmlElement
from docx.oxml.ns import qn

HERE = os.path.dirname(os.path.abspath(__file__))
LOGO_PATH = os.path.join(HERE, "dnc_logo.png")

STUDENT = "TRẦN CHÍ HÀO"
MSSV = "236741"
CLASS_CODE = "DH24KPM01"
ADVISOR = "ThS. Bùi Thị Diễm Trinh"
TITLE_1 = "XÂY DỰNG PHẦN MỀM QUẢN LÝ BÁN HÀNG"
TITLE_2 = "CHO CỬA HÀNG GIÀY DÉP"


def _cover_line(r, text, size=14, bold=True, before=0, after=0):
    p = r.doc.add_paragraph(style="Cover")
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(before)
    p.paragraph_format.space_after = Pt(after)
    run = p.add_run(text)
    run.bold = bold
    run.font.size = Pt(size)
    return p


def _embed_dnc_logo(r):
    p = r.doc.add_paragraph(style="Cover")
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(18)
    p.paragraph_format.space_after = Pt(12)
    p.add_run().add_picture(LOGO_PATH, width=Cm(3.6))


def _cover(r, inner):
    _cover_line(r, "TRƯỜNG ĐẠI HỌC NAM CẦN THƠ", before=24)
    _cover_line(r, "TRUNG TÂM ĐÀO TẠO CHUẨN ĐẦU RA")
    _cover_line(r, "VÀ PHÁT TRIỂN NGUỒN NHÂN LỰC", after=18)
    if not inner:
        _embed_dnc_logo(r)
        _cover_line(r, STUDENT, before=60)
    else:
        _cover_line(r, STUDENT, before=72)
        _cover_line(r, f"MSSV: {MSSV}", bold=True, size=12, before=4)
    _cover_line(r, "ĐỀ TÀI", size=13, before=42)
    _cover_line(r, TITLE_1, size=17, before=4)
    _cover_line(r, TITLE_2, size=17)
    _cover_line(r, "BÁO CÁO KỸ NĂNG NGHỀ NGHIỆP", size=14, before=42)
    if inner:
        _cover_line(r, f"LỚP: {CLASS_CODE}", size=12, before=38)
        _cover_line(r, "CÁN BỘ HƯỚNG DẪN", size=13, before=48)
        _cover_line(r, ADVISOR, size=13, bold=True, before=2)
        _cover_line(r, "Tháng 12 – 2026", size=13, before=165)
    else:
        _cover_line(r, "Tháng 12 – 2026", size=13, before=220)


def build(r, F):
    # ---- outer cover (section 0: double border, DNC logo, no page number)
    _cover(r, inner=False)
    r.cover_borders()
    # ---- inner cover (section 1: no border, no logo, no page number — matches sample page 2)
    sec_inner = r.doc.add_section(WD_SECTION.NEW_PAGE)
    sec_inner.footer.is_linked_to_previous = False
    sec_inner.header.is_linked_to_previous = False
    pb = sec_inner._sectPr.find(qn("w:pgBorders"))
    if pb is not None:
        sec_inner._sectPr.remove(pb)
    _cover(r, inner=True)
    # ---- body (section 2: page numbers from 1 starting at LỜI CẢM ƠN)
    r.new_body_section()

    # ---- LỜI CẢM ƠN (page 1)
    r.front_title("LỜI CẢM ƠN", pagebreak=False)
    r.p("Em xin cảm ơn Ban Giám hiệu Trường Đại học Nam Cần Thơ và quý thầy cô Trung tâm Đào tạo "
        "chuẩn đầu ra và Phát triển nguồn nhân lực đã tổ chức học phần Kỹ năng nghề nghiệp, tạo điều "
        "kiện để em thực hiện đề tài này.")
    r.p("Em cảm ơn giảng viên hướng dẫn đã duyệt đề tài, theo dõi tiến độ hằng tuần và góp ý cho "
        "phần phân tích, thiết kế cũng như quyển báo cáo.")
    r.p("Em cũng cảm ơn các chủ cửa hàng giày dép đã cho em quan sát quy trình bán hàng, nhập hàng "
        "và chăm sóc khách quen; các quan sát đó là cơ sở cho phần khảo sát ở Chương 3.")
    r.p("Báo cáo chắc chắn còn thiếu sót; em mong nhận được góp ý của quý thầy cô.")
    r.p("Em xin chân thành cảm ơn!")
    r.p("Cần Thơ, ngày … tháng … năm 2026", align="right", indent=False, italic=True, before=12, after=0)
    r.p("Sinh viên thực hiện", align="right", indent=False, bold=True, after=48)
    r.p(STUDENT.title(), align="right", indent=False, bold=True)

    # ---- NHẬN XÉT
    from docx.enum.text import WD_TAB_ALIGNMENT, WD_TAB_LEADER
    from docxlib import TEXT_WIDTH_CM
    r.front_title("NHẬN XÉT CỦA GIẢNG VIÊN HƯỚNG DẪN")
    for _ in range(15):
        dp = r.p("\t", indent=False, align="left", size=13, after=4)
        dp.paragraph_format.tab_stops.add_tab_stop(Cm(TEXT_WIDTH_CM), WD_TAB_ALIGNMENT.RIGHT, WD_TAB_LEADER.DOTS)
    r.p("Cần Thơ, ngày … tháng … năm 2026", align="right", indent=False, italic=True, before=12, after=0)
    r.p("Giảng viên hướng dẫn", align="right", indent=False, bold=True, after=0)
    r.p("(Ký và ghi rõ họ tên)", align="right", indent=False, italic=True)

    # ---- MỤC LỤC / DANH MỤC
    r.front_title("MỤC LỤC")
    r.toc('TOC \\o "1-2" \\h \\z \\u')
    r.front_title("DANH MỤC BẢNG")
    r.toc('TOC \\h \\z \\t "TableCaption,3"')
    r.front_title("DANH MỤC HÌNH")
    r.toc('TOC \\h \\z \\t "FigureCaption,3"')

    # ---- TỪ VIẾT TẮT (no caption number: front matter list)
    r.front_title("DANH MỤC TỪ VIẾT TẮT")
    rows = [
        ("ACID", "Atomicity, Consistency, Isolation, Durability – bốn tính chất của giao dịch"),
        ("API", "Application Programming Interface – giao diện lập trình ứng dụng"),
        ("CRUD", "Create, Read, Update, Delete – thêm, đọc, sửa, xóa"),
        ("CSDL", "Cơ sở dữ liệu"),
        ("DAO", "Data Access Object – đối tượng truy cập dữ liệu"),
        ("DFD", "Data Flow Diagram – sơ đồ luồng dữ liệu"),
        ("EDT", "Event Dispatch Thread – luồng xử lý sự kiện của Swing"),
        ("ERD", "Entity Relationship Diagram – mô hình thực thể – quan hệ"),
        ("GUI", "Graphical User Interface – giao diện đồ họa người dùng"),
        ("GVHD", "Giảng viên hướng dẫn"),
        ("JDBC", "Java Database Connectivity – chuẩn kết nối CSDL của Java"),
        ("JDK / JVM", "Java Development Kit / Java Virtual Machine"),
        ("KM", "Khuyến mãi"),
        ("LOC", "Lines of Code – số dòng mã nguồn"),
        ("OOXML", "Office Open XML – chuẩn định dạng tệp .xlsx / .docx (ECMA-376)"),
        ("PDF", "Portable Document Format – định dạng tài liệu di động"),
        ("POS", "Point of Sale – điểm bán hàng tại quầy"),
        ("RBAC", "Role-Based Access Control – phân quyền theo vai trò"),
        ("SHA", "Secure Hash Algorithm – họ hàm băm an toàn"),
        ("SQL", "Structured Query Language – ngôn ngữ truy vấn có cấu trúc"),
        ("UML", "Unified Modeling Language – ngôn ngữ mô hình hóa thống nhất"),
        ("WAL", "Write-Ahead Logging – chế độ ghi nhật ký trước của SQLite"),
    ]
    _plain_table(r, ["Từ viết tắt", "Diễn giải"], rows, [3.5, 12.5])


def _plain_table(r, header, rows, widths):
    """Table without numbered caption (front matter)."""
    from docxlib import _table_borders, _cell_margins, _fix_grid, _shade, _repeat_header, HEADER_FILL
    from docx.enum.table import WD_TABLE_ALIGNMENT
    t = r.doc.add_table(rows=1, cols=len(header))
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    _table_borders(t)
    _cell_margins(t)
    _fix_grid(t, widths)
    _repeat_header(t.rows[0])
    for i, h in enumerate(header):
        c = t.rows[0].cells[i]
        c.width = Cm(widths[i])
        _shade(c, HEADER_FILL)
        c.paragraphs[0].style = r.doc.styles["CellHead"]
        c.paragraphs[0].add_run(h)
    for row in rows:
        cells = t.add_row().cells
        for i, v in enumerate(row):
            cells[i].width = Cm(widths[i])
            p = cells[i].paragraphs[0]
            p.style = r.doc.styles["CellText"]
            run = p.add_run(v)
            if i == 0:
                p.alignment = WD_ALIGN_PARAGRAPH.CENTER
