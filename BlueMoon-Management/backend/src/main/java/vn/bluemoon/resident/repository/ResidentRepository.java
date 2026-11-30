package vn.bluemoon.resident.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.bluemoon.resident.entity.Resident;
public interface ResidentRepository extends JpaRepository<Resident,Long> {}
