package com.MCIT.ArchiveManagementSystem.services.reports;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.ClientAnchor;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellAddress;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFDrawing;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import com.MCIT.ArchiveManagementSystem.dtos.reports.ArchiveReportDataDTO;
import com.MCIT.ArchiveManagementSystem.dtos.reports.NarrativeReportDTO;
import com.MCIT.ArchiveManagementSystem.dtos.reports.NarrativeSectionDTO;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class ExcelReportGenerator {

    private static final String FONT_NAME = "Arial";
    private static final int SUMMARY_MERGE_COLS = 6;
    private static final int APPROX_CHARS_PER_LINE = 90;

    // One empty spacer column on each side of the content, so the report sits in
    // the center
    private static final int COL_OFFSET = 1;

    private static final String EMIRATE_LOGO_PATH = "images/emarat.png";
    private static final String SUPREME_COURT_LOGO_PATH = "images/logo.png";
    private static final int HEADER_LOGO_ROWS = 6;

    private static final String[] HEADER_CENTER_LINES_PS = {
            "د افغانستان اسلامی امارت",
            "ستره محکمه",
            "د تحریراتو ریاست",
            "د آرشیف امریت",
            "د آرشیف مدیریت"
    };

    // NOTE: translated for convenience — confirm the exact official Dari
    // wording your organization uses before relying on this for formal
    // letterhead use.
    private static final String[] HEADER_CENTER_LINES_FA = {
            "امارت اسلامی افغانستان",
            "ستره محکمه",
            "ریاست تحریرات",
            "آمریت آرشیف",
            "مدیریت آرشیف"
    };

    /**
     * Generates an Excel workbook containing only the narrative summary sheet.
     * The raw tabular data (ArchiveReportDataDTO) is accepted for backward
     * compatibility with callers but is no longer rendered.
     */
    public byte[] generate(ArchiveReportDataDTO data, NarrativeReportDTO narrative, ReportLanguage language) {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
                ByteArrayOutputStream os = new ByteArrayOutputStream()) {

            writeSummarySheet(workbook, data, narrative, language);

            workbook.write(os);
            return os.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate Excel report: " + e.getMessage(), e);
        }
    }

    // ---------------- Summary sheet ----------------

    private void writeSummarySheet(XSSFWorkbook workbook, ArchiveReportDataDTO data,
            NarrativeReportDTO narrative, ReportLanguage language) {
        String sheetName = language == ReportLanguage.FA ? "راپور خلص" : "لنډیز راپور";
        XSSFSheet sheet = workbook.createSheet(sheetName);
        sheet.setRightToLeft(true);

        // Clean background: no gridlines on screen or when printed
        sheet.setDisplayGridlines(false);
        sheet.setPrintGridlines(false);
        sheet.setDisplayRowColHeadings(false);

        // Open the sheet at A1 with 100% zoom
        sheet.setZoom(100);
        sheet.showInPane(0, 0);

        // Print setup: one page wide, portrait
        sheet.setFitToPage(true);
        sheet.getPrintSetup().setFitWidth((short) 1);
        sheet.getPrintSetup().setFitHeight((short) 0);
        sheet.getPrintSetup().setLandscape(false);

        // Spacer | 6 content columns | spacer
        int[] widths = { 12000, 4500, 4500, 4500, 4500, 4500, 4500, 12000 };
        for (int i = 0; i < widths.length; i++) {
            sheet.setColumnWidth(i, widths[i]);
        }

        int rowIdx = writeHeader(workbook, sheet, language);

        CellStyle titleStyle = summaryTitleStyle(workbook);
        CellStyle periodStyle = summaryPeriodStyle(workbook);
        CellStyle headingStyle = summaryHeadingStyle(workbook);
        CellStyle bodyStyle = summaryBodyStyle(workbook);

        rowIdx = writeWrappedParagraph(sheet, rowIdx, narrative.getTitle(), titleStyle);
        rowIdx = writeWrappedParagraph(sheet, rowIdx, narrative.getPeriodLabel(), periodStyle);
        rowIdx++; // spacer

        rowIdx = writeWrappedParagraph(sheet, rowIdx, narrative.getIntroduction(), bodyStyle);
        rowIdx++; // spacer

        if (narrative.getSections() != null) {
            for (NarrativeSectionDTO section : narrative.getSections()) {
                rowIdx = writeWrappedParagraph(sheet, rowIdx, section.getHeading(), headingStyle);
                rowIdx = writeWrappedParagraph(sheet, rowIdx, section.getBody(), bodyStyle);
                rowIdx++; // spacer
            }
        }

        String conclusionHeading = language == ReportLanguage.FA ? "نتیجه:" : "پایله:";
        rowIdx = writeWrappedParagraph(sheet, rowIdx, conclusionHeading, headingStyle);
        writeWrappedParagraph(sheet, rowIdx, narrative.getConclusion(), bodyStyle);

        // Center on the printed page and print only the content columns
        sheet.setHorizontallyCenter(true);
        workbook.setPrintArea(workbook.getSheetIndex(sheet), COL_OFFSET, COL_OFFSET + SUMMARY_MERGE_COLS - 1, 0,
                rowIdx);

        sheet.setActiveCell(new CellAddress(0, COL_OFFSET));
    }

    // ---------------- Header: logos + centered title block ----------------

    private int writeHeader(XSSFWorkbook workbook, XSSFSheet sheet, ReportLanguage language) {
        int startRow = 0;
        int endRow = startRow + HEADER_LOGO_ROWS - 1;
        int lastCol = COL_OFFSET + SUMMARY_MERGE_COLS - 1;

        CellStyle blankWhiteStyle = blankWhiteStyle(workbook);

        // Ensure the rows exist, set height, and pre-fill every header cell white
        for (int r = startRow; r <= endRow; r++) {
            Row row = sheet.getRow(r) != null ? sheet.getRow(r) : sheet.createRow(r);
            row.setHeightInPoints(20f);
            for (int c = COL_OFFSET; c <= lastCol; c++) {
                Cell cell = row.getCell(c) != null ? row.getCell(c) : row.createCell(c);
                cell.setCellStyle(blankWhiteStyle);
            }
        }

        // Center text block
        String[] centerLines = language == ReportLanguage.FA ? HEADER_CENTER_LINES_FA : HEADER_CENTER_LINES_PS;
        CellStyle headerTextStyle = headerCenterTextStyle(workbook);
        for (int i = 0; i < centerLines.length; i++) {
            int r = startRow + i;
            Row row = sheet.getRow(r);
            Cell cell = row.getCell(COL_OFFSET + 1) != null ? row.getCell(COL_OFFSET + 1)
                    : row.createCell(COL_OFFSET + 1);
            cell.setCellValue(centerLines[i]);
            cell.setCellStyle(headerTextStyle);
            if (lastCol - 1 > COL_OFFSET + 1) {
                sheet.addMergedRegion(new CellRangeAddress(r, r, COL_OFFSET + 1, lastCol - 1));
            }
        }

        // Emirate logo -> first content column (visual RIGHT because sheet is RTL)
        insertLogo(workbook, sheet, EMIRATE_LOGO_PATH, startRow, endRow, COL_OFFSET, COL_OFFSET);

        // Supreme Court logo -> last content column (visual LEFT because sheet is RTL)
        insertLogo(workbook, sheet, SUPREME_COURT_LOGO_PATH, startRow, endRow, lastCol, lastCol);

        int nextRow = endRow + 1;
        nextRow++; // spacer row before the rest of the report
        return nextRow;
    }

    private void insertLogo(XSSFWorkbook workbook, XSSFSheet sheet, String classpathLocation,
            int row1, int row2, int col1, int col2) {
        byte[] imageBytes = readClasspathImage(classpathLocation);
        if (imageBytes == null) {
            return;
        }

        int pictureIdx = workbook.addPicture(imageBytes, Workbook.PICTURE_TYPE_PNG);
        XSSFDrawing drawing = sheet.createDrawingPatriarch();
        ClientAnchor anchor = drawing.createAnchor(0, 0, 0, 0, col1, row1, col2 + 1, row2 + 1);
        anchor.setAnchorType(ClientAnchor.AnchorType.MOVE_AND_RESIZE);
        drawing.createPicture(anchor, pictureIdx);
    }

    private byte[] readClasspathImage(String location) {
        try (InputStream is = new ClassPathResource(location).getInputStream()) {
            return is.readAllBytes();
        } catch (IOException e) {
            return null;
        }
    }

    /**
     * Writes a single merged, word-wrapped paragraph, honoring existing \n
     * line breaks (used by numbered lists) when estimating row height.
     */
    private int writeWrappedParagraph(XSSFSheet sheet, int rowIdx, String text, CellStyle style) {
        String safeText = text != null ? text : "";
        Row row = sheet.createRow(rowIdx);
        Cell cell = row.createCell(COL_OFFSET);
        cell.setCellValue(safeText);
        cell.setCellStyle(style);
        sheet.addMergedRegion(new CellRangeAddress(rowIdx, rowIdx, COL_OFFSET, COL_OFFSET + SUMMARY_MERGE_COLS - 1));

        int lines = 0;
        for (String part : safeText.split("\n", -1)) {
            lines += Math.max(1, (int) Math.ceil(part.length() / (double) APPROX_CHARS_PER_LINE));
        }
        lines = Math.max(1, lines);
        row.setHeightInPoints(Math.max(18f, lines * 16f));

        return rowIdx + 1;
    }

    // ---------------- Fonts & styles ----------------

    private Font baseFont(XSSFWorkbook workbook, short size, boolean bold) {
        Font font = workbook.createFont();
        font.setFontName(FONT_NAME);
        font.setFontHeightInPoints(size);
        font.setBold(bold);
        return font;
    }

    private CellStyle summaryTitleStyle(XSSFWorkbook wb) {
        CellStyle s = wb.createCellStyle();
        s.setFont(baseFont(wb, (short) 16, true));
        s.setAlignment(HorizontalAlignment.RIGHT);
        s.setVerticalAlignment(VerticalAlignment.CENTER);
        return s;
    }

    private CellStyle summaryPeriodStyle(XSSFWorkbook wb) {
        CellStyle s = wb.createCellStyle();
        Font font = baseFont(wb, (short) 11, false);
        font.setItalic(true);
        s.setFont(font);
        s.setAlignment(HorizontalAlignment.RIGHT);
        return s;
    }

    private CellStyle summaryHeadingStyle(XSSFWorkbook wb) {
        CellStyle s = wb.createCellStyle();
        s.setFont(baseFont(wb, (short) 12, true));
        s.setAlignment(HorizontalAlignment.RIGHT);
        s.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        s.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return s;
    }

    private CellStyle summaryBodyStyle(XSSFWorkbook wb) {
        CellStyle s = wb.createCellStyle();
        s.setFont(baseFont(wb, (short) 11, false));
        s.setAlignment(HorizontalAlignment.RIGHT);
        s.setVerticalAlignment(VerticalAlignment.TOP);
        s.setWrapText(true);
        return s;
    }

    private CellStyle headerCenterTextStyle(XSSFWorkbook wb) {
        CellStyle s = wb.createCellStyle();
        s.setFont(baseFont(wb, (short) 13, true));
        s.setAlignment(HorizontalAlignment.CENTER);
        s.setVerticalAlignment(VerticalAlignment.CENTER);
        s.setFillForegroundColor(IndexedColors.WHITE.getIndex());
        s.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return s;
    }

    private CellStyle blankWhiteStyle(XSSFWorkbook wb) {
        CellStyle s = wb.createCellStyle();
        s.setFillForegroundColor(IndexedColors.WHITE.getIndex());
        s.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return s;
    }
}