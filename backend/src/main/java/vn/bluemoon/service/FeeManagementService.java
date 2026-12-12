package vn.bluemoon.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.bluemoon.exception.BusinessException;
import vn.bluemoon.repository.FeeManagementRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.dao.EmptyResultDataAccessException;

@Service
public class FeeManagementService {
    private final FeeManagementRepository repo;
    public FeeManagementService(FeeManagementRepository repo) { this.repo=repo; }
    public List<Map<String,Object>> feeTypes(){return repo.feeTypes();}
    @Transactional public Map<String,Object> saveType(Long id,Map<String,Object> r){
        String code=text(r,"feeCode").toUpperCase(); String name=text(r,"feeName"); String cat=text(r,"category").toUpperCase();
        BigDecimal price=decimal(r,"unitPrice"); String unit=text(r,"unit"); String period=cat.equals("MANDATORY") ? text(r,"billingPeriod").toUpperCase() : null;
        if(code.isBlank()||name.isBlank()||price.signum()<0||(!cat.equals("MANDATORY")&&!cat.equals("VOLUNTARY")) || (cat.equals("MANDATORY") && !List.of("DAY","WEEK","MONTH","YEAR").contains(period))) throw new BusinessException("Thông tin loại phí không hợp lệ.");
        if (!List.of("m2","ho","xe","tuy_tam").contains(unit) || (cat.equals("MANDATORY") && unit.equals("tuy_tam"))) throw new BusinessException("Đơn vị tính chưa được hỗ trợ cho loại phí này.");
        if(repo.feeCodeCount(code,id)>0) throw new BusinessException("Mã loại phí đã tồn tại.");
        if(id==null) id=repo.insertFeeType(code,name,cat,price,unit,period,r.get("description")==null?null:r.get("description").toString()); else { repo.feeType(id); repo.updateFeeType(id,code,name,cat,price,unit,period,r.get("description")==null?null:r.get("description").toString()); }
        return repo.feeType(id);
    }
    public void deleteType(long id){repo.feeType(id); if(repo.feeTypeUsage(id)>0) throw new BusinessException("Không thể xóa loại phí đã được sử dụng."); repo.deleteFeeType(id);}
    public List<Map<String,Object>> campaigns(){return repo.campaigns();}
    @Transactional public Map<String,Object> saveCampaign(Long id,Map<String,Object> r){
        long type=number(r,"feeTypeId").longValue(); int month=number(r,"billingMonth").intValue(), year=number(r,"billingYear").intValue();
        Map<String,Object> feeType=repo.feeType(type); String name=text(r,"campaignName");
        if(name.isBlank()) name=generatedCampaignName(String.valueOf(feeType.get("fee_name")), String.valueOf(feeType.get("billing_period")), month, year);
        if(month<1||month>12||year<2000) throw new BusinessException("Thông tin đợt thu không hợp lệ.");
        if(repo.campaignPeriodCount(type,month,year,id)>0) throw new BusinessException("Loại phí đã có đợt thu trong kỳ này.");
        repo.lockType(type);
        if(repo.campaignPeriodCount(type,month,year,id)>0) throw new BusinessException("Loại phí đã có đợt thu trong kỳ này.");
        Date due;
        try { due=Date.valueOf(LocalDate.parse(text(r,"dueDate"))); }
        catch (RuntimeException ex) { throw new BusinessException("Hạn nộp không hợp lệ."); }
        Map<String,Object> old=null;
        if(id==null){id=repo.insertCampaign(name,type,month,year,due); generate(id,type);}
        else {repo.lockCampaign(id); old=repo.campaign(id); if("CLOSED".equals(old.get("status"))) throw new BusinessException("Đợt thu đã đóng, không thể sửa."); if(((Number)old.get("fee_type_id")).longValue()!=type) throw new BusinessException("Không thể đổi loại phí của đợt thu đã tạo.");
            if(repo.recordCount(id)>0 && (((Number)old.get("billing_month")).intValue()!=month || ((Number)old.get("billing_year")).intValue()!=year)) throw new BusinessException("Đợt thu đã có công nợ: chỉ được sửa tên và hạn nộp, không được đổi kỳ.");
            repo.updateCampaign(id,name,type,month,year,due);}
        return repo.campaign(id);
    }
    private String generatedCampaignName(String feeName, String period, int month, int year) {
        String label = "DAY".equals(period) ? "Ngày" : "WEEK".equals(period) ? "Tuần" : "YEAR".equals(period) ? "Năm" : "Tháng";
        return feeName + " - " + label + ("YEAR".equals(period) ? " " + year : String.format(" %02d/%d", month, year));
    }
    private void generate(long campaign,long type){
        Map<String,Object> ft=repo.feeType(type);
        String unit=String.valueOf(ft.get("unit"));
        if("VOLUNTARY".equals(ft.get("category")) && "tuy_tam".equals(unit)) throw new BusinessException("Khoản tự nguyện cần mức cam kết từng hộ; chưa hỗ trợ tự động sinh công nợ.");
        if(!List.of("m2","ho","xe").contains(unit)) throw new BusinessException("Không hỗ trợ tính công nợ cho đơn vị: "+unit);
        BigDecimal price=(BigDecimal)ft.get("unit_price");
        if(price.signum()<=0) throw new BusinessException("Phí bắt buộc phải có đơn giá lớn hơn 0 để lập công nợ.");
        for(Map<String,Object> h:repo.activeHouseholds()){
            BigDecimal factor="m2".equalsIgnoreCase(unit)?new BigDecimal(h.get("area").toString()):"xe".equals(unit)?new BigDecimal(h.get("vehicleCount").toString()):BigDecimal.ONE;
            if(factor.signum()==0) continue;
            repo.insertRecords(campaign,((Number)h.get("id")).longValue(),price.multiply(factor).setScale(2,RoundingMode.HALF_UP));
        }
    }
    @Transactional public void close(long id){repo.lockCampaign(id);Map<String,Object> c=repo.campaign(id);if("CLOSED".equals(c.get("status")))throw new BusinessException("Đợt thu đã đóng.");repo.closeCampaign(id);}
    public List<Map<String,Object>> receivables(String k,String s){return repo.householdReceivables(k,s==null?"ALL":s);}
    public Map<String,Object> paymentHistory(String keyword,String fromDate,String toDate,String method,Long campaignId,Long householdId,String apartmentCode){
        validateDateRange(fromDate,toDate);
        List<Map<String,Object>> rows=repo.paymentHistory(keyword,fromDate,toDate,method,campaignId,householdId,apartmentCode);
        Map<String,Object> result=new LinkedHashMap<>(); result.put("items",rows); result.put("summary",repo.paymentTotals(keyword,fromDate,toDate,method,campaignId,householdId,apartmentCode)); result.put("limit",1000); return result;
    }
    public List<Map<String,Object>> recordPayments(long recordId){ return repo.recordPayments(recordId); }
    public List<Map<String,Object>> paymentMembers(long recordId){ return repo.paymentMembers(recordId); }
    public byte[] exportPayments(String keyword,String fromDate,String toDate,String method,Long campaignId,Long householdId,String apartmentCode) {
        validateDateRange(fromDate,toDate);
        List<Map<String,Object>> rows=repo.exportPayments(keyword,fromDate,toDate,method,campaignId,householdId,apartmentCode);
        try (XSSFWorkbook workbook=new XSSFWorkbook(); ByteArrayOutputStream output=new ByteArrayOutputStream()) {
            PaymentExcel.addSheet(workbook,rows);
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException ex) { throw new BusinessException("Không thể tạo file Excel giao dịch."); }
    }
    private void validateDateRange(String fromDate,String toDate){
        try { LocalDate from=fromDate==null||fromDate.isBlank()?null:LocalDate.parse(fromDate); LocalDate to=toDate==null||toDate.isBlank()?null:LocalDate.parse(toDate); if(from!=null&&to!=null&&from.isAfter(to)) throw new BusinessException("Ngày bắt đầu không được lớn hơn ngày kết thúc."); }
        catch(DateTimeParseException ex){ throw new BusinessException("Ngày lọc không hợp lệ."); }
    }
    @Transactional public Map<String,Object> pay(long id,Map<String,Object> r,String username){
        Map<String,Object> rec=repo.record(id);
        // All payments are made by authenticated board administrators, never by an arbitrary client user ID.
        if(!"OPEN".equals(rec.get("campaignStatus")) || "PAID".equals(rec.get("status"))) throw new BusinessException("Công nợ đã thanh toán hoặc đợt thu đã đóng.");
        if(r.containsKey("householdId") && number(r,"householdId").longValue()!=((Number)rec.get("household_id")).longValue()) throw new BusinessException("Công nợ không thuộc hộ được chọn.");
        String method=text(r,"paymentMethod").isBlank()?"CASH":text(r,"paymentMethod");
        if(!List.of("CASH","BANK_TRANSFER").contains(method)) throw new BusinessException("Phương thức thanh toán không hợp lệ.");
        BigDecimal amount=decimal(r,"amount"),due=(BigDecimal)rec.get("amount_due"),paid=(BigDecimal)rec.get("amount_paid");
        if(amount.scale()>2||amount.signum()<=0||paid.add(amount).compareTo(due)>0) throw new BusinessException("Số tiền nộp phải lớn hơn 0 và không vượt quá công nợ.");
        String payer=text(r,"payerName");
        if(!text(r,"payerResidentId").isBlank()) {
            long residentId;
            try { residentId=new BigDecimal(text(r,"payerResidentId")).longValueExact(); if(residentId<=0) throw new ArithmeticException(); }
            catch (RuntimeException ex) { throw new BusinessException("Thành viên nộp tiền không hợp lệ."); }
            try { payer=repo.paymentMember(residentId,((Number)rec.get("household_id")).longValue()).get("full_name").toString(); }
            catch (EmptyResultDataAccessException ex) { throw new BusinessException("Người nộp tiền không thuộc hộ gia đình của công nợ này."); }
        }
        if(payer.isBlank()) throw new BusinessException("Vui lòng chọn thành viên hoặc nhập tên người thực tế nộp tiền.");
        if(payer.length()>100 || text(r,"note").length()>255) throw new BusinessException("Tên người nộp tối đa 100 ký tự, ghi chú tối đa 255 ký tự.");
        long actor;
        try { actor=repo.actor(username); } catch (org.springframework.dao.EmptyResultDataAccessException ex) { throw new BusinessException("Không tìm thấy tài khoản ghi nhận giao dịch."); }
        BigDecimal total=paid.add(amount);
        // Store a name snapshot so subsequent resident/owner changes do not rewrite payment history.
        long paymentId=repo.addPayment(id,amount,method,payer,text(r,"note"),actor);
        repo.updateRecord(id,total,total.compareTo(due)==0?"PAID":"PARTIAL");
        Map<String,Object> result=new LinkedHashMap<>(repo.record(id));
        result.put("payment",repo.payment(paymentId));
        result.put("amountPaidBefore",paid); result.put("paymentAmount",amount); result.put("amountPaidAfter",total); result.put("amountRemaining",due.subtract(total));
        return result;
    }
    private String text(Map<String,Object> m,String k){return m.get(k)==null?"":m.get(k).toString().trim();} private Number number(Map<String,Object>m,String k){try{return new BigDecimal(text(m,k));}catch(Exception e){throw new BusinessException("Thiếu hoặc sai trường "+k+".");}} private BigDecimal decimal(Map<String,Object>m,String k){return new BigDecimal(number(m,k).toString());}
}