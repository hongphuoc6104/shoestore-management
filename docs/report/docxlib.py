"""Small DSL on top of python-docx for the DNC "Báo cáo kỹ năng nghề nghiệp" layout.

Format: A4, margins T2/B2/L3/R2 cm, Times New Roman 13, line spacing 1.5, justified,
first-line indent 1 cm. Chapter headings centered uppercase bold; table captions above
tables, figure captions below figures (bold italic, numbered per chapter).
"""
from __future__ import annotations

import os
import re

from docx import Document
from docx.enum.section import WD_SECTION
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_BREAK, WD_LINE_SPACING, WD_TAB_ALIGNMENT, WD_TAB_LEADER
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor

FONT = "Times New Roman"
MONO = "Courier New"
HEADER_FILL = "D9E2F3"   # light blue header row like the reference report
CODE_FILL = "F2F2F2"
TEXT_WIDTH_CM = 16.0     # 21 - 3 - 2


# ---------------------------------------------------------------- low-level xml

def _set_run_fonts(rpr_parent, name):
    rpr = rpr_parent.get_or_add_rPr() if hasattr(rpr_parent, "get_or_add_rPr") else rpr_parent
    rfonts = rpr.find(qn("w:rFonts"))
    if rfonts is None:
        rfonts = OxmlElement("w:rFonts")
        rpr.insert(0, rfonts)
    for attr in ("w:asciiTheme", "w:hAnsiTheme", "w:eastAsiaTheme", "w:cstheme"):
        if rfonts.get(qn(attr)) is not None:
            del rfonts.attrib[qn(attr)]
    for attr in ("w:ascii", "w:hAnsi", "w:eastAsia", "w:cs"):
        rfonts.set(qn(attr), name)


def _shade(cell, fill):
    tcpr = cell._tc.get_or_add_tcPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:val"), "clear")
    shd.set(qn("w:color"), "auto")
    shd.set(qn("w:fill"), fill)
    tcpr.append(shd)


def _cell_margins(table, top=25, bottom=25, left=70, right=70):
    tblpr = table._tbl.tblPr
    mar = OxmlElement("w:tblCellMar")
    for side, val in (("top", top), ("left", left), ("bottom", bottom), ("right", right)):
        el = OxmlElement(f"w:{side}")
        el.set(qn("w:w"), str(val))
        el.set(qn("w:type"), "dxa")
        mar.append(el)
    tblpr.append(mar)


def _table_borders(table, val="single", sz=4):
    tblpr = table._tbl.tblPr
    borders = OxmlElement("w:tblBorders")
    for side in ("top", "left", "bottom", "right", "insideH", "insideV"):
        el = OxmlElement(f"w:{side}")
        el.set(qn("w:val"), val)
        el.set(qn("w:sz"), str(sz))
        el.set(qn("w:space"), "0")
        el.set(qn("w:color"), "000000")
        borders.append(el)
    tblpr.append(borders)


def _fix_grid(table, widths_cm):
    tbl = table._tbl
    grid = tbl.tblGrid
    cols = grid.findall(qn("w:gridCol"))
    for gc, w in zip(cols, widths_cm):
        gc.set(qn("w:w"), str(int(w * 567)))
    tblpr = tbl.tblPr
    tw = tblpr.find(qn("w:tblW"))
    if tw is None:
        tw = OxmlElement("w:tblW")
        tblpr.append(tw)
    tw.set(qn("w:w"), str(int(sum(widths_cm) * 567)))
    tw.set(qn("w:type"), "dxa")
    lay = OxmlElement("w:tblLayout")
    lay.set(qn("w:type"), "fixed")
    tblpr.append(lay)


def _repeat_header(row):
    trpr = row._tr.get_or_add_trPr()
    el = OxmlElement("w:tblHeader")
    el.set(qn("w:val"), "true")
    trpr.append(el)


def _cant_split(row):
    trpr = row._tr.get_or_add_trPr()
    el = OxmlElement("w:cantSplit")
    el.set(qn("w:val"), "true")
    trpr.append(el)


def _add_field(paragraph, instr, placeholder=""):
    def fld(kind):
        r = paragraph.add_run()
        el = OxmlElement("w:fldChar")
        el.set(qn("w:fldCharType"), kind)
        if kind == "begin":
            el.set(qn("w:dirty"), "true")
        r._r.append(el)
        return r
    fld("begin")
    r = paragraph.add_run()
    it = OxmlElement("w:instrText")
    it.set(qn("xml:space"), "preserve")
    it.text = f" {instr} "
    r._r.append(it)
    fld("separate")
    paragraph.add_run(placeholder)
    fld("end")


def _page_borders(section):
    sectpr = section._sectPr
    pb = OxmlElement("w:pgBorders")
    pb.set(qn("w:offsetFrom"), "page")
    for side in ("top", "left", "bottom", "right"):
        el = OxmlElement(f"w:{side}")
        el.set(qn("w:val"), "double")
        el.set(qn("w:sz"), "12")
        el.set(qn("w:space"), "24")
        el.set(qn("w:color"), "0A0A8C")
        pb.append(el)
    # pgBorders must come after pgMar/before cols etc.; insert after pgMar
    pgmar = sectpr.find(qn("w:pgMar"))
    pgmar.addnext(pb)


def _page_number_start(section, start=1):
    sectpr = section._sectPr
    pg = OxmlElement("w:pgNumType")
    pg.set(qn("w:start"), str(start))
    pgmar = sectpr.find(qn("w:pgMar"))
    # place after pgBorders/pgMar
    nxt = pgmar.getnext()
    (nxt if nxt is not None and nxt.tag == qn("w:pgBorders") else pgmar).addnext(pg)


# ---------------------------------------------------------------- report builder

INLINE = re.compile(r"(\*\*.+?\*\*|`.+?`|__.+?__)")


class Report:
    def __init__(self):
        self.doc = Document()
        self.chapter = 0
        self.tab_no = 0
        self.fig_no = 0
        self.appendix = None
        self.tables = []   # captions
        self.figures = []
        self.missing = []  # missing images
        self._setup()

    # ------------------------------------------------------------ setup
    def _setup(self):
        d = self.doc
        s = d.sections[0]
        s.page_width, s.page_height = Cm(21), Cm(29.7)
        s.top_margin, s.bottom_margin = Cm(2), Cm(2)
        s.left_margin, s.right_margin = Cm(3), Cm(2)
        s.header_distance, s.footer_distance = Cm(1.0), Cm(1.5)

        st = d.styles
        normal = st["Normal"]
        normal.font.name = FONT
        normal.font.size = Pt(13)
        _set_run_fonts(normal.element, FONT)
        pf = normal.paragraph_format
        pf.line_spacing = 1.5
        pf.space_before = Pt(0)
        pf.space_after = Pt(4)
        pf.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
        pf.first_line_indent = Cm(1)
        pf.widow_control = True

        def heading(name, size, bold=True, italic=False, center=False, upper=False, before=12, after=6, pagebreak=False):
            h = st[name]
            h.font.name = FONT
            h.font.size = Pt(size)
            h.font.bold = bold
            h.font.italic = italic
            h.font.color.rgb = RGBColor(0, 0, 0)
            h.font.all_caps = upper
            _set_run_fonts(h.element, FONT)
            f = h.paragraph_format
            f.alignment = WD_ALIGN_PARAGRAPH.CENTER if center else WD_ALIGN_PARAGRAPH.LEFT
            f.first_line_indent = Cm(0)
            f.space_before = Pt(before)
            f.space_after = Pt(after)
            f.line_spacing = 1.5
            f.keep_with_next = True
            f.page_break_before = pagebreak
            return h

        heading("Heading 1", 14, center=True, upper=True, before=0, after=12, pagebreak=True)
        heading("Heading 2", 13, before=10, after=4)
        heading("Heading 3", 13, italic=True, before=8, after=4)

        def pstyle(name, size=13, bold=False, italic=False, align=WD_ALIGN_PARAGRAPH.CENTER, before=0, after=6, keep=False, spacing=1.5, font=FONT):
            try:
                p = st[name]
            except KeyError:
                p = st.add_style(name, 1)
            p.base_style = st["Normal"]
            p.font.name = font
            p.font.size = Pt(size)
            p.font.bold = bold
            p.font.italic = italic
            _set_run_fonts(p.element, font)
            f = p.paragraph_format
            f.alignment = align
            f.first_line_indent = Cm(0)
            f.space_before = Pt(before)
            f.space_after = Pt(after)
            f.keep_with_next = keep
            f.line_spacing = spacing
            return p

        pstyle("TableCaption", size=12, bold=True, italic=True, before=6, after=4, keep=True)
        pstyle("FigureCaption", size=12, bold=True, italic=True, before=2, after=8)
        pstyle("FrontTitle", size=14, bold=True, after=12)
        pstyle("CellText", size=12, align=WD_ALIGN_PARAGRAPH.LEFT, after=0, spacing=1.15)
        pstyle("CellHead", size=12, bold=True, after=0, spacing=1.15)
        pstyle("CodeText", size=10, align=WD_ALIGN_PARAGRAPH.LEFT, after=0, spacing=1.0, font=MONO)
        pstyle("FigurePara", align=WD_ALIGN_PARAGRAPH.CENTER, before=6, after=0, keep=True, spacing=1.0)
        pstyle("Cover", size=14, bold=True, after=0, spacing=1.15)

        # TOC styles: TNR 13, tab with dot leader at right margin (TOC 1 bold, TOC 2 ind 0.6, TOC 3 ind 0 for LOT/LOF)
        for lvl, ind in ((1, 0), (2, 0.6), (3, 0)):
            name = f"TOC {lvl}"
            try:
                t = st[name]
            except KeyError:
                t = st.add_style(name, 1)
            t.base_style = st["Normal"]
            t.font.name = FONT
            t.font.size = Pt(13)
            t.font.bold = (lvl == 1)
            _set_run_fonts(t.element, FONT)
            f = t.paragraph_format
            f.first_line_indent = Cm(0)
            f.left_indent = Cm(ind)
            f.space_after = Pt(1)
            f.line_spacing = 1.18
            f.alignment = WD_ALIGN_PARAGRAPH.LEFT
            f.tab_stops.add_tab_stop(Cm(TEXT_WIDTH_CM), WD_TAB_ALIGNMENT.RIGHT, WD_TAB_LEADER.DOTS)

        # Link "Table of Figures" style used by LibreOffice for \t indexes
        try:
            tof = st["table of figures"]
        except KeyError:
            tof = st.add_style("table of figures", 1)
        tof.base_style = st["Normal"]
        tof.font.name = FONT
        tof.font.size = Pt(13)
        _set_run_fonts(tof.element, FONT)
        f = tof.paragraph_format
        f.first_line_indent = Cm(0)
        f.space_after = Pt(0.5)
        f.line_spacing = 1.08
        f.alignment = WD_ALIGN_PARAGRAPH.LEFT
        f.tab_stops.add_tab_stop(Cm(TEXT_WIDTH_CM), WD_TAB_ALIGNMENT.RIGHT, WD_TAB_LEADER.DOTS)

        # remove the empty first paragraph python-docx template keeps
        body = d.element.body
        for p in list(body.iterchildren(qn("w:p"))):
            body.remove(p)

    # ------------------------------------------------------------ inline text
    def _runs(self, p, text, size=None, bold=None, italic=None):
        for part in INLINE.split(text):
            if not part:
                continue
            if part.startswith("**") and part.endswith("**"):
                r = p.add_run(part[2:-2])
                r.bold = True
            elif part.startswith("__") and part.endswith("__"):
                r = p.add_run(part[2:-2])
                r.italic = True
            elif part.startswith("`") and part.endswith("`"):
                # identifiers in prose: same font as text; allow soft wrap after . or / on long identifiers
                inner = part[1:-1]
                if len(inner) > 20:
                    inner = re.sub(r"([./])", "\\1\u200b", inner)
                r = p.add_run(inner)
            else:
                r = p.add_run(part)
                if bold is not None:
                    r.bold = bold
            if size:
                r.font.size = Pt(size)
            if italic:
                r.italic = True
        return p

    # ------------------------------------------------------------ blocks
    def p(self, text, indent=True, align=None, bold=None, italic=None, size=None, after=None, before=None, keep=False, line_spacing=None):
        para = self.doc.add_paragraph(style="Normal")
        if not indent:
            para.paragraph_format.first_line_indent = Cm(0)
        if align == "center":
            para.alignment = WD_ALIGN_PARAGRAPH.CENTER
        elif align == "right":
            para.alignment = WD_ALIGN_PARAGRAPH.RIGHT
        elif align == "left":
            para.alignment = WD_ALIGN_PARAGRAPH.LEFT
        if after is not None:
            para.paragraph_format.space_after = Pt(after)
        if before is not None:
            para.paragraph_format.space_before = Pt(before)
        if line_spacing is not None:
            para.paragraph_format.line_spacing = line_spacing
        if keep:
            para.paragraph_format.keep_with_next = True
        self._runs(para, text, size=size, bold=bold, italic=italic)
        return para

    def bullets(self, items, symbol="•"):
        for it in items:
            para = self.doc.add_paragraph(style="Normal")
            f = para.paragraph_format
            f.left_indent = Cm(1.6)
            f.first_line_indent = Cm(-0.6)
            f.tab_stops.add_tab_stop(Cm(1.6))
            f.space_after = Pt(3)
            para.add_run(symbol + "\t")
            self._runs(para, it)

    def numbered(self, items):
        for i, it in enumerate(items, 1):
            para = self.doc.add_paragraph(style="Normal")
            f = para.paragraph_format
            f.left_indent = Cm(1.6)
            f.first_line_indent = Cm(-0.7)
            f.tab_stops.add_tab_stop(Cm(1.6))
            f.space_after = Pt(3)
            para.add_run(f"{i}.\t")
            self._runs(para, it)

    def page_break(self):
        para = self.doc.add_paragraph()
        para.paragraph_format.space_after = Pt(0)
        para.add_run().add_break(WD_BREAK.PAGE)

    def h1(self, text):
        if text.upper().startswith("CHƯƠNG"):
            self.chapter += 1
            self.tab_no = 0
            self.fig_no = 0
        return self.doc.add_paragraph(text, style="Heading 1")

    def h2(self, text):
        return self.doc.add_paragraph(text, style="Heading 2")

    def h3(self, text):
        return self.doc.add_paragraph(text, style="Heading 3")

    def front_title(self, text, pagebreak=True):
        para = self.doc.add_paragraph(text, style="FrontTitle")
        para.paragraph_format.page_break_before = pagebreak
        return para

    def set_appendix(self, letter):
        self.appendix = letter
        self.tab_no = 0
        self.fig_no = 0

    def _prefix(self):
        return self.appendix if self.appendix else str(self.chapter)

    def table(self, caption, header, rows, widths=None, font=12, center_cols=(), bold_first_col=False):
        """Caption above (auto-numbered "Bảng c.n."). Returns the caption label."""
        self.tab_no += 1
        label = f"Bảng {self._prefix()}.{self.tab_no}."
        cap = self.doc.add_paragraph(f"{label} {caption}", style="TableCaption")
        self.tables.append(f"{label} {caption}")
        ncol = len(header)
        t = self.doc.add_table(rows=1, cols=ncol)
        t.alignment = WD_TABLE_ALIGNMENT.CENTER
        t.autofit = False
        _table_borders(t)
        _cell_margins(t)
        if widths is None:
            widths = [TEXT_WIDTH_CM / ncol] * ncol
        scale = TEXT_WIDTH_CM / sum(widths)
        widths = [w * scale for w in widths]
        _fix_grid(t, widths)
        hdr = t.rows[0]
        _repeat_header(hdr)
        _cant_split(hdr)
        for i, h in enumerate(header):
            c = hdr.cells[i]
            c.width = Cm(widths[i])
            _shade(c, HEADER_FILL)
            para = c.paragraphs[0]
            para.style = self.doc.styles["CellHead"]
            self._runs(para, h, size=font)
        for row in rows:
            r = t.add_row()
            _cant_split(r)
            for i, val in enumerate(row):
                c = r.cells[i]
                c.width = Cm(widths[i])
                lines = str(val).split("\n")
                para = c.paragraphs[0]
                para.style = self.doc.styles["CellText"]
                if i in center_cols:
                    para.alignment = WD_ALIGN_PARAGRAPH.CENTER
                self._runs(para, lines[0], size=font, bold=True if (bold_first_col and i == 0) else None)
                for extra in lines[1:]:
                    para = c.add_paragraph(style="CellText")
                    if i in center_cols:
                        para.alignment = WD_ALIGN_PARAGRAPH.CENTER
                    self._runs(para, extra, size=font)
        # compact 3pt spacer paragraph after table
        self._spacer(3)
        return label

    def uc_table(self, caption, rows, widths=(4.2, 11.8), font=12):
        """Key-value use-case specification table: no blue header row, col 1 shaded #F2F2F2 bold 12pt."""
        self.tab_no += 1
        label = f"Bảng {self._prefix()}.{self.tab_no}."
        self.doc.add_paragraph(f"{label} {caption}", style="TableCaption")
        self.tables.append(f"{label} {caption}")
        scale = TEXT_WIDTH_CM / sum(widths)
        w_cm = [w * scale for w in widths]
        t = self.doc.add_table(rows=len(rows), cols=2)
        t.alignment = WD_TABLE_ALIGNMENT.CENTER
        t.autofit = False
        _table_borders(t)
        _cell_margins(t)
        _fix_grid(t, w_cm)
        for r_idx, (key, val) in enumerate(rows):
            r = t.rows[r_idx]
            _cant_split(r)
            c0, c1 = r.cells[0], r.cells[1]
            c0.width, c1.width = Cm(w_cm[0]), Cm(w_cm[1])
            _shade(c0, CODE_FILL)
            p0 = c0.paragraphs[0]
            p0.style = self.doc.styles["CellText"]
            self._runs(p0, str(key), size=font, bold=True)
            lines = str(val).split("\n")
            p1 = c1.paragraphs[0]
            p1.style = self.doc.styles["CellText"]
            self._runs(p1, lines[0], size=font)
            for extra in lines[1:]:
                p_ex = c1.add_paragraph(style="CellText")
                self._runs(p_ex, extra, size=font)
        self._spacer(3)
        return label

    def ref_item(self, tag, text):
        """Reference entry with hanging indent matching DNC sample ([n] at 0.7cm, text column at 1.65cm)."""
        para = self.doc.add_paragraph(style="Normal")
        para.alignment = WD_ALIGN_PARAGRAPH.LEFT
        f = para.paragraph_format
        f.left_indent = Cm(1.65)
        f.first_line_indent = Cm(-0.95)
        f.tab_stops.add_tab_stop(Cm(1.65))
        f.space_after = Pt(3)
        f.line_spacing = 1.25
        para.add_run(f"{tag}\t")
        self._runs(para, text)
        return para

    def _spacer(self, pt=3):
        sp = self.doc.add_paragraph()
        f = sp.paragraph_format
        f.first_line_indent = Cm(0)
        f.space_before = Pt(0)
        f.space_after = Pt(0)
        f.line_spacing_rule = WD_LINE_SPACING.EXACTLY
        f.line_spacing = Pt(pt)

    def figure(self, path, caption, width_cm=15.0, max_height_cm=None):
        self.fig_no += 1
        label = f"Hình {self._prefix()}.{self.fig_no}."
        self.figures.append(f"{label} {caption}")
        para = self.doc.add_paragraph(style="FigurePara")
        if path and os.path.exists(path):
            run = para.add_run()
            w = Cm(width_cm)
            if max_height_cm:
                try:
                    from PIL import Image
                    with Image.open(path) as im:
                        iw, ih = im.size
                    if ih / iw * width_cm > max_height_cm:
                        w = Cm(max_height_cm * iw / ih)
                except Exception:
                    pass
            run.add_picture(path, width=w)
        else:
            self.missing.append(path)
            para.add_run(f"[THIẾU HÌNH: {os.path.basename(str(path))}]").bold = True
        self.doc.add_paragraph(f"{label} {caption}", style="FigureCaption")
        return label

    def code(self, text, font=8.8):
        t = self.doc.add_table(rows=1, cols=1)
        t.alignment = WD_TABLE_ALIGNMENT.CENTER
        _table_borders(t, sz=4)
        _cell_margins(t, top=60, bottom=60, left=100, right=100)
        _fix_grid(t, [TEXT_WIDTH_CM])
        _cant_split(t.rows[0])
        c = t.rows[0].cells[0]
        c.width = Cm(TEXT_WIDTH_CM)
        _shade(c, CODE_FILL)
        lines = text.strip("\n").split("\n")
        para = c.paragraphs[0]
        para.style = self.doc.styles["CodeText"]
        for i, line in enumerate(lines):
            if i:
                para = c.add_paragraph(style="CodeText")
            r = para.add_run(line if line else " ")
            r.font.size = Pt(font)
            r.font.name = MONO
            _set_run_fonts(r._r, MONO)
        self._spacer(3)

    def toc(self, instr):
        para = self.doc.add_paragraph()
        para.paragraph_format.first_line_indent = Cm(0)
        _add_field(para, instr, "Nhấn F9 (Word) hoặc Công cụ › Cập nhật (LibreOffice) để cập nhật mục lục.")
        return para

    # ------------------------------------------------------------ sections
    def new_body_section(self):
        """Start the numbered body section (page numbers from 1, centered footer)."""
        sec = self.doc.add_section(WD_SECTION.NEW_PAGE)
        sec.footer_distance = Cm(1.5)
        sec.footer.is_linked_to_previous = False
        sec.header.is_linked_to_previous = False
        para = sec.footer.paragraphs[0]
        para.alignment = WD_ALIGN_PARAGRAPH.CENTER
        para.paragraph_format.first_line_indent = Cm(0)
        _add_field(para, "PAGE", "1")
        for r in para.runs:
            r.font.size = Pt(13)
        _page_number_start(sec, 1)
        # remove page borders inherited (python-docx copies sectPr) 
        pb = sec._sectPr.find(qn("w:pgBorders"))
        if pb is not None:
            sec._sectPr.remove(pb)
        return sec

    def cover_borders(self):
        _page_borders(self.doc.sections[0])

    def save(self, path):
        # ask Word to refresh fields on open
        settings = self.doc.settings.element
        uf = OxmlElement("w:updateFields")
        uf.set(qn("w:val"), "true")
        settings.append(uf)
        self.doc.save(path)
