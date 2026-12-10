package vn.bluemoon.building.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface BuildingRepository extends JpaRepository<vn.bluemoon.building.entity.Building, Long> {
    boolean existsByNameIgnoreCase(String name);
    boolean existsByCodeIgnoreCase(String code);
    Optional<vn.bluemoon.building.entity.Building> findByCode(String code);
}