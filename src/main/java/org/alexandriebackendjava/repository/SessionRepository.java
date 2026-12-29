package org.alexandriebackendjava.repository;

import org.alexandriebackendjava.entity.Session;
import org.alexandriebackendjava.service.SnowFlake;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface SessionRepository extends JpaRepository<Session, Long> {

    List<Session> findByUserId(Long userId);

    Optional<Session> findByRefreshToken(String refreshToken);
    Optional<Session> findById(Long id);
    long deleteByExpireTokenLessThan(long currentTime);

    @Modifying
    @Transactional
    @Query("DELETE FROM Session s WHERE s.id = :sessionId AND s.userId = :userId")
    int deleteByIdAndUserId(@Param("sessionId") Long sessionId, @Param("userId") Long userId);

    @Modifying
    @Transactional
    @Query("DELETE FROM Session s WHERE s.userId = :userId")
    int deleteAllByUserId(@Param("userId") Long userId);

    @Modifying
    @Transactional
    @Query("DELETE FROM Session s WHERE s.expireToken < :nowMillis")
    int deleteExpiredSessions(@Param("nowMillis") Long nowMillis);
}