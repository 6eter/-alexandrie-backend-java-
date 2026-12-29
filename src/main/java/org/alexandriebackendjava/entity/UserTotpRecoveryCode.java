package org.alexandriebackendjava.entity;


import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "user_totp_recovery_codes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserTotpRecoveryCode {

    @Id
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "code", nullable = false, length = 255)
    private String code; // BCrypt hash

    @Column(name = "used", nullable = false)
    private boolean used;

    @Column(name = "created_timestamp", nullable = false)
    private long createdTimestamp;
}