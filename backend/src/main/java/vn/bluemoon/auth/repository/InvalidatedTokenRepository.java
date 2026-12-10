package vn.bluemoon.auth.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.bluemoon.auth.entity.InvalidatedToken;

public interface InvalidatedTokenRepository extends JpaRepository<InvalidatedToken, String> {
}