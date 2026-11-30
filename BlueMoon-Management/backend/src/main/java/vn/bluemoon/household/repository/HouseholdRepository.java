package vn.bluemoon.household.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.bluemoon.household.entity.Household;
public interface HouseholdRepository extends JpaRepository<Household,Long> {}
