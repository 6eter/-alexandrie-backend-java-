package org.alexandriebackendjava.repository;

import org.alexandriebackendjava.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
//    HasPassword(id types.Snowflake) (bool, error)
     boolean existsByEmail(String email);
     boolean existsByUsername(String username);
     Optional<User> findByUsername(String username);
     Optional<User> findById(Long id);
     List<User> findByRole(Integer role) ;

     @Modifying(clearAutomatically = true, flushAutomatically = true)
     @Query("UPDATE User u SET u.totpSecret = :secret, u.totpEnabled = :enabled WHERE u.id = :userId")
     int updateTotp(@Param("userId") Long userId, @Param("secret") String secret, @Param("enabled") boolean enabled);
}
