package vn.bluemoon.householdmember.service;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vn.bluemoon.household.repository.HouseholdRepository;
import vn.bluemoon.resident.repository.ResidentRepository;
import vn.bluemoon.householdmember.dto.MemberDto.*;
import vn.bluemoon.householdmember.entity.*;
import vn.bluemoon.householdmember.repository.HouseholdMemberRepository;
@Service
public class HouseholdMemberService {
    private final HouseholdMemberRepository repo;
    private final HouseholdRepository households;
    private final ResidentRepository residents;
    public HouseholdMemberService(HouseholdMemberRepository repo,HouseholdRepository households,ResidentRepository residents) {
        this.repo=repo; this.households=households; this.residents=residents;
    }
    private ResponseStatusException error(HttpStatus status,String text) { return new ResponseStatusException(status,text); }
    private View view(HouseholdMember m) { return new View(m.id,m.household.getId(),m.household.getCode(),m.resident.getId(),m.resident.getFullName(),m.relation); }
    private HouseholdMember get(Long id) { return repo.findById(id).orElseThrow(() -> error(HttpStatus.NOT_FOUND,"Không tìm thấy thành viên")); }
    @Transactional(readOnly=true) public List<View> list(Long householdId,String keyword) {
        if (!households.existsById(householdId)) throw error(HttpStatus.NOT_FOUND,"Không tìm thấy hộ gia đình");
        String q=keyword.toLowerCase(Locale.ROOT).trim();
        return repo.findByHousehold_IdOrderByIdAsc(householdId).stream().map(this::view)
            .filter(m -> m.residentName().toLowerCase(Locale.ROOT).contains(q)).toList();
    }
    @Transactional public View create(Create data) {
        var household=households.findById(data.householdId()).orElseThrow(() -> error(HttpStatus.NOT_FOUND,"Không tìm thấy hộ gia đình"));
        var resident=residents.findById(data.residentId()).orElseThrow(() -> error(HttpStatus.NOT_FOUND,"Không tìm thấy cư dân"));
        if (repo.existsByResident_Id(data.residentId())) throw error(HttpStatus.CONFLICT,"Cư dân đã thuộc một hộ gia đình");
        boolean hasHead=repo.existsByHousehold_IdAndRelation(data.householdId(),Relation.CHU_HO);
        if (hasHead && data.relation()==Relation.CHU_HO) throw error(HttpStatus.CONFLICT,"Hộ gia đình đã có chủ hộ");
        if (!hasHead && data.relation()!=Relation.CHU_HO) throw error(HttpStatus.BAD_REQUEST,"Cần thêm chủ hộ trước");
        HouseholdMember m=new HouseholdMember(); m.household=household; m.resident=resident; m.relation=data.relation();
        return view(repo.saveAndFlush(m));
    }
    @Transactional public View update(Long id,Update data) {
        HouseholdMember m=get(id);
        if (m.relation==Relation.CHU_HO || data.relation()==Relation.CHU_HO) throw error(HttpStatus.BAD_REQUEST,"Thay đổi chủ hộ cần nghiệp vụ riêng");
        m.relation=data.relation(); return view(repo.save(m));
    }
    @Transactional public void delete(Long id) {
        HouseholdMember m=get(id);
        if (m.relation==Relation.CHU_HO) throw error(HttpStatus.BAD_REQUEST,"Không thể xóa chủ hộ bằng chức năng này");
        repo.delete(m);
    }
    @Transactional(readOnly=true) public List<Option> householdOptions() { return households.findAll().stream().map(h -> new Option(h.id,h.code)).toList(); }
    @Transactional(readOnly=true) public List<Option> residentOptions() { return residents.findAll().stream().filter(r -> !repo.existsByResident_Id(r.id)).map(r -> new Option(r.id,r.fullName)).toList(); }
}
