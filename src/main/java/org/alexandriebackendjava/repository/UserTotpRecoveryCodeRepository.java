package org.alexandriebackendjava.repository;


import org.alexandriebackendjava.entity.UserTotpRecoveryCode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserTotpRecoveryCodeRepository extends JpaRepository<UserTotpRecoveryCode, Long> {
    List<UserTotpRecoveryCode> findByUserIdAndUsedFalse(Long userId);
}
