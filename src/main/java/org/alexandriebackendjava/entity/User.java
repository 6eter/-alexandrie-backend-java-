package org.alexandriebackendjava.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "users")
@Builder
public class User {

    @Id
    @Column(name = "id", columnDefinition = "BIGINT", nullable = false, updatable = false)
    private Long id;

    @Column(name = "username", length = 30, nullable = false, unique = true)
    private String username;

    @Column(name = "firstname")
    private String firstName;

    @Column(name = "lastname")
    private String lastName;

    @Column(name = "avatar")
    private String avatar;

    @Column(name = "email", unique = true)
    private String email;

    @JsonIgnore
    @Column(name = "password")
    private String password;

    @JsonIgnore
    @Column(name = "totp_secret")
    private String totpSecret;

    @Column(name = "role", nullable = false)
    private Integer role; // 1: user, 2: admin

    @Column(name = "type", nullable = false)
    private Integer type; // 0: Regular user, 1: Supervised account

    @Column(name = "totp_enabled", nullable = false)
    private Boolean totpEnabled;

    @Column(name = "totp_forced", nullable = false)
    private Boolean totpForced;

    @Column(name = "created_timestamp", columnDefinition = "BIGINT", nullable = false, updatable = false)
    private Long createdTimestamp;

    @Column(name = "updated_timestamp", columnDefinition = "BIGINT", nullable = false)
    private Long updatedTimestamp;
}