package vn.bluemoon.service;

import org.springframework.stereotype.Service;
import vn.bluemoon.repository.ReportRepository;
import vn.bluemoon.repository.FeeRepository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import vn.bluemoon.exception.BusinessException;
import vn.bluemoon.exception.ResourceNotFoundException;

@SuppressWarnings({"rawtypes", "unchecked"})
@Service
public class ReportService {

    private final ReportRepository reportRepository;

    public ReportService(ReportRepository reportRepository) {
        this.reportRepository = reportRepository;
    }

    public Map searchAll(String type, String keyword, String status) {
        String searchType = FeeFilter.option(type, "ALL", Set.of("ALL", "APARTMENT", "HOUSEHOLD", "RESIDENT", "FEE"));
        keyword = keyword == null ? "" : keyword.trim();
        if (keyword.length() > 100) throw new BusinessException("Từ khóa tối đa 100 ký tự.");
        Set<String> allowed = switch (searchType) {
            case "APARTMENT" -> Set.of("ALL", "OCCUPIED", "VACANT", "MAINTENANCE");
            case "HOUSEHOLD" -> Set.of("ALL", "ACTIVE", "MOVED_OUT");
            case "RESIDENT" -> Set.of("ALL", "THUONG_TRU", "TAM_TRU", "TAM_VANG");
            case "FEE" -> Set.of("ALL", "UNPAID", "PARTIAL", "PAID");
            default -> Set.of("ALL");
        };
        status = FeeFilter.option(status, "ALL", allowed);
        Map result = new LinkedHashMap();

        if ("ALL".equals(searchType) || "APARTMENT".equals(searchType)) {
            result.put("apartments", reportRepository.searchApartments(keyword, status));
        }
        if ("ALL".equals(searchType) || "HOUSEHOLD".equals(searchType)) {
            result.put("households", reportRepository.searchHouseholds(keyword, status));
        }
        if ("ALL".equals(searchType) || "RESIDENT".equals(searchType)) {
            result.put("residents", reportRepository.searchResidents(keyword, status));
        }
        if ("ALL".equals(searchType) || "FEE".equals(searchType)) {
            result.put("feeRecords", reportRepository.searchFeeRecords(keyword, status));
        }
        result.replaceAll((key,value) -> FeeRepository.normalize((List)value));
        return result;
    }

    public Object detail(String type, long id) {
        if (id <= 0) throw new BusinessException("Mã bản ghi không hợp lệ.");
        String validated = FeeFilter.option(type, "", Set.of("APARTMENT", "HOUSEHOLD", "RESIDENT", "FEE"));
        Map data = searchAll(validated, "", "ALL");
        List rows = (List) data.values().iterator().next();
        for (Object item : rows) {
            if (((Number)((Map)item).get("id")).longValue() == id) return item;
        }
        throw new ResourceNotFoundException("Bản ghi không còn tồn tại.");
    }

}
