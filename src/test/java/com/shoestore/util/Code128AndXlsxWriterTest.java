package com.shoestore.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.w3c.dom.Document;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Code128AndXlsxWriterTest {

    @Test
    void code128ChecksumSymbolsQuietZoneAndAsciiValidation() {
        // ISO/IEC 15417 Code Set B: 'A' (ASCII 65) -> value 33 -> (104 + 33*1) mod 103 = 137 mod 103 = 34
        assertEquals(34, Code128.checksum("A"));
        assertArrayEquals(new int[]{104, 33, 34, 106}, Code128.symbols("A"));

        // Modules for "A": 10 quiet + 11 (start) + 11 ('A') + 11 (chk) + 13 (stop) + 10 quiet = 66
        boolean[] modules = Code128.modules("A");
        assertEquals(66, modules.length);
        for (int i = 0; i < Code128.QUIET_ZONE_MODULES; i++) {
            assertFalse(modules[i], "Left quiet zone must be light");
            assertFalse(modules[modules.length - 1 - i], "Right quiet zone must be light");
        }
        assertTrue(modules[Code128.QUIET_ZONE_MODULES], "Start B begins with a 2-module bar");
        assertTrue(modules[modules.length - Code128.QUIET_ZONE_MODULES - 1], "Stop symbol ends with a 2-module bar");

        BufferedImage img = Code128.render("8936000000001", 2, 60, true);
        assertEquals(Code128.modules("8936000000001").length * 2, img.getWidth());
        assertTrue(img.getHeight() > 60);
        assertEquals(Color.WHITE.getRGB(), img.getRGB(2, 10));
        assertEquals(Color.BLACK.getRGB(), img.getRGB(Code128.QUIET_ZONE_MODULES * 2, 10));

        assertFalse(Code128.isEncodable(null));
        assertFalse(Code128.isEncodable(""));
        assertFalse(Code128.isEncodable("Giày dép"));
        assertFalse(Code128.isEncodable("ABC\n123"));
        assertTrue(Code128.isEncodable("SP001-42 ~!"));
        assertThrows(IllegalArgumentException.class, () -> Code128.checksum("Mã có dấu"));
    }

    @Test
    void xlsxWriterProducesValidZipWithExpectedOoxmlPartsStylesAndEscaping(@TempDir Path tempDir) throws Exception {
        Path file = tempDir.resolve("bao_cao.xlsx");
        XlsxWriter writer = new XlsxWriter();
        writer.addSheet("Sản phẩm [2026]")
                .header("Mã", "Tên & Mô tả", "Giá bán", "Tỷ lệ")
                .columnWidths(12, 32, 16, 12)
                .row("SP001", "Biti's <Hunter> \"X\"", 980_000L, 0.35);
        writer.addSheet("Sản phẩm [2026]") // duplicate name -> deduplicated
                .header("Tháng", "Doanh thu")
                .row("2026-12", 15_450_000);
        writer.write(file);

        Set<String> requiredEntries = Set.of(
                "[Content_Types].xml",
                "_rels/.rels",
                "docProps/app.xml",
                "xl/workbook.xml",
                "xl/_rels/workbook.xml.rels",
                "xl/styles.xml",
                "xl/worksheets/sheet1.xml",
                "xl/worksheets/sheet2.xml"
        );

        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        DocumentBuilder db = dbf.newDocumentBuilder();

        try (ZipFile zip = new ZipFile(file.toFile())) {
            for (String entryName : requiredEntries) {
                ZipEntry entry = zip.getEntry(entryName);
                assertNotNull(entry, "Missing OOXML part: " + entryName);
                try (InputStream in = zip.getInputStream(entry)) {
                    Document doc = db.parse(in);
                    assertNotNull(doc.getDocumentElement());
                }
            }
            String sheet1;
            try (InputStream in = zip.getInputStream(zip.getEntry("xl/worksheets/sheet1.xml"))) {
                sheet1 = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
            assertTrue(sheet1.contains("Biti&apos;s &lt;Hunter&gt; &quot;X&quot;"));
            assertTrue(sheet1.contains("<c r=\"C2\" s=\"1\"><v>980000</v></c>"));
            assertTrue(sheet1.contains("<c r=\"D2\" s=\"2\"><v>0.35</v></c>"));
        }

        assertEquals("A", XlsxWriter.columnName(0));
        assertEquals("Z", XlsxWriter.columnName(25));
        assertEquals("AA", XlsxWriter.columnName(26));
    }
}
