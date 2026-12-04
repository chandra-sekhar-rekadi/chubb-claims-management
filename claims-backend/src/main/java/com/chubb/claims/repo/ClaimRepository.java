package com.chubb.claims.repo;

import com.chubb.claims.domain.Claim;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClaimRepository extends JpaRepository<Claim, String> {

    /** claimdetails joined to the user's policies, newest first. */
    @Query("select c from Claim c where c.policyNumber in "
         + "(select p.policyNumber from Policy p where p.userId = :userId) order by c.createdOn desc")
    List<Claim> findAllForUser(@Param("userId") Long userId);
}
