package vn.bluemoon.householdmember.repository;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.bluemoon.householdmember.entity.*;
public interface HouseholdMemberRepository extends JpaRepository<HouseholdMember,Long> {
    List<HouseholdMember> findByHousehold_IdOrderByIdAsc(Long householdId);
    boolean existsByResident_Id(Long residentId);
    boolean existsByHousehold_IdAndRelation(Long householdId, Relation relation);
}
