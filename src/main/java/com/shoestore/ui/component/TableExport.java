package com.shoestore.ui.component;

import com.shoestore.util.XlsxWriter;

import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.TableColumn;
import javax.swing.table.TableColumnModel;
import javax.swing.table.TableModel;
import java.awt.Component;
import java.awt.GraphicsEnvironment;
import java.awt.print.PrinterException;
import java.io.File;
import java.nio.file.Path;
import java.text.MessageFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Shared "Xuất Excel" / "In / PDF" support for every data table in the application.
 * Excel export goes through {@link XlsxWriter}; printing uses {@link JTable#print}, and a PDF is produced by
 * choosing a PDF printer (Microsoft Print to PDF on Windows, "Print to File" on Linux) in the print dialog.
 */
public final class TableExport {

    public static final String EXCEL_TOOLTIP = "Xuất dữ liệu đang hiển thị ra tệp Excel (.xlsx)";
    public static final String PRINT_TOOLTIP = "In bảng hoặc lưu PDF (chọn máy in \"Microsoft Print to PDF\" / \"Print to File\")";

    private static final Pattern GROUPED_NUMBER = Pattern.compile("^-?\\d{1,3}(,\\d{3})+$");
    private static final Pattern PLAIN_INTEGER = Pattern.compile("^-?(0|[1-9]\\d{0,8})$");
    private static final Pattern DECIMAL = Pattern.compile("^-?(0|[1-9]\\d{0,8})\\.\\d+$");
    private static final String[] NUMERIC_SUFFIXES = {" VNĐ", " đôi", " sp", " SP", " HĐ", " điểm", " ngày"};

    private TableExport() {
    }

    /** One sheet of a workbook: a sheet name and the table whose visible rows are exported. */
    public record SheetSource(String name, JTable table) {
    }

    public static JButton createExcelButton() {
        JButton button = new JButton("Xuất Excel", VectorIcons.excelIcon(15, com.shoestore.ui.theme.UiColors.PRIMARY));
        ActionToolbar.styleSecondaryButton(button);
        button.setToolTipText(EXCEL_TOOLTIP);
        return button;
    }

    public static JButton createPrintButton() {
        JButton button = new JButton("In / PDF", VectorIcons.printIcon(15, com.shoestore.ui.theme.UiColors.PRIMARY));
        ActionToolbar.styleSecondaryButton(button);
        button.setToolTipText(PRINT_TOOLTIP);
        return button;
    }

    public static void exportExcel(Component parent, String baseFileName, String sheetName, JTable table) {
        exportExcel(parent, baseFileName, List.of(new SheetSource(sheetName, table)));
    }

    public static void exportExcel(Component parent, String baseFileName, List<SheetSource> sheets) {
        if (sheets == null || sheets.isEmpty()) {
            return;
        }
        File target = chooseTargetFile(parent, baseFileName);
        if (target == null) {
            return;
        }
        try {
            int rows = writeWorkbook(target.toPath(), sheets);
            JOptionPane.showMessageDialog(parent,
                    "Đã xuất " + rows + " dòng (" + sheets.size() + " trang tính) ra tệp:\n" + target.getAbsolutePath(),
                    "Xuất Excel thành công", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception exception) {
            JOptionPane.showMessageDialog(parent, "Không thể xuất Excel: " + exception.getMessage(),
                    "Lỗi xuất Excel", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Writes the given tables (visible row order, visible columns) to an .xlsx file and returns the data row count. */
    public static int writeWorkbook(Path file, List<SheetSource> sheets) throws Exception {
        XlsxWriter writer = new XlsxWriter();
        int totalRows = 0;
        for (SheetSource source : sheets) {
            JTable table = source.table();
            var sheet = writer.addSheet(safeSheetName(source.name()));
            List<Integer> columns = exportableColumns(table);
            TableModel model = table.getModel();
            TableColumnModel columnModel = table.getColumnModel();

            String[] headers = new String[columns.size()];
            int[] widths = new int[columns.size()];
            for (int i = 0; i < columns.size(); i++) {
                TableColumn column = columnModel.getColumn(columns.get(i));
                headers[i] = String.valueOf(column.getHeaderValue());
                widths[i] = Math.max(10, Math.min(60, column.getPreferredWidth() / 7));
            }
            sheet.header(headers);
            sheet.columnWidths(widths);

            for (int viewRow = 0; viewRow < table.getRowCount(); viewRow++) {
                int modelRow = table.convertRowIndexToModel(viewRow);
                Object[] values = new Object[columns.size()];
                for (int i = 0; i < columns.size(); i++) {
                    int modelColumn = columnModel.getColumn(columns.get(i)).getModelIndex();
                    values[i] = toCellValue(model.getValueAt(modelRow, modelColumn));
                }
                sheet.row(values);
                totalRows++;
            }
        }
        writer.write(file);
        return totalRows;
    }

    public static void printTable(Component parent, JTable table, String title) {
        if (GraphicsEnvironment.isHeadless()) {
            return;
        }
        String safeTitle = escapeMessageFormat(title + " - " + LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        try {
            table.print(JTable.PrintMode.FIT_WIDTH,
                    new MessageFormat(safeTitle),
                    new MessageFormat("Trang {0}"),
                    true, null, true);
        } catch (PrinterException exception) {
            JOptionPane.showMessageDialog(parent, "Không thể in: " + exception.getMessage(),
                    "Lỗi in ấn", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Converts a table cell into an Excel value: numbers (incl. "1,250,000 VNĐ", "12 đôi") become numeric cells. */
    public static Object toCellValue(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof Number) {
            return value;
        }
        if (value instanceof Boolean bool) {
            return bool ? "Có" : "Không";
        }
        if (value instanceof Icon) {
            return "";
        }
        String text = value.toString().trim();
        String core = text;
        for (String suffix : NUMERIC_SUFFIXES) {
            if (core.endsWith(suffix)) {
                core = core.substring(0, core.length() - suffix.length()).trim();
                break;
            }
        }
        if (GROUPED_NUMBER.matcher(core).matches()) {
            return Long.parseLong(core.replace(",", ""));
        }
        if (PLAIN_INTEGER.matcher(core).matches()) {
            return Long.parseLong(core);
        }
        if (DECIMAL.matcher(core).matches()) {
            return Double.parseDouble(core);
        }
        return text;
    }

    private static List<Integer> exportableColumns(JTable table) {
        List<Integer> result = new ArrayList<>();
        TableColumnModel columnModel = table.getColumnModel();
        for (int i = 0; i < columnModel.getColumnCount(); i++) {
            TableColumn column = columnModel.getColumn(i);
            Object header = column.getHeaderValue();
            boolean hidden = column.getMaxWidth() == 0 || (column.getWidth() == 0 && column.getPreferredWidth() == 0);
            boolean iconColumn = Icon.class.isAssignableFrom(table.getModel().getColumnClass(column.getModelIndex()));
            if (!hidden && !iconColumn && header != null && !header.toString().isBlank()) {
                result.add(i);
            }
        }
        return result;
    }

    private static File chooseTargetFile(Component parent, String baseFileName) {
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmm"));
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Lưu tệp Excel");
        chooser.setFileFilter(new FileNameExtensionFilter("Bảng tính Excel (*.xlsx)", "xlsx"));
        chooser.setSelectedFile(new File(baseFileName + "_" + stamp + ".xlsx"));
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".xlsx")) {
            file = new File(file.getParentFile(), file.getName() + ".xlsx");
        }
        if (file.exists()) {
            int confirm = JOptionPane.showConfirmDialog(parent, "Tệp đã tồn tại. Ghi đè?", "Xác nhận ghi đè",
                    JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (confirm != JOptionPane.YES_OPTION) {
                return null;
            }
        }
        return file;
    }

    private static String safeSheetName(String name) {
        String cleaned = (name == null || name.isBlank() ? "Sheet" : name).replaceAll("[\\\\/?*\\[\\]:]", " ").trim();
        return cleaned.length() > 31 ? cleaned.substring(0, 31) : cleaned;
    }

    private static String escapeMessageFormat(String text) {
        return text.replace("'", "''").replace("{", "'{'").replace("}", "'}'");
    }
}
