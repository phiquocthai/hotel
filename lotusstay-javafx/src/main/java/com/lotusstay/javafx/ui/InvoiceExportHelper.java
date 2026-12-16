package com.lotusstay.javafx.ui;

import com.lotusstay.javafx.model.Invoice;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Xuất báo cáo danh sách hóa đơn LotusStay theo mẫu chuyên nghiệp:
 * - Hỗ trợ Excel (.xlsx) đầy đủ định dạng tiêu đề, màu sắc, bảng kẻ viền, số tiền VND và dòng Tổng cộng.
 * - Hỗ trợ CSV UTF-8 BOM cho Excel khi người dùng chọn định dạng .csv.
 * - Không xuất cột STT dư thừa; giữ nguyên số 0 đầu của Số điện thoại.
 */
public class InvoiceExportHelper {

    private static final String HOTEL_NAME = "KHÁCH SẠN LOTUSSTAY HOTEL & SUITES";
    private static final String HOTEL_INFO = "Địa chỉ: 123 Luxury Boulevard, TP. Hồ Chí Minh  |  ĐT: 1900 6868  |  Email: contact@lotusstay.com";
    private static final String REPORT_TITLE = "TỔNG HỢP HÓA ĐƠN & ĐỐI SOÁT DOANH THU";

    private static final String[] HEADERS = {
            "Khách hàng", "Số điện thoại", "Số phòng",
            "Tiền phòng", "Tiền dịch vụ", "Phụ thu", "Giảm giá",
            "Tổng cộng", "Đã thu", "Còn lại",
            "Trạng thái", "Nhân viên", "Ngày tạo", "Ngày sửa"
    };

    private static final int[] COL_WIDTHS = {
            25, 16, 12, 16, 16, 14, 14, 17, 17, 17, 21, 21, 18, 18
    };

    private static final DateTimeFormatter EXPORT_TIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter DATE_VN_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public static String buildFilterSummary(String keyword, String statusFilter, LocalDate fromDate, LocalDate toDate) {
        String period;
        if (fromDate != null && toDate != null) {
            period = "Từ " + fromDate.format(DATE_VN_FMT) + " đến " + toDate.format(DATE_VN_FMT);
        } else if (fromDate != null) {
            period = "Từ " + fromDate.format(DATE_VN_FMT);
        } else if (toDate != null) {
            period = "Đến " + toDate.format(DATE_VN_FMT);
        } else {
            period = "Tất cả";
        }

        String status = (statusFilter != null && !statusFilter.isBlank()) ? statusFilter : "Tất cả thanh toán";
        String kw = (keyword != null && !keyword.isBlank()) ? " • Từ khóa: \"" + keyword.trim() + "\"" : "";
        return "Ngày xuất: " + LocalDateTime.now().format(EXPORT_TIME_FMT)
                + "  |  Kỳ: " + period + " • Lọc: " + status + kw;
    }

    public static void exportToXlsx(File file, List<Invoice> list, String filterSummary) throws IOException {
        try (ZipOutputStream zos = new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(file)), StandardCharsets.UTF_8)) {
            writeEntry(zos, "[Content_Types].xml", contentTypesXml());
            writeEntry(zos, "_rels/.rels", rootRelsXml());
            writeEntry(zos, "xl/workbook.xml", workbookXml());
            writeEntry(zos, "xl/_rels/workbook.xml.rels", workbookRelsXml());
            writeEntry(zos, "xl/styles.xml", stylesXml());
            writeEntry(zos, "xl/worksheets/sheet1.xml", sheetXml(list, filterSummary));
        }
    }

    public static void exportToCsv(File file, List<Invoice> list, String filterSummary) throws IOException {
        try (FileOutputStream fos = new FileOutputStream(file)) {
            // Ghi trực tiếp 3 byte BOM UTF-8 để Excel trên Windows nhận đúng font tiếng Việt
            fos.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});
            try (PrintWriter writer = new PrintWriter(new OutputStreamWriter(fos, StandardCharsets.UTF_8))) {
                writer.println(escapeCsv(HOTEL_NAME));
                writer.println(escapeCsv(HOTEL_INFO));
                writer.println(escapeCsv(REPORT_TITLE));
                writer.println(escapeCsv(filterSummary));
                writer.println();
                writer.println(String.join(",", HEADERS));

                BigDecimal sumRoom = BigDecimal.ZERO;
                BigDecimal sumSvc = BigDecimal.ZERO;
                BigDecimal sumPen = BigDecimal.ZERO;
                BigDecimal sumDisc = BigDecimal.ZERO;
                BigDecimal sumTotal = BigDecimal.ZERO;
                BigDecimal sumPaid = BigDecimal.ZERO;
                BigDecimal sumRem = BigDecimal.ZERO;

                for (Invoice inv : list) {
                    BigDecimal rFee = safeAmount(inv.roomFee);
                    BigDecimal sFee = safeAmount(inv.serviceFee);
                    BigDecimal pFee = safeAmount(inv.penaltyFee);
                    BigDecimal dFee = safeAmount(inv.discountFee);
                    BigDecimal total = safeAmount(inv.total);
                    BigDecimal paid = safeAmount(inv.paidAmount);
                    BigDecimal rem = safeAmount(inv.remainingAmount);

                    sumRoom = sumRoom.add(rFee);
                    sumSvc = sumSvc.add(sFee);
                    sumPen = sumPen.add(pFee);
                    sumDisc = sumDisc.add(dFee);
                    sumTotal = sumTotal.add(total);
                    sumPaid = sumPaid.add(paid);
                    sumRem = sumRem.add(rem);

                    String phone = safePhone(inv);
                    String csvPhone = phone.isEmpty() ? "" : "=\"" + phone.replace("\"", "\"\"") + "\"";

                    writer.println(String.join(",",
                            escapeCsv(safeCustomerName(inv)),
                            csvPhone,
                            escapeCsv(safeRoomNumber(inv)),
                            rFee.toPlainString(),
                            sFee.toPlainString(),
                            pFee.toPlainString(),
                            dFee.toPlainString(),
                            total.toPlainString(),
                            paid.toPlainString(),
                            rem.toPlainString(),
                            escapeCsv(inv.paymentStatusLabel()),
                            escapeCsv(safeStaffName(inv)),
                            escapeCsv(formatDateCell(inv.createdAt != null && !inv.createdAt.isBlank() ? inv.createdAt : inv.issuedDate)),
                            escapeCsv(formatDateCell(inv.modifiedAt))
                    ));
                }

                writer.println(String.join(",",
                        "Tổng cộng",
                        list.size() + " hóa đơn",
                        "",
                        sumRoom.toPlainString(),
                        sumSvc.toPlainString(),
                        sumPen.toPlainString(),
                        sumDisc.toPlainString(),
                        sumTotal.toPlainString(),
                        sumPaid.toPlainString(),
                        sumRem.toPlainString(),
                        "", "", "", ""
                ));
            }
        }
    }

    private static void writeEntry(ZipOutputStream zos, String name, String content) throws IOException {
        zos.putNextEntry(new ZipEntry(name));
        zos.write(content.getBytes(StandardCharsets.UTF_8));
        zos.closeEntry();
    }

    private static String contentTypesXml() {
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                  <Default Extension="xml" ContentType="application/xml"/>
                  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
                  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
                  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
                </Types>
                """;
    }

    private static String rootRelsXml() {
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
                </Relationships>
                """;
    }

    private static String workbookXml() {
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
                          xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                  <sheets>
                    <sheet name="Báo cáo hóa đơn" sheetId="1" r:id="rId1"/>
                  </sheets>
                </workbook>
                """;
    }

    private static String workbookRelsXml() {
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
                  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
                </Relationships>
                """;
    }

    private static String stylesXml() {
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
                  <numFmts count="1">
                    <numFmt numFmtId="164" formatCode="#,##0 &quot;₫&quot;"/>
                  </numFmts>
                  <fonts count="8">
                    <font><sz val="10"/><color rgb="FF0F172A"/><name val="Segoe UI"/></font>
                    <font><b/><sz val="14"/><color rgb="FFE11D48"/><name val="Segoe UI"/></font>
                    <font><sz val="9.5"/><color rgb="FF64748B"/><name val="Segoe UI"/></font>
                    <font><b/><sz val="14"/><color rgb="FF0F172A"/><name val="Segoe UI"/></font>
                    <font><i/><sz val="9.5"/><color rgb="FF64748B"/><name val="Segoe UI"/></font>
                    <font><b/><sz val="10.5"/><color rgb="FFFFFFFF"/><name val="Segoe UI"/></font>
                    <font><b/><sz val="10"/><color rgb="FF0F172A"/><name val="Segoe UI"/></font>
                    <font><b/><sz val="10.5"/><color rgb="FFE11D48"/><name val="Segoe UI"/></font>
                  </fonts>
                  <fills count="6">
                    <fill><patternFill patternType="none"/></fill>
                    <fill><patternFill patternType="gray125"/></fill>
                    <fill><patternFill patternType="solid"><fgColor rgb="FFFFFFFF"/></patternFill></fill>
                    <fill><patternFill patternType="solid"><fgColor rgb="FFFFF7ED"/></patternFill></fill>
                    <fill><patternFill patternType="solid"><fgColor rgb="FFE11D48"/></patternFill></fill>
                    <fill><patternFill patternType="solid"><fgColor rgb="FFFFEDD5"/></patternFill></fill>
                  </fills>
                  <borders count="4">
                    <border><left/><right/><top/><bottom/><diagonal/></border>
                    <border>
                      <left style="thin"><color rgb="FFBE123C"/></left>
                      <right style="thin"><color rgb="FFBE123C"/></right>
                      <top style="thin"><color rgb="FFBE123C"/></top>
                      <bottom style="thin"><color rgb="FFBE123C"/></bottom>
                    </border>
                    <border>
                      <left style="thin"><color rgb="FFE2E8F0"/></left>
                      <right style="thin"><color rgb="FFE2E8F0"/></right>
                      <top style="thin"><color rgb="FFF1F5F9"/></top>
                      <bottom style="thin"><color rgb="FFE2E8F0"/></bottom>
                    </border>
                    <border>
                      <left style="thin"><color rgb="FFFED7AA"/></left>
                      <right style="thin"><color rgb="FFFED7AA"/></right>
                      <top style="medium"><color rgb="FFE11D48"/></top>
                      <bottom style="thin"><color rgb="FFE11D48"/></bottom>
                    </border>
                  </borders>
                  <cellStyleXfs count="1">
                    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
                  </cellStyleXfs>
                  <cellXfs count="18">
                    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
                    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1" applyAlignment="1">
                      <alignment horizontal="center" vertical="center"/>
                    </xf>
                    <xf numFmtId="0" fontId="2" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1" applyAlignment="1">
                      <alignment horizontal="center" vertical="center"/>
                    </xf>
                    <xf numFmtId="0" fontId="3" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1" applyAlignment="1">
                      <alignment horizontal="center" vertical="center"/>
                    </xf>
                    <xf numFmtId="0" fontId="4" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1" applyAlignment="1">
                      <alignment horizontal="center" vertical="center"/>
                    </xf>
                    <xf numFmtId="0" fontId="5" fillId="4" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1">
                      <alignment horizontal="center" vertical="center" wrapText="1"/>
                    </xf>
                    <xf numFmtId="0" fontId="0" fillId="2" borderId="2" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1">
                      <alignment horizontal="left" vertical="center"/>
                    </xf>
                    <xf numFmtId="0" fontId="0" fillId="2" borderId="2" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1">
                      <alignment horizontal="center" vertical="center"/>
                    </xf>
                    <xf numFmtId="164" fontId="0" fillId="2" borderId="2" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1">
                      <alignment horizontal="right" vertical="center"/>
                    </xf>
                    <xf numFmtId="0" fontId="0" fillId="3" borderId="2" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1">
                      <alignment horizontal="left" vertical="center"/>
                    </xf>
                    <xf numFmtId="0" fontId="0" fillId="3" borderId="2" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1">
                      <alignment horizontal="center" vertical="center"/>
                    </xf>
                    <xf numFmtId="164" fontId="0" fillId="3" borderId="2" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1">
                      <alignment horizontal="right" vertical="center"/>
                    </xf>
                    <xf numFmtId="0" fontId="6" fillId="5" borderId="3" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1">
                      <alignment horizontal="left" vertical="center"/>
                    </xf>
                    <xf numFmtId="164" fontId="6" fillId="5" borderId="3" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1">
                      <alignment horizontal="right" vertical="center"/>
                    </xf>
                    <xf numFmtId="164" fontId="7" fillId="5" borderId="3" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1">
                      <alignment horizontal="right" vertical="center"/>
                    </xf>
                    <xf numFmtId="0" fontId="6" fillId="5" borderId="3" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1">
                      <alignment horizontal="center" vertical="center"/>
                    </xf>
                    <xf numFmtId="164" fontId="6" fillId="2" borderId="2" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1">
                      <alignment horizontal="right" vertical="center"/>
                    </xf>
                    <xf numFmtId="164" fontId="6" fillId="3" borderId="2" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1">
                      <alignment horizontal="right" vertical="center"/>
                    </xf>
                  </cellXfs>
                </styleSheet>
                """;
    }

    private static String sheetXml(List<Invoice> list, String filterSummary) {
        StringBuilder sb = new StringBuilder(8192);
        String lastCol = colLetter(HEADERS.length - 1);

        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n");
        sb.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">\n");
        sb.append("  <cols>\n");
        for (int i = 0; i < COL_WIDTHS.length; i++) {
            sb.append("    <col min=\"").append(i + 1).append("\" max=\"").append(i + 1)
              .append("\" width=\"").append(COL_WIDTHS[i]).append("\" customWidth=\"1\"/>\n");
        }
        sb.append("  </cols>\n");
        sb.append("  <sheetData>\n");

        // Row 1..4: Tiêu đề khách sạn & tiêu đề báo cáo
        sb.append("    <row r=\"1\" ht=\"26\" customHeight=\"1\">\n");
        appendTextCell(sb, "A1", 1, HOTEL_NAME);
        appendEmptyBannerCells(sb, 1, 1);
        sb.append("    </row>\n");

        sb.append("    <row r=\"2\" ht=\"18\" customHeight=\"1\">\n");
        appendTextCell(sb, "A2", 2, HOTEL_INFO);
        appendEmptyBannerCells(sb, 2, 2);
        sb.append("    </row>\n");

        sb.append("    <row r=\"3\" ht=\"26\" customHeight=\"1\">\n");
        appendTextCell(sb, "A3", 3, REPORT_TITLE);
        appendEmptyBannerCells(sb, 3, 3);
        sb.append("    </row>\n");

        sb.append("    <row r=\"4\" ht=\"18\" customHeight=\"1\">\n");
        appendTextCell(sb, "A4", 4, filterSummary);
        appendEmptyBannerCells(sb, 4, 4);
        sb.append("    </row>\n");

        // Row 5: Khoảng trắng tách khối
        sb.append("    <row r=\"5\" ht=\"10\" customHeight=\"1\"/>\n");

        // Row 6: Header bảng đỏ chữ trắng
        sb.append("    <row r=\"6\" ht=\"28\" customHeight=\"1\">\n");
        for (int c = 0; c < HEADERS.length; c++) {
            appendTextCell(sb, colLetter(c) + "6", 5, HEADERS[c]);
        }
        sb.append("    </row>\n");

        // Data rows (Row 7..)
        int startRow = 7;
        BigDecimal sumRoom = BigDecimal.ZERO;
        BigDecimal sumSvc = BigDecimal.ZERO;
        BigDecimal sumPen = BigDecimal.ZERO;
        BigDecimal sumDisc = BigDecimal.ZERO;
        BigDecimal sumTotal = BigDecimal.ZERO;
        BigDecimal sumPaid = BigDecimal.ZERO;
        BigDecimal sumRem = BigDecimal.ZERO;

        for (int i = 0; i < list.size(); i++) {
            Invoice inv = list.get(i);
            int rowIdx = startRow + i;
            boolean isOdd = (i % 2 == 1);

            int textLeftStyle = isOdd ? 9 : 6;
            int textCenterStyle = isOdd ? 10 : 7;
            int moneyStyle = isOdd ? 11 : 8;
            int moneyBoldStyle = isOdd ? 17 : 16;

            BigDecimal rFee = safeAmount(inv.roomFee);
            BigDecimal sFee = safeAmount(inv.serviceFee);
            BigDecimal pFee = safeAmount(inv.penaltyFee);
            BigDecimal dFee = safeAmount(inv.discountFee);
            BigDecimal total = safeAmount(inv.total);
            BigDecimal paid = safeAmount(inv.paidAmount);
            BigDecimal rem = safeAmount(inv.remainingAmount);

            sumRoom = sumRoom.add(rFee);
            sumSvc = sumSvc.add(sFee);
            sumPen = sumPen.add(pFee);
            sumDisc = sumDisc.add(dFee);
            sumTotal = sumTotal.add(total);
            sumPaid = sumPaid.add(paid);
            sumRem = sumRem.add(rem);

            sb.append("    <row r=\"").append(rowIdx).append("\" ht=\"21\" customHeight=\"1\">\n");
            appendTextCell(sb, "A" + rowIdx, textLeftStyle, safeCustomerName(inv));
            appendTextCell(sb, "B" + rowIdx, textCenterStyle, safePhone(inv));
            appendTextCell(sb, "C" + rowIdx, textCenterStyle, safeRoomNumber(inv));
            appendNumCell(sb, "D" + rowIdx, moneyStyle, rFee);
            appendNumCell(sb, "E" + rowIdx, moneyStyle, sFee);
            appendNumCell(sb, "F" + rowIdx, moneyStyle, pFee);
            appendNumCell(sb, "G" + rowIdx, moneyStyle, dFee);
            appendNumCell(sb, "H" + rowIdx, moneyBoldStyle, total);
            appendNumCell(sb, "I" + rowIdx, moneyStyle, paid);
            appendNumCell(sb, "J" + rowIdx, moneyStyle, rem);
            appendTextCell(sb, "K" + rowIdx, textCenterStyle, inv.paymentStatusLabel());
            appendTextCell(sb, "L" + rowIdx, textLeftStyle, safeStaffName(inv));
            appendTextCell(sb, "M" + rowIdx, textCenterStyle,
                    formatDateCell(inv.createdAt != null && !inv.createdAt.isBlank() ? inv.createdAt : inv.issuedDate));
            appendTextCell(sb, "N" + rowIdx, textCenterStyle, formatDateCell(inv.modifiedAt));
            sb.append("    </row>\n");
        }

        // Summary Row (Tổng cộng)
        int endRow = startRow + list.size() - 1;
        int totalRow = startRow + list.size();
        sb.append("    <row r=\"").append(totalRow).append("\" ht=\"24\" customHeight=\"1\">\n");
        appendTextCell(sb, "A" + totalRow, 12, "Tổng cộng");
        appendTextCell(sb, "B" + totalRow, 12, list.size() + " hóa đơn");
        appendTextCell(sb, "C" + totalRow, 15, "");
        appendFormulaNumCell(sb, "D" + totalRow, 13, "SUM(D" + startRow + ":D" + endRow + ")", sumRoom);
        appendFormulaNumCell(sb, "E" + totalRow, 13, "SUM(E" + startRow + ":E" + endRow + ")", sumSvc);
        appendFormulaNumCell(sb, "F" + totalRow, 13, "SUM(F" + startRow + ":F" + endRow + ")", sumPen);
        appendFormulaNumCell(sb, "G" + totalRow, 13, "SUM(G" + startRow + ":G" + endRow + ")", sumDisc);
        appendFormulaNumCell(sb, "H" + totalRow, 14, "SUM(H" + startRow + ":H" + endRow + ")", sumTotal);
        appendFormulaNumCell(sb, "I" + totalRow, 14, "SUM(I" + startRow + ":I" + endRow + ")", sumPaid);
        appendFormulaNumCell(sb, "J" + totalRow, 14, "SUM(J" + startRow + ":J" + endRow + ")", sumRem);
        appendTextCell(sb, "K" + totalRow, 15, "");
        appendTextCell(sb, "L" + totalRow, 15, "");
        appendTextCell(sb, "M" + totalRow, 15, "");
        appendTextCell(sb, "N" + totalRow, 15, "");
        sb.append("    </row>\n");

        sb.append("  </sheetData>\n");
        sb.append("  <mergeCells count=\"4\">\n");
        sb.append("    <mergeCell ref=\"A1:").append(lastCol).append("1\"/>\n");
        sb.append("    <mergeCell ref=\"A2:").append(lastCol).append("2\"/>\n");
        sb.append("    <mergeCell ref=\"A3:").append(lastCol).append("3\"/>\n");
        sb.append("    <mergeCell ref=\"A4:").append(lastCol).append("4\"/>\n");
        sb.append("  </mergeCells>\n");
        sb.append("</worksheet>");
        return sb.toString();
    }

    private static void appendEmptyBannerCells(StringBuilder sb, int row, int styleId) {
        for (int c = 1; c < HEADERS.length; c++) {
            sb.append("      <c r=\"").append(colLetter(c)).append(row).append("\" s=\"").append(styleId).append("\"/>\n");
        }
    }

    private static void appendTextCell(StringBuilder sb, String ref, int styleId, String value) {
        sb.append("      <c r=\"").append(ref).append("\" t=\"inlineStr\" s=\"").append(styleId)
          .append("\"><is><t>").append(xmlEscape(value)).append("</t></is></c>\n");
    }

    private static void appendNumCell(StringBuilder sb, String ref, int styleId, BigDecimal value) {
        sb.append("      <c r=\"").append(ref).append("\" s=\"").append(styleId)
          .append("\"><v>").append(safeAmount(value).toPlainString()).append("</v></c>\n");
    }

    private static void appendFormulaNumCell(StringBuilder sb, String ref, int styleId, String formula, BigDecimal cachedValue) {
        sb.append("      <c r=\"").append(ref).append("\" s=\"").append(styleId)
          .append("\"><f>").append(formula).append("</f><v>")
          .append(safeAmount(cachedValue).toPlainString()).append("</v></c>\n");
    }

    private static String colLetter(int index) {
        StringBuilder res = new StringBuilder();
        int n = index;
        while (n >= 0) {
            res.insert(0, (char) ('A' + (n % 26)));
            n = (n / 26) - 1;
        }
        return res.toString();
    }

    private static String xmlEscape(String val) {
        if (val == null) return "";
        StringBuilder out = new StringBuilder(val.length());
        for (int i = 0; i < val.length(); i++) {
            char ch = val.charAt(i);
            if (ch < 0x20 && ch != '\t' && ch != '\n' && ch != '\r') {
                continue;
            }
            switch (ch) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '"' -> out.append("&quot;");
                case '\'' -> out.append("&apos;");
                default -> out.append(ch);
            }
        }
        return out.toString();
    }

    private static String escapeCsv(String val) {
        if (val == null) return "";
        if (val.contains(",") || val.contains("\"") || val.contains("\n")) {
            return "\"" + val.replace("\"", "\"\"") + "\"";
        }
        return val;
    }

    private static BigDecimal safeAmount(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    private static String safeCustomerName(Invoice inv) {
        return inv != null && inv.customer != null && inv.customer.fullName != null && !inv.customer.fullName.isBlank()
                ? inv.customer.fullName.trim()
                : "Khách vãng lai";
    }

    private static String safePhone(Invoice inv) {
        return inv != null && inv.customer != null && inv.customer.phone != null
                ? inv.customer.phone.trim()
                : "";
    }

    private static String safeRoomNumber(Invoice inv) {
        if (inv == null || inv.room == null || inv.room.number == null || inv.room.number.isBlank()) {
            return "";
        }
        String num = inv.room.number.trim();
        return num.startsWith("P") || num.startsWith("p") ? num : "P" + num;
    }

    private static String safeStaffName(Invoice inv) {
        return inv != null && inv.staffName != null && !inv.staffName.isBlank()
                ? inv.staffName.trim()
                : "";
    }

    private static String formatDateCell(String raw) {
        if (raw == null || raw.isBlank()) return "—";
        String clean = raw.trim();
        try {
            if (clean.contains("T")) {
                LocalDateTime dt = LocalDateTime.parse(clean.length() > 19 ? clean.substring(0, 19) : clean);
                return dt.format(EXPORT_TIME_FMT);
            }
            if (clean.matches("\\d{4}-\\d{2}-\\d{2}")) {
                return LocalDate.parse(clean).format(DATE_VN_FMT);
            }
        } catch (Exception ignored) {
        }
        return clean;
    }
}

