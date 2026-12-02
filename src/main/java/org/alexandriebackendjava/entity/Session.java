package org.alexandriebackendjava.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "sessions")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Session {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Column(name = "refresh_token", nullable = false, length = 512)
    private String refreshToken;

    @Column(name = "expire_token", nullable = false)
    private Long expireToken;

    @Column(name = "last_refresh_timestamp", nullable = false)
    private Long lastRefreshTimestamp;

    @Column(name = "active", nullable = false)
    private Integer active;

    @Column(name = "ip_adress", length = 100)
    private String ipAddr;

    @Column(name = "user_agent", columnDefinition = "TEXT")
    private String userAgent;

    @Column(name = "location", length = 255)
    private String location;

    @Column(name = "type", length = 64)
    private String type;

    @Column(name = "login_timestamp", nullable = false)
    private Long loginTimestamp;

    @Column(name = "logout_timestamp", nullable = false)
    private Long logoutTimestamp;
}