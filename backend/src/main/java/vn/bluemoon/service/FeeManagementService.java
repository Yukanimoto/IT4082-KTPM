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
    public List<Map<String,Object>> voluntaryContributions(){return repo.voluntaryContributions();}
    public List<Map<String,Object>> voluntaryContributionTotals(){return repo.voluntaryContributionTotals();}
    public List<Map<String,Object>> contributionMembers(long householdId){return repo.paymentMembersForHousehold(householdId);}
    @Transactional public void addVoluntaryContribution(Map<String,Object> r){
        long type=positiveId(r,"feeTypeId"), household=positiveId(r,"householdId");
        Map<String,Object> fee=repo.feeType(type);
        if(!"VOLUNTARY".equals(fee.get("category"))) throw new BusinessException("Chỉ ghi nhận khoản phí tự nguyện tại đây.");
        BigDecimal amount=decimal(r,"amount");
        if(!validAmount(amount)) throw new BusinessException("Số tiền đóng từ 0,01 đến 9.999.999.999,99 đ, tối đa 2 chữ số thập phân.");
        if(text(r,"residentId").isBlank()) throw new BusinessException("Vui lòng chọn người đóng trong hộ gia đình.");
        long resident=positiveId(r,"residentId");
        String note=text(r,"note"); if(note.length()>255) throw new BusinessException("Ghi chú tối đa 255 ký tự.");
        repo.addVoluntaryContribution(type,household,resident,amount,note);
    }
    @Transactional public Map<String,Object> saveType(Long id,Map<String,Object> r){
        String code=text(r,"feeCode").toUpperCase(); String name=text(r,"feeName"); String cat=text(r,"category").toUpperCase();
        if(code.isBlank()||code.length()>30||name.isBlank()||name.length()>100||!List.of("MANDATORY","VOLUNTARY").contains(cat)) throw new BusinessException("Thông tin loại phí không hợp lệ.");
        boolean voluntary=cat.equals("VOLUNTARY");
        String unit=voluntary?"tuy_tam":text(r,"unit");
        String period=voluntary?null:"MONTH";
        boolean variable=voluntary||unit.equals("hoa_don");
        BigDecimal price=variable?BigDecimal.ZERO:decimal(r,"unitPrice");
        if(!variable && !List.of("m2","ho","xe","xe_may","o_to").contains(unit)) throw new BusinessException("Đơn vị tính chưa được hỗ trợ.");
        if(!variable && !validAmount(price)) throw new BusinessException("Đơn giá từ 0,01 đến 9.999.999.999,99 đ, tối đa 2 chữ số thập phân.");
        if(id!=null && !cat.equals(repo.feeType(id).get("category")) && repo.feeTypeUsage(id)>0) throw new BusinessException("Không thể đổi danh mục của loại phí đã sử dụng.");
        if(repo.feeCodeCount(code,id)>0) throw new BusinessException("Mã loại phí đã tồn tại.");
        String description=text(r,"description");
        if(id==null) id=repo.insertFeeType(code,name,cat,price,unit,period,description);
        else repo.updateFeeType(id,code,name,cat,price,unit,period,description);
        return repo.feeType(id);
    }
    public void deleteType(long id){repo.feeType(id); if(repo.feeTypeUsage(id)>0) throw new BusinessException("Không thể xóa loại phí đã được sử dụng."); repo.deleteFeeType(id);}
    public List<Map<String,Object>> campaigns(){return repo.campaigns();}
    public List<Map<String,Object>> mandatoryCampaigns(){return repo.mandatoryCampaigns();}
    public List<Map<String,Object>> activeHouseholdChoices(Long campaignId){return repo.activeHouseholdChoices(campaignId);}
    @Transactional public void createManualReceivable(Map<String,Object> r){
        long campaignId=positiveId(r,"campaignId"), householdId=positiveId(r,"householdId");
        repo.lockCampaign(campaignId);
        Map<String,Object> campaign=repo.campaign(campaignId);
        if(!"OPEN".equals(campaign.get("status"))||!"MANDATORY".equals(campaign.get("category"))) throw new BusinessException("Chỉ tạo khoản thu cho đợt bắt buộc đang mở.");
        if(repo.feeRecordCount(campaignId,householdId)>0) throw new BusinessException("Hộ này đã có khoản thu trong đợt đã chọn.");
        String unit=text(campaign,"unit");
        BigDecimal amount;
        if("hoa_don".equals(unit)) {
            amount=decimal(r,"amountDue");
            if(!validAmount(amount)) throw new BusinessException("Số tiền hóa đơn không hợp lệ.");
        } else {
            if(text(r,"quantity").isBlank()) throw new BusinessException("Vui lòng nhập số đơn vị tính phí.");
            amount=calculateDue(unit,decimal(campaign,"unitPrice"),decimal(r,"quantity"));
        }
        repo.insertManualRecord(campaignId,householdId,amount);
    }
    private BigDecimal calculateDue(String unit,BigDecimal price,BigDecimal quantity){
        if(!validAmount(price)) throw new BusinessException("Đợt thu chưa có đơn giá hợp lệ.");
        if(!List.of("m2","ho","xe","xe_may","o_to").contains(unit)) throw new BusinessException("Đơn vị tính không hợp lệ.");
        if(!validAmount(quantity)) throw new BusinessException("Số đơn vị phải lớn hơn 0 và có tối đa 2 chữ số thập phân.");
        if(!"m2".equals(unit) && quantity.stripTrailingZeros().scale()>0) throw new BusinessException("Số đơn vị tính theo hộ hoặc xe phải là số nguyên.");
        BigDecimal due=price.multiply(quantity).setScale(2,RoundingMode.HALF_UP);
        if(!validAmount(due)) throw new BusinessException("Số tiền phải thu từ 0,01 đến 9.999.999.999,99 đ.");
        return due;
    }
    @Transactional public Map<String,Object> saveCampaign(Long id,Map<String,Object> r){
        long type=positiveId(r,"feeTypeId"); int month=decimal(r,"billingMonth").intValue(), year=decimal(r,"billingYear").intValue();
        repo.lockType(type);
        Map<String,Object> feeType=repo.feeType(type); String name=text(r,"campaignName");
        if(id==null && !"MANDATORY".equals(feeType.get("category"))) throw new BusinessException("Hãy ghi nhận quỹ tự nguyện tại trang Đóng góp tự nguyện.");
        if(name.isBlank()) name=String.valueOf(feeType.get("fee_name"))+String.format(" - %02d/%d",month,year);
        if(month<1||month>12||year<2000) throw new BusinessException("Thông tin đợt thu không hợp lệ.");
        if(repo.campaignPeriodCount(type,month,year,id)>0) throw new BusinessException("Loại phí đã có đợt thu trong kỳ này.");
        Date due;
        try { due=Date.valueOf(LocalDate.parse(text(r,"dueDate"))); }
        catch (RuntimeException ex) { throw new BusinessException("Hạn nộp không hợp lệ."); }
        Map<String,Object> old=null;
        if(id==null){
            id=repo.insertCampaign(name,type,month,year,due);
            if(!Boolean.FALSE.equals(r.get("autoGenerate"))) generate(id,feeType);
        }
        else {repo.lockCampaign(id); old=repo.campaign(id); if("CLOSED".equals(old.get("status"))) throw new BusinessException("Đợt thu đã đóng, không thể sửa."); if(((Number)old.get("fee_type_id")).longValue()!=type) throw new BusinessException("Không thể đổi loại phí của đợt thu đã tạo.");
            if(repo.recordCount(id)>0 && (((Number)old.get("billing_month")).intValue()!=month || ((Number)old.get("billing_year")).intValue()!=year)) throw new BusinessException("Đợt thu đã có công nợ: chỉ được sửa tên và hạn nộp, không được đổi kỳ.");
            repo.updateCampaign(id,name,type,month,year,due);}
        return repo.campaign(id);
    }
    private void generate(long campaign,Map<String,Object> ft){
        String unit=String.valueOf(ft.get("unit"));
        if("hoa_don".equals(unit)) return; // The supplier bills each household separately.
        BigDecimal price=(BigDecimal)ft.get("unit_price");
        if(!validAmount(price)) throw new BusinessException("Hãy cập nhật đơn giá trước khi tạo đợt thu.");
        for(Map<String,Object> h:repo.activeHouseholds(campaign)){
            BigDecimal factor=switch(unit){
                case "m2" -> decimal(h,"area");
                case "xe" -> decimal(h,"vehicleCount");
                case "xe_may" -> decimal(h,"motorbikeCount");
                case "o_to" -> decimal(h,"carCount");
                case "ho" -> BigDecimal.ONE;
                default -> throw new BusinessException("Không hỗ trợ tính công nợ cho đơn vị: "+unit);
            };
            if(factor.signum()==0) continue;
            repo.insertManualRecord(campaign,((Number)h.get("id")).longValue(),calculateDue(unit,price,factor));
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
        if("PAID".equals(rec.get("status"))) throw new BusinessException("Công nợ đã thanh toán đủ.");
        if(r.containsKey("householdId") && positiveId(r,"householdId")!=((Number)rec.get("household_id")).longValue()) throw new BusinessException("Công nợ không thuộc hộ được chọn.");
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
    private String text(Map<String,Object> m,String k){return m.get(k)==null?"":m.get(k).toString().trim();}
    private BigDecimal decimal(Map<String,Object> m,String key){
        try { return new BigDecimal(text(m,key)); }
        catch(NumberFormatException e){throw new BusinessException("Thiếu hoặc sai trường "+key+".");}
    }
    private long positiveId(Map<String,Object> m,String key){
        try {
            long id=decimal(m,key).longValueExact();
            if(id>0) return id;
        } catch(ArithmeticException e){throw new BusinessException("Mã "+key+" phải là số nguyên hợp lệ.");}
        throw new BusinessException("Mã "+key+" phải lớn hơn 0.");
    }
    private boolean validAmount(BigDecimal amount){
        return amount.signum()>0 && amount.scale()<=2 && amount.compareTo(new BigDecimal("9999999999.99"))<=0;
    }
}