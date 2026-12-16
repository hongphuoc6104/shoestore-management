package com.shoestore.util;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Minimal Office Open XML (ECMA-376) spreadsheet writer using only java.util.zip — no external library.
 * <p>Text cells are written as inline strings; integral numbers (Integer, Long, Short, Byte, BigInteger) use the
 * built-in format {@code #,##0}; decimals (Double, Float, BigDecimal) use {@code #,##0.00}. The header row is bold
 * on a light-blue fill and frozen.</p>
 * <pre>
 * XlsxWriter xlsx = new XlsxWriter();
 * xlsx.addSheet("Sản phẩm").header("Mã", "Tên", "Giá").row("SP001", "Biti's", 980000L);
 * xlsx.write(Path.of("san_pham.xlsx"));
 * </pre>
 */
public final class XlsxWriter {
    private static final int STYLE_DEFAULT = 0;
    private static final int STYLE_INTEGER = 1;
    private static final int STYLE_DECIMAL = 2;
    private static final int STYLE_HEADER = 3;

    private final List<Sheet> sheets = new ArrayList<>();
    private final Set<String> sheetNamesLower = new HashSet<>();

    /** One worksheet. Rows are appended in order. */
    public final class Sheet {
        private final String name;
        private final List<Object[]> rows = new ArrayList<>();
        private final List<Boolean> headerRows = new ArrayList<>();
        private int[] columnWidths;

        private Sheet(String name) {
            this.name = name;
        }

        public String getName() {
            return name;
        }

        /** Appends a bold header row. */
        public Sheet header(String... titles) {
            rows.add(titles == null ? new Object[0] : Arrays.copyOf(titles, titles.length, Object[].class));
            headerRows.add(Boolean.TRUE);
            return this;
        }

        /** Appends a data row; Number → numeric cell, null → empty, anything else → text via toString(). */
        public Sheet row(Object... cells) {
            rows.add(cells == null ? new Object[0] : cells.clone());
            headerRows.add(Boolean.FALSE);
            return this;
        }

        public Sheet row(List<?> cells) {
            return row(cells == null ? new Object[0] : cells.toArray());
        }

        /** Column widths in characters (Excel units); 0 or negative keeps the default. */
        public Sheet columnWidths(int... widths) {
            this.columnWidths = widths == null ? null : widths.clone();
            return this;
        }

        public int rowCount() {
            return rows.size();
        }
    }

    /** Adds a sheet; the name is sanitized (max 31 chars, no []:*?/\) and made unique. */
    public Sheet addSheet(String name) {
        Sheet sheet = new Sheet(uniqueSheetName(name));
        sheets.add(sheet);
        return sheet;
    }

    public List<Sheet> getSheets() {
        return List.copyOf(sheets);
    }

    public void write(Path path) throws IOException {
        if (path.getParent() != null) {
            Files.createDirectories(path.getParent());
        }
        try (OutputStream out = new BufferedOutputStream(Files.newOutputStream(path))) {
            write(out);
        }
    }

    /** Writes the workbook; the stream is finished but not closed. */
    public void write(OutputStream out) throws IOException {
        if (sheets.isEmpty()) {
            addSheet("Sheet1");
        }
        ZipOutputStream zip = new ZipOutputStream(out, StandardCharsets.UTF_8);
        putEntry(zip, "[Content_Types].xml", contentTypes());
        putEntry(zip, "_rels/.rels", rootRels());
        putEntry(zip, "docProps/app.xml", appProps());
        putEntry(zip, "xl/workbook.xml", workbook());
        putEntry(zip, "xl/_rels/workbook.xml.rels", workbookRels());
        putEntry(zip, "xl/styles.xml", styles());
        for (int i = 0; i < sheets.size(); i++) {
            putEntry(zip, "xl/worksheets/sheet" + (i + 1) + ".xml", sheetXml(sheets.get(i)));
        }
        zip.finish();
        out.flush();
    }

    private static void putEntry(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private String contentTypes() {
        StringBuilder sb = new StringBuilder(xmlHeader());
        sb.append("<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">")
          .append("<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>")
          .append("<Default Extension=\"xml\" ContentType=\"application/xml\"/>")
          .append("<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>")
          .append("<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>")
          .append("<Override PartName=\"/docProps/app.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.extended-properties+xml\"/>");
        for (int i = 0; i < sheets.size(); i++) {
            sb.append("<Override PartName=\"/xl/worksheets/sheet").append(i + 1)
              .append(".xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>");
        }
        return sb.append("</Types>").toString();
    }

    private static String rootRels() {
        return xmlHeader()
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>"
                + "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/extended-properties\" Target=\"docProps/app.xml\"/>"
                + "</Relationships>";
    }

    private static String appProps() {
        return xmlHeader()
                + "<Properties xmlns=\"http://schemas.openxmlformats.org/officeDocument/2006/extended-properties\">"
                + "<Application>ShoeStore XlsxWriter</Application></Properties>";
    }

    private String workbook() {
        StringBuilder sb = new StringBuilder(xmlHeader());
        sb.append("<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" ")
          .append("xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"><sheets>");
        for (int i = 0; i < sheets.size(); i++) {
            sb.append("<sheet name=\"").append(escape(sheets.get(i).name)).append("\" sheetId=\"").append(i + 1)
              .append("\" r:id=\"rId").append(i + 1).append("\"/>");
        }
        return sb.append("</sheets></workbook>").toString();
    }

    private String workbookRels() {
        StringBuilder sb = new StringBuilder(xmlHeader());
        sb.append("<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">");
        for (int i = 0; i < sheets.size(); i++) {
            sb.append("<Relationship Id=\"rId").append(i + 1)
              .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet")
              .append(i + 1).append(".xml\"/>");
        }
        sb.append("<Relationship Id=\"rId").append(sheets.size() + 1)
          .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>");
        return sb.append("</Relationships>").toString();
    }

    private static String styles() {
        return xmlHeader()
                + "<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"
                + "<fonts count=\"2\"><font><sz val=\"11\"/><name val=\"Calibri\"/></font>"
                + "<font><b/><sz val=\"11\"/><name val=\"Calibri\"/></font></fonts>"
                + "<fills count=\"3\"><fill><patternFill patternType=\"none\"/></fill><fill><patternFill patternType=\"gray125\"/></fill>"
                + "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFDDEBF7\"/><bgColor indexed=\"64\"/></patternFill></fill></fills>"
                + "<borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders>"
                + "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>"
                + "<cellXfs count=\"4\">"
                + "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>"
                + "<xf numFmtId=\"3\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>"
                + "<xf numFmtId=\"4\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>"
                + "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"2\" borderId=\"0\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\"/>"
                + "</cellXfs>"
                + "<cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles>"
                + "</styleSheet>";
    }

    private static String sheetXml(Sheet sheet) {
        StringBuilder sb = new StringBuilder(xmlHeader());
        sb.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">");
        if (!sheet.headerRows.isEmpty() && sheet.headerRows.get(0)) {
            sb.append("<sheetViews><sheetView workbookViewId=\"0\">")
              .append("<pane ySplit=\"1\" topLeftCell=\"A2\" activePane=\"bottomLeft\" state=\"frozen\"/>")
              .append("</sheetView></sheetViews>");
        }
        if (sheet.columnWidths != null && sheet.columnWidths.length > 0) {
            StringBuilder cols = new StringBuilder();
            for (int i = 0; i < sheet.columnWidths.length; i++) {
                if (sheet.columnWidths[i] > 0) {
                    cols.append("<col min=\"").append(i + 1).append("\" max=\"").append(i + 1)
                        .append("\" width=\"").append(sheet.columnWidths[i]).append("\" customWidth=\"1\"/>");
                }
            }
            if (!cols.isEmpty()) {
                sb.append("<cols>").append(cols).append("</cols>");
            }
        }
        sb.append("<sheetData>");
        for (int r = 0; r < sheet.rows.size(); r++) {
            Object[] cells = sheet.rows.get(r);
            boolean header = sheet.headerRows.get(r);
            sb.append("<row r=\"").append(r + 1).append("\">");
            for (int c = 0; c < cells.length; c++) {
                appendCell(sb, columnName(c) + (r + 1), cells[c], header);
            }
            sb.append("</row>");
        }
        sb.append("</sheetData></worksheet>");
        return sb.toString();
    }

    private static void appendCell(StringBuilder sb, String ref, Object value, boolean header) {
        if (value == null) {
            return;
        }
        if (!header && value instanceof Number number && isFinite(number)) {
            int style = isIntegral(number) ? STYLE_INTEGER : STYLE_DECIMAL;
            sb.append("<c r=\"").append(ref).append("\" s=\"").append(style).append("\"><v>")
              .append(numberText(number)).append("</v></c>");
            return;
        }
        String text = String.valueOf(value);
        sb.append("<c r=\"").append(ref).append("\" t=\"inlineStr\"");
        if (header) {
            sb.append(" s=\"").append(STYLE_HEADER).append('"');
        } else {
            sb.append(" s=\"").append(STYLE_DEFAULT).append('"');
        }
        sb.append("><is><t xml:space=\"preserve\">").append(escape(text)).append("</t></is></c>");
    }

    private static boolean isIntegral(Number n) {
        return n instanceof Integer || n instanceof Long || n instanceof Short || n instanceof Byte || n instanceof BigInteger;
    }

    private static boolean isFinite(Number n) {
        if (n instanceof Double d) {
            return Double.isFinite(d);
        }
        if (n instanceof Float f) {
            return Float.isFinite(f);
        }
        return true;
    }

    private static String numberText(Number n) {
        if (n instanceof BigDecimal bd) {
            return bd.toPlainString();
        }
        if (n instanceof Double || n instanceof Float) {
            BigDecimal bd = new BigDecimal(n.toString());
            return bd.stripTrailingZeros().toPlainString();
        }
        return n.toString();
    }

    /** 0 → A, 25 → Z, 26 → AA. */
    static String columnName(int index) {
        StringBuilder sb = new StringBuilder();
        int n = index + 1;
        while (n > 0) {
            int rem = (n - 1) % 26;
            sb.insert(0, (char) ('A' + rem));
            n = (n - 1) / 26;
        }
        return sb.toString();
    }

    private String uniqueSheetName(String raw) {
        String base = raw == null ? "" : raw.replaceAll("[\\[\\]:*?/\\\\]", " ").trim();
        if (base.startsWith("'")) {
            base = base.substring(1);
        }
        if (base.endsWith("'")) {
            base = base.substring(0, base.length() - 1);
        }
        if (base.isBlank()) {
            base = "Sheet" + (sheets.size() + 1);
        }
        if (base.length() > 31) {
            base = base.substring(0, 31);
        }
        String candidate = base;
        int suffix = 2;
        while (sheetNamesLower.contains(candidate.toLowerCase())) {
            String tail = " (" + suffix++ + ")";
            candidate = (base.length() + tail.length() > 31 ? base.substring(0, 31 - tail.length()) : base) + tail;
        }
        sheetNamesLower.add(candidate.toLowerCase());
        return candidate;
    }

    private static String xmlHeader() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n";
    }

    /** XML-escapes text and drops characters that are illegal in XML 1.0. */
    static String escape(String text) {
        StringBuilder sb = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                case '\'' -> sb.append("&apos;");
                default -> {
                    if (c == '\t' || c == '\n' || c == '\r' || c >= 0x20) {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }
}
