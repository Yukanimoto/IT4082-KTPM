package vn.bluemoon.service;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;

final class PaymentExcel {
    private PaymentExcel() { }

    static void addSheet(Workbook workbook,List<Map<String,Object>> payments) {
        Sheet sheet=workbook.createSheet("Giao dich");
        String[] headers={"Mã GD","Mã hộ","Căn hộ","Chủ hộ","Người nộp/chuyển tiền","Khoản thu","Đợt thu","Kỳ thu","Số tiền","Phương thức","Ngày giờ","Người ghi nhận","Ghi chú"};
        CellStyle headerStyle=workbook.createCellStyle();
        headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        Font font=workbook.createFont(); font.setBold(true); font.setColor(IndexedColors.WHITE.getIndex()); headerStyle.setFont(font);
        CellStyle moneyStyle=workbook.createCellStyle();
        moneyStyle.setDataFormat(workbook.createDataFormat().getFormat("#,##0.00"));
        Row header=sheet.createRow(0);
        for(int i=0;i<headers.length;i++) { Cell cell=header.createCell(i); cell.setCellValue(headers[i]); cell.setCellStyle(headerStyle); }
        BigDecimal total=BigDecimal.ZERO;
        int rowIndex=1;
        for(Map<String,Object> payment:payments) {
            Row row=sheet.createRow(rowIndex++);
            String payer=Objects.toString(payment.get("payerName"),"").trim();
            String method=Objects.toString(payment.get("paymentMethod"),"");
            String[] values={Objects.toString(payment.get("paymentId"),""),Objects.toString(payment.get("householdCode"),""),
                    Objects.toString(payment.get("apartmentCode"),""),Objects.toString(payment.get("ownerName"),""),
                    payer.isEmpty()?"Chưa ghi nhận":payer,Objects.toString(payment.get("feeName"),""),Objects.toString(payment.get("campaignName"),""),
                    Objects.toString(payment.get("billingMonth"),"")+"/"+Objects.toString(payment.get("billingYear"),""),"",
                    "CASH".equals(method)?"Tiền mặt":"BANK_TRANSFER".equals(method)?"Chuyển khoản":method,
                    Objects.toString(payment.get("paymentDate"),""),Objects.toString(payment.get("createdByUsername"),""),Objects.toString(payment.get("note"),"")};
            for(int i=0;i<values.length;i++) row.createCell(i).setCellValue(values[i]);
            BigDecimal amount=new BigDecimal(Objects.toString(payment.get("paymentAmount"),"0"));
            row.getCell(8).setCellValue(amount.doubleValue()); row.getCell(8).setCellStyle(moneyStyle);
            total=total.add(amount);
        }
        Row footer=sheet.createRow(rowIndex);
        footer.createCell(0).setCellValue("TỔNG"); footer.getCell(0).setCellStyle(headerStyle);
        footer.createCell(8).setCellValue(total.doubleValue()); footer.getCell(8).setCellStyle(moneyStyle);
        sheet.createFreezePane(0,1);
        sheet.setAutoFilter(new CellRangeAddress(0,Math.max(0,rowIndex-1),0,headers.length-1));
        for(int i=0;i<headers.length;i++) { sheet.autoSizeColumn(i); sheet.setColumnWidth(i,Math.min(60*256,Math.max(14*256,sheet.getColumnWidth(i)+512))); }
    }
}