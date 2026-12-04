package com.chubb.claims.repo;

import com.chubb.claims.domain.Policy;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PolicyRepository extends JpaRepository<Policy, String> {
    List<Policy> findByUserIdOrderByPolicyNumber(Long userId);
    Optional<Policy> findByPolicyNumberAndUserId(String policyNumber, Long userId);
}
