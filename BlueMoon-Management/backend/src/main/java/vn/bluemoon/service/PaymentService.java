package vn.bluemoon.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.bluemoon.repository.FeeRepository;
import vn.bluemoon.exception.BusinessException;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.*;

@Service
public class PaymentService {
    public record PaymentRequest(Long feeRecordId, BigDecimal amount, LocalDate paymentDate,
                                 String paymentMethod, String payerName, String note) { }
    private final JdbcTemplate jdbc;
    private final FeeRepository fees;
    public PaymentService(JdbcTemplate jdbc, FeeRepository fees) { this.jdbc=jdbc; this.fees=fees; }

    @Transactional
    public Map<String,Object> record(PaymentRequest p, String username) {
        if(p.feeRecordId()==null || p.feeRecordId()<=0 || p.amount()==null || p.paymentDate()==null)
            throw new BusinessException("Cần nhập khoản phải thu, số tiền và ngày thanh toán.");
        if(p.amount().signum()<=0 || p.amount().scale()>2 || p.amount().compareTo(new BigDecimal("9999999999.99"))>0)
            throw new BusinessException("Số tiền phải lớn hơn 0, tối đa 2 chữ số thập phân và không quá 9.999.999.999,99 đồng.");
        if(p.paymentDate().isAfter(FeeService.today()) || p.paymentDate().getYear()<1900)
            throw new BusinessException("Ngày thanh toán không hợp lệ hoặc ở tương lai.");
        String method=FeeFilter.option(p.paymentMethod(),"CASH",Set.of("CASH","BANK_TRANSFER"));
        String payer=text(p.payerName(),100), note=text(p.note(),255);
        // Both writes participate in this transaction. The lock rechecks the latest outstanding amount.
        fees.lockFee(p.feeRecordId());
        Map<String,Object> fee=fees.fee(p.feeRecordId());
        BigDecimal due=FeeService.money(fee.get("amountDue")), paid=FeeService.money(fee.get("amountPaid"));
        boolean openContribution="VOLUNTARY".equals(fee.get("category")) && due.signum()==0;
        if(!openContribution && due.compareTo(paid)<=0) throw new BusinessException("Khoản thu đã được thanh toán đầy đủ.");
        if(!openContribution && p.amount().compareTo(due.subtract(paid))>0)
            throw new BusinessException("Số tiền thanh toán vượt quá số tiền còn thiếu.");
        BigDecimal newPaid=paid.add(p.amount());
        if(newPaid.compareTo(new BigDecimal("9999999999.99"))>0)
            throw new BusinessException("Tổng tiền đã đóng vượt giới hạn lưu trữ của khoản thu.");
        String status=openContribution || newPaid.compareTo(due)>=0 ? "PAID" : "PARTIAL";
        Long collector=jdbc.queryForObject("SELECT id FROM users WHERE username=? AND is_active=TRUE",Long.class,username);
        GeneratedKeyHolder key=new GeneratedKeyHolder();
        jdbc.update(c->{
            var stmt=c.prepareStatement("INSERT INTO payments (fee_record_id,amount,payment_date,payment_method,payer_name,note,created_by) VALUES (?,?,?,?,?,?,?)",new String[]{"id"});
            stmt.setLong(1,p.feeRecordId()); stmt.setBigDecimal(2,p.amount());
            stmt.setTimestamp(3,Timestamp.valueOf(p.paymentDate().atStartOfDay())); stmt.setString(4,method);
            stmt.setString(5,payer); stmt.setString(6,note); stmt.setObject(7,collector); return stmt;
        },key);
        int changed=jdbc.update("UPDATE fee_records SET amount_paid=?,status=? WHERE id=?",newPaid,status,p.feeRecordId());
        if(changed!=1) throw new IllegalStateException("Không thể cập nhật khoản phải thu.");
        return fees.payment(Objects.requireNonNull(key.getKey()).longValue());
    }
    private static String text(String s,int max) {
        if(s==null) return null;
        String t=s.trim(); if(t.length()>max) throw new BusinessException("Nội dung vượt quá " + max + " ký tự."); return t;
    }
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public PageResult history(Map<String,String> p) {
        LocalDate from=FeeFilter.date(p.get("fromDate")),to=FeeFilter.date(p.get("toDate"));
        FeeFilter.checkRange(from,to);
        if(to!=null && to.getYear()>9998) throw new BusinessException("Năm kết thúc không hợp lệ.");
        return fees.payments(FeeFilter.id(p.get("householdId")), FeeFilter.id(p.get("campaignId")),
                FeeFilter.id(p.get("feeRecordId")),FeeFilter.id(p.get("paymentId")),from,to,
                FeeFilter.option(p.get("paymentMethod"),"ALL",Set.of("ALL","CASH","BANK_TRANSFER")),
                FeeFilter.id(p.get("feeTypeId")),PageRequest.from(p));
    }
    public Map<String,Object> detail(long id) { return fees.payment(id); }
}
