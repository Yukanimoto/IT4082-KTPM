package vn.bluemoon.service;

import org.springframework.stereotype.Service;
import vn.bluemoon.repository.ReportRepository;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import vn.bluemoon.exception.BusinessException;
import vn.bluemoon.exception.ResourceNotFoundException;

@SuppressWarnings({"rawtypes", "unchecked"})
@Service
@org.springframework.transaction.annotation.Transactional(readOnly=true,
    isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
public class ReportService {

    private final ReportRepository reportRepository;

    public ReportService(ReportRepository reportRepository) {
        this.reportRepository = reportRepository;
    }

    public Map searchAll(String type, String keyword, String status) {
        return searchAll(type,keyword,status,new PageRequest(0,25));
    }
    public Map searchAll(String type, String keyword, String status,PageRequest page) {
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
        Map<String,Object> result = new LinkedHashMap<>();
        Map<String,Object> counts=new LinkedHashMap<>();

        if ("ALL".equals(searchType) || "APARTMENT".equals(searchType)) {
            PageResult rows=reportRepository.searchApartments(keyword,status,page,null);
            result.put("apartments",rows.content()); counts.put("apartments",rows.pagination());
        }
        if ("ALL".equals(searchType) || "HOUSEHOLD".equals(searchType)) {
            PageResult rows=reportRepository.searchHouseholds(keyword,status,page,null);
            result.put("households",rows.content()); counts.put("households",rows.pagination());
        }
        if ("ALL".equals(searchType) || "RESIDENT".equals(searchType)) {
            PageResult rows=reportRepository.searchResidents(keyword,status,page,null);
            result.put("residents",rows.content()); counts.put("residents",rows.pagination());
        }
        if ("ALL".equals(searchType) || "FEE".equals(searchType)) {
            PageResult rows=reportRepository.searchFeeRecords(keyword,status,page,null);
            result.put("feeRecords",rows.content()); counts.put("feeRecords",rows.pagination());
        }
        long total=counts.values().stream().mapToLong(v->((Number)((Map)v).get("totalElements")).longValue()).sum();
        long pages=counts.values().stream().mapToLong(v->((Number)((Map)v).get("totalPages")).longValue()).max().orElse(0);
        var metadata=new LinkedHashMap<String,Object>(page.metadata(total)); metadata.put("totalPages",pages);
        metadata.put("categories",counts); result.put("pagination",metadata);
        return result;
    }

    public Object detail(String type, long id) {
        if (id <= 0) throw new BusinessException("Mã bản ghi không hợp lệ.");
        String validated = FeeFilter.option(type, "", Set.of("APARTMENT", "HOUSEHOLD", "RESIDENT", "FEE"));
        PageRequest page=new PageRequest(0,1);
        PageResult rows=switch(validated) {
            case "APARTMENT" -> reportRepository.searchApartments("","ALL",page,id);
            case "HOUSEHOLD" -> reportRepository.searchHouseholds("","ALL",page,id);
            case "RESIDENT" -> reportRepository.searchResidents("","ALL",page,id);
            default -> reportRepository.searchFeeRecords("","ALL",page,id);
        };
        if(rows.content().isEmpty()) throw new ResourceNotFoundException("Bản ghi không còn tồn tại.");
        return rows.content().get(0);
    }

}
