package org.jax.mgi.fewi.view;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.jax.mgi.fewi.util.FormatHelper;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.support.RequestContextUtils;

public abstract class AbstractBigExcelView extends AbstractReportView {
    private static final String EXTENSION = ".xlsx";
    private static final String SEPARATOR = "_";
    private static final String HEADER_STYLE = "header";
    private static final String WRAPPED_STYLE = "wrapped";
    private static final String TOP_STYLE = "top";
    private String url;

    public AbstractBigExcelView() {
        setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
    }
    public void setUrl(String url) {
        this.url = url;
    }
    @Override
    protected final void renderMergedOutputModel(Map<String, Object> model, HttpServletRequest request,
            HttpServletResponse response) throws Exception {
        try (SXSSFWorkbook workbook = url != null ? getTemplateSource(url, request) : new SXSSFWorkbook()) {
            buildExcelDocument(model, workbook, request, response);
            response.setContentType(getContentType());
            ServletOutputStream out = response.getOutputStream();
            workbook.write(out);
            out.flush();
        }
    }
    protected SXSSFWorkbook getTemplateSource(String url, HttpServletRequest request)
            throws ServletException, IOException {
        Locale locale = RequestContextUtils.getLocale(request);
        String lang = locale.getLanguage();
        String country = locale.getCountry();
        String source = null;
        Resource inputFile = null;
        if (country.length() > 1) {
            source = url + SEPARATOR + lang + SEPARATOR + country + EXTENSION;
            inputFile = getApplicationContext().getResource(source);
        }
        if ((inputFile == null || !inputFile.exists()) && lang.length() > 1) {
            source = url + SEPARATOR + lang + EXTENSION;
            inputFile = getApplicationContext().getResource(source);
        }
        if (inputFile == null || !inputFile.exists()) {
            source = url + EXTENSION;
            inputFile = getApplicationContext().getResource(source);
        }
        if (!inputFile.exists()) throw new IOException("Excel template not found: " + source);
        try (var in = inputFile.getInputStream()) {
            XSSFWorkbook template = new XSSFWorkbook(in);
            try {
                logger.debug("Loaded Excel workbook '{}'" + source);
                return new SXSSFWorkbook(template, 100);
            } catch (RuntimeException e) {
                template.close();
                throw e;
            }
        }
    }
    protected abstract void buildExcelDocument(Map<String, Object> model, SXSSFWorkbook workbook,
            HttpServletRequest request, HttpServletResponse response) throws Exception;
    protected Cell getCell(Sheet sheet, int row, int col) {
        Row sheetRow = sheet.getRow(row);
        if (sheetRow == null) sheetRow = sheet.createRow(row);
        Cell cell = sheetRow.getCell(col);
        if (cell == null) cell = sheetRow.createCell(col);
        return cell;
    }
    protected void setText(Cell cell, String text) {
        cell.setCellValue(text);
    }
    protected void addNextCell(Row row) {
        row.createCell(getNextCellIdx(row));
    }
    protected void addNextCellValue(Row row, String value) {
        row.createCell(getNextCellIdx(row)).setCellValue(value == null ? "" : value);
    }
    private int getNextCellIdx(Row row) {
        return Math.max(0, row.getLastCellNum());
    }
    protected void addStyles(Sheet sheet, Map<String, CellStyle> styles) {
        CellStyle hs = sheet.getWorkbook().createCellStyle();
        hs.setBorderBottom(BorderStyle.THIN);
        Font bold = sheet.getWorkbook().createFont();
        bold.setItalic(true);
        bold.setBold(true);
        hs.setFont(bold);
        styles.put(HEADER_STYLE, hs);
        CellStyle wrapped = sheet.getWorkbook().createCellStyle();
        wrapped.setWrapText(true);
        wrapped.setVerticalAlignment(VerticalAlignment.TOP);
        styles.put(WRAPPED_STYLE, wrapped);
        CellStyle top = sheet.getWorkbook().createCellStyle();
        top.setVerticalAlignment(VerticalAlignment.TOP);
        styles.put(TOP_STYLE, top);
    }
    protected void addHeaderRow(Sheet sheet, int[] columnWidth, Map<String, CellStyle> styles,
            String[] titles) throws Exception {
        CellStyle hs = styles.get(HEADER_STYLE);
        Row header = sheet.createRow(0);
        for (int i = 0; i < titles.length; i++) {
            Cell cell = header.createCell(i);
            cell.setCellValue(titles[i]);
            if (hs != null) cell.setCellStyle(hs);
            int desiredWidth = FormatHelper.maxWidth(titles[i]);
            if (desiredWidth > columnWidth[i]) columnWidth[i] = desiredWidth;
        }
    }
    protected void addDataRow(Sheet sheet, int[] columnWidth, Map<String, CellStyle> styles,
            List<String> values) {
        Row row = sheet.createRow(sheet.getLastRowNum() + 1);
        int col = -1;
        CellStyle top = styles.get(TOP_STYLE);
        CellStyle wrapped = styles.get(WRAPPED_STYLE);
        for (String s : values) {
            col++;
            Cell cell = row.createCell(getNextCellIdx(row));
            if (s == null) {
                cell.setCellValue("");
            } else {
                cell.setCellValue(s);
                int desiredWidth = FormatHelper.maxWidth(s);
                if (desiredWidth > columnWidth[col]) columnWidth[col] = desiredWidth;
                if (wrapped != null && top != null) {
                    cell.setCellStyle(s.contains("\n") ? wrapped : top);
                }
            }
        }
    }
    protected void applyStandardFormat(Sheet sheet, int[] columnWidth, int[] maxColumnWidth) {
        for (int i = 0; i < columnWidth.length; i++) {
            int width = Math.min(columnWidth[i], maxColumnWidth[i]);
            if (width > 0) sheet.setColumnWidth(i, (width + 1) * 255);
        }
        sheet.createFreezePane(0, 1);
        logger.debug("normal exit from applyStandardFormat()");
    }
}
