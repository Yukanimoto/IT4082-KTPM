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
@Transactional(readOnly = true, isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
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
        LocalDate today=today();
        PageRequest request=PageRequest.from(params);
        Map<String,Object> summary=completeSummary(fees.summary(f,today));
        PageResult page=fees.fees(f,today,request,params.get("groupKey"),((Number)summary.get("recordCount")).longValue());
        List<Map<String,Object>> details=page.content();
        details.forEach(this::decorate);
        Map<String,Object> result=new LinkedHashMap<>();
        result.put("summary",summary);
        result.put("details",details);
        result.put("groups",sqlGroups(f,today));
        result.put("pagination",page.pagination());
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
        return detail(id,Map.of());
    }
    public Map<String,Object> detail(long id, Map<String,String> params) {
        Map<String,Object> result=decorate(fees.fee(id));
        PageResult history=fees.payments(null,null,id,null,null,null,"ALL",null,PageRequest.from(params));
        result.put("payments",history.content());
        result.put("paymentPagination",history.pagination());
        return result;
    }
    public Map<String,Object> dashboard() {
        FeeFilter filter=FeeFilter.from(Map.of());
        LocalDate today=today();
        Map<String,Object> result=new LinkedHashMap<>();
        result.put("summary",completeSummary(fees.summary(filter,today)));
        result.put("groups",sqlGroups(filter,today));
        result.put("apartments",reports.getApartmentStats());
        result.put("residents",reports.getResidentStats());
        result.put("recentPayments",FeeRepository.normalize(reports.getRecentPayments(5)));
        result.put("recentCampaigns",fees.recentCampaigns(5));
        return result;
    }
    public Map<String,Object> options() { return fees.options(); }

    private Map<String,Object> completeSummary(Map<String,Object> row) {
        BigDecimal due=money(row.get("totalDue")), paid=money(row.get("totalPaid"));
        row.put("mandatoryRemaining",due.subtract(paid));
        row.put("completionRate",rate(paid,due));
        return row;
    }
    private List<Map<String,Object>> sqlGroups(FeeFilter f,LocalDate today) {
        var groups=fees.groups(f,today);
        groups.forEach(this::completeSummary);
        return groups;
    }

}
