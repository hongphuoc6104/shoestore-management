#!/usr/bin/env python3
"""Automated verification of BaoCao_KyNangNgheNghiep_QuanLyCuaHangGiayDep.{docx,pdf}."""
import glob, os, re, subprocess, sys
import docx

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
DOCX_PATH = os.path.join(ROOT, "BaoCao_KyNangNgheNghiep_QuanLyCuaHangGiayDep.docx")
PDF_PATH = os.path.join(ROOT, "BaoCao_KyNangNgheNghiep_QuanLyCuaHangGiayDep.pdf")


def collect_java_classes():
    names = set()
    for pat in ("src/main/java/**/*.java", "src/test/java/**/*.java"):
        for f in glob.glob(os.path.join(ROOT, pat), recursive=True):
            names.add(os.path.splitext(os.path.basename(f))[0])
    return names


def extract_docx_text(doc):
    parts = [p.text for p in doc.paragraphs if p.text.strip()]
    for t in doc.tables:
        for row in t.rows:
            for cell in row.cells:
                txt = cell.text.strip()
                if txt:
                    parts.append(txt)
    return "\n".join(parts)


def main():
    issues = []
    notes = []

    if not os.path.exists(DOCX_PATH):
        print(f"MISSING: {DOCX_PATH}")
        sys.exit(1)
    if not os.path.exists(PDF_PATH):
        issues.append(f"Missing PDF: {PDF_PATH}")

    doc = docx.Document(DOCX_PATH)
    full_text = extract_docx_text(doc)
    notes.append(f"DOCX paragraphs={len(doc.paragraphs)}, tables={len(doc.tables)}, sections={len(doc.sections)}, inline_shapes={len(doc.inline_shapes)}")

    # Section A4 & margins check
    for idx, sec in enumerate(doc.sections):
        w_cm = round(sec.page_width.cm, 1) if sec.page_width else 0
        h_cm = round(sec.page_height.cm, 1) if sec.page_height else 0
        t_cm = round(sec.top_margin.cm, 1) if sec.top_margin else 0
        b_cm = round(sec.bottom_margin.cm, 1) if sec.bottom_margin else 0
        l_cm = round(sec.left_margin.cm, 1) if sec.left_margin else 0
        r_cm = round(sec.right_margin.cm, 1) if sec.right_margin else 0
        notes.append(f"Section {idx}: {w_cm}x{h_cm}cm margins T={t_cm} B={b_cm} L={l_cm} R={r_cm}")

    # Cover & metadata (#20: complete, no placeholders left)
    required_cover = [
        "TRƯỜNG ĐẠI HỌC NAM CẦN THƠ",
        "TRẦN CHÍ HÀO",
        "236741",
        "DH24KPM01",
        "ThS. Bùi Thị Diễm Trinh",
        "BÁO CÁO KỸ NĂNG NGHỀ NGHIỆP",
    ]
    for item in required_cover:
        if item.lower() not in full_text.lower():
            issues.append(f"Cover/required text missing: {item!r}")

    forbidden_placeholders = [
        "[HỌ VÀ TÊN SINH VIÊN]",
        "[LỚP]",
        "[GVHD]",
        "[HỌC VỊ, HỌ TÊN GVHD]",
        "Wave7",
        "Wave8",
    ]
    for ph in forbidden_placeholders:
        if ph.lower() in full_text.lower():
            issues.append(f"Forbidden placeholder/stale text present: {ph!r}")

    # Chapters & sections
    required_headings = [
        "LỜI CẢM ƠN",
        "NHẬN XÉT CỦA GIẢNG VIÊN HƯỚNG DẪN",
        "MỤC LỤC",
        "DANH MỤC BẢNG",
        "DANH MỤC HÌNH",
        "DANH MỤC TỪ VIẾT TẮT",
        "CHƯƠNG 1",
        "CHƯƠNG 2",
        "CHƯƠNG 3",
        "CHƯƠNG 4",
        "CHƯƠNG 5",
        "CHƯƠNG 6",
        "TÀI LIỆU THAM KHẢO",
        "PHỤ LỤC",
    ]
    for h in required_headings:
        if h.lower() not in full_text.lower():
            issues.append(f"Missing required section heading: {h!r}")

    # Numbered tables & figures
    bangs = sorted(set(re.findall(r"Bảng\s+[0-9A]+\.\d+", full_text)))
    hinhs = sorted(set(re.findall(r"Hình\s+\d+\.\d+", full_text)))
    tcs = sorted(set(re.findall(r"\bTC\d{2}\b", full_text)))
    notes.append(f"Tables captioned ({len(bangs)}): {bangs[:10]} ...")
    notes.append(f"Figures captioned ({len(hinhs)}): {hinhs[:10]} ...")
    notes.append(f"Test cases ({len(tcs)}): {tcs}")

    # Check Java class names ending in Dao/Service/Panel/Frame/Dialog/Test/Initializer/Seeder/Writer
    java_classes = collect_java_classes()
    std_allow = {
        "JPanel", "JFrame", "JDialog", "JTabbedPane", "JScrollPane", "JOptionPane",
        "ExecutorService", "PrintService", "FileWriter", "BufferedWriter", "PrintWriter",
        "StringWriter", "OutputStreamWriter",
    }
    mentioned = sorted(set(re.findall(
        r"\b[A-Z][A-Za-z0-9_]*(?:Dao|Service|Panel|Frame|Dialog|Test|Initializer|Seeder|Writer|Guard|Renderer)\b",
        full_text
    )))
    unknown_classes = [c for c in mentioned if c not in java_classes and c not in std_allow]
    if unknown_classes:
        issues.append(f"Class names in report not found in src/: {unknown_classes}")
    else:
        notes.append(f"All {len(mentioned)} matched Java class identifiers exist in src/: {mentioned}")

    # Cliché / marketing adjectives scan
    cliches = ["hiện đại", "vượt trội", "toàn diện", "ưu việt", "hoàn hảo", "đột phá", "tối ưu hóa tuyệt đối"]
    for w in cliches:
        hits = [p.text.strip()[:120] for p in doc.paragraphs if w in p.text.lower()]
        if hits:
            issues.append(f"Marketing cliché {w!r} ({len(hits)} hits): e.g. {hits[0]!r}")

    # PDF checks
    if os.path.exists(PDF_PATH):
        info = subprocess.run(["pdfinfo", PDF_PATH], capture_output=True, text=True)
        for line in info.stdout.splitlines():
            if line.startswith(("Pages:", "Page size:")):
                notes.append("PDF " + line)
        pdftxt = subprocess.run(["pdftotext", PDF_PATH, "-"], capture_output=True, text=True).stdout
        for bad in ("Error! Bookmark not defined", "Lỗi! Chưa xác định dấu trang"):
            if bad.lower() in pdftxt.lower():
                issues.append(f"PDF broken TOC/bookmark error: {bad}")

    print("=== REPORT VERIFICATION NOTES ===")
    for n in notes:
        print(" -", n)
    print("=== REPORT VERIFICATION ISSUES ===")
    if not issues:
        print(" NONE")
    else:
        for i in issues:
            print(" [ISSUE]", i)


if __name__ == "__main__":
    main()
