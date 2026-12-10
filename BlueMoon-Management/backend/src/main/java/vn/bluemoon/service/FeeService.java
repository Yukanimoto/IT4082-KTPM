package vn.bluemoon.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.bluemoon.repository.FeeRepository;
import vn.bluemoon.repository.ReportRepository;
import vn.bluemoon.exception.BusinessException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class FeeService {
    private final FeeRepository fees;
    private final ReportRepository reports;
    public FeeService(FeeRepository fees, ReportRepository reports) { this.fees=fees; this.reports=reports; }
    public static LocalDate today() { return LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")); }
    public static BigDecimal money(Object value) { return value == null ? BigDecimal.ZERO : new BigDecimal(value.toString()); }
    public static double rate(BigDecimal paid, BigDecimal due) {
        return due.signum() == 0 ? 0 : paid.multiply(BigDecimal.valueOf(100)).divide(due,1,RoundingMode.HALF_UP).doubleValue();
    }
    public Map<String,Object> decorate(Map<String,Object> row) {
        LocalDate due = LocalDate.parse(row.get("dueDate").toString());
        boolean overdue = "MANDATORY".equals(row.get("category")) && due.isBefore(today())
                && money(row.get("amountRemaining")).signum()>0;
        row.put("overdue",overdue);
        row.put("displayStatus",overdue ? "OVERDUE" : row.get("status"));
        return row;
    }
    public Map<String,Object> list(Map<String,String> params) {
        FeeFilter f=FeeFilter.from(params);
        List<Map<String,Object>> details=fees.fees(f,today());
        details.forEach(this::decorate);
        Map<String,Object> result=new LinkedHashMap<>();
        result.put("summary", summarize(details));
        result.put("details",details);
        result.put("groups",group(details,f.groupBy()));
        result.put("dateBasis","BILLING_PERIOD");
        return result;
    }
    public Map<String,Object> statistics(Map<String,String> params) {
        for (String required : List.of("fromDate", "toDate", "groupBy")) {
            if (params.get(required) == null || params.get(required).isBlank())
                throw new BusinessException("Cần chọn ngày bắt đầu, ngày kết thúc và tiêu chí thống kê.");
        }
        return list(params);
    }
    public Map<String,Object> detail(long id) {
        Map<String,Object> result=decorate(fees.fee(id));
        result.put("payments",fees.payments(null,null,id,null,null,null,"ALL"));
        return result;
    }
    public Map<String,Object> dashboard() {
        Map<String,Object> result=new LinkedHashMap<>(list(Map.of()));
        result.put("apartments",reports.getApartmentStats());
        result.put("residents",reports.getResidentStats());
        result.put("recentPayments",FeeRepository.normalize(reports.getRecentPayments(5)));
        result.put("recentCampaigns",fees.recentCampaigns(5));
        return result;
    }
    public Map<String,Object> options() { return fees.options(); }

    public Map<String,Object> summarize(List<Map<String,Object>> details) {
        BigDecimal due=BigDecimal.ZERO, paid=BigDecimal.ZERO, voluntary=BigDecimal.ZERO, target=BigDecimal.ZERO;
        long unpaid=0,partial=0,complete=0,overdue=0;
        for(Map<String,Object> row:details) {
            if("MANDATORY".equals(row.get("category"))) {
                due=due.add(money(row.get("amountDue"))); paid=paid.add(money(row.get("amountPaid")));
                if(Boolean.TRUE.equals(row.get("overdue"))) overdue++;
                switch(String.valueOf(row.get("status"))) {
                    case "PAID" -> complete++;
                    case "PARTIAL" -> partial++;
                    default -> unpaid++;
                }
            } else {
                voluntary=voluntary.add(money(row.get("amountPaid")));
                target=target.add(money(row.get("amountDue")));
            }
        }
        Map<String,Object> s=new LinkedHashMap<>();
        s.put("totalDue",due); s.put("totalPaid",paid); s.put("mandatoryRemaining",due.subtract(paid));
        s.put("completionRate",rate(paid,due)); s.put("voluntaryPaid",voluntary); s.put("voluntaryTarget",target);
        s.put("paidCount",complete); s.put("partialCount",partial); s.put("unpaidCount",unpaid); s.put("overdueCount",overdue);
        s.put("recordCount",details.size());
        return s;
    }
    private List<Map<String,Object>> group(List<Map<String,Object>> details, String groupBy) {
        Map<String,List<Map<String,Object>>> buckets=new LinkedHashMap<>();
        Map<String,String> labels=new LinkedHashMap<>();
        for(Map<String,Object> row:details) {
            String key=switch(groupBy) {
                case "TIME" -> String.format("%s-%02d",row.get("billingYear"),((Number)row.get("billingMonth")).intValue());
                case "STATUS" -> row.get("category")+" / "+row.get("displayStatus");
                default -> String.valueOf(row.get("feeTypeId"));
            };
            labels.put(key, groupBy.equals("FEE") ? String.valueOf(row.get("feeName")) : key);
            buckets.computeIfAbsent(key,k->new ArrayList<>()).add(row);
        }
        List<Map<String,Object>> result=new ArrayList<>();
        buckets.forEach((key,rows)-> {
            Map<String,Object> g=summarize(rows); g.put("key",key); g.put("label",labels.get(key)); result.add(g);
        });
        return result;
    }
}
