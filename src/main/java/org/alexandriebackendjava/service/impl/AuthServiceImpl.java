package org.alexandriebackendjava.service.impl;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.alexandriebackendjava.service.SnowFlake;

import org.alexandriebackendjava.dto.LoginResponse;
import org.alexandriebackendjava.dto.UserDto;
import org.alexandriebackendjava.entity.Session;
import org.alexandriebackendjava.entity.User;
import org.alexandriebackendjava.mapper.UserMapper;
import org.alexandriebackendjava.repository.SessionRepository;
import org.alexandriebackendjava.repository.UserRepository;
import org.alexandriebackendjava.service.AuthService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Date;
import java.util.HexFormat;

import static java.lang.IO.print;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final long THIRTY_DAYS_MILLIS = 30L * 24L * 60L * 60L * 1000L;

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final SessionRepository sessionRepository;
    private final SnowFlake snowFlake;

    @Override
    public LoginResponse login(String username, String password, String ip, String userAgent) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("no such username has been found"));

        if (user.getPassword() == null) {
            throw new IllegalStateException("please login with OIDC provider");
        }

        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new IllegalArgumentException("invalid credentials");
        }

        UserDto safeUser = UserMapper.mapToUserDto(user);
        safeUser.setPassword(null);

        boolean totpForced = Boolean.TRUE.equals(safeUser.getTotpForced());
        boolean totpEnabled = Boolean.TRUE.equals(safeUser.getTotpEnabled());

        if (totpEnabled || totpForced) {
            String preAuthToken;
            try {
                preAuthToken = signPreAuthToken(user.getId());
            } catch (Exception ex) {
                throw new IllegalStateException("failed to generate pre-authentication token", ex);
            }

            return LoginResponse.builder()
                    .user(safeUser)
                    .session(null)
                    .token(preAuthToken)
                    .build();
        }

        long nowMillis = System.currentTimeMillis();

        Session session = Session.builder()
                .id(snowFlake.generate()) // adjust to match your SnowFlake method name if different
                .userId(user.getId())
                .refreshToken(signRefreshToken())
                .expireToken(nowMillis + THIRTY_DAYS_MILLIS)
                .lastRefreshTimestamp(nowMillis)
                .active(1)
                .ipAddr(ip)
                .userAgent(userAgent)
                .location(null) // TODO: wire IP geolocation lookup when ported
                .type("login")
                .loginTimestamp(nowMillis)
                .logoutTimestamp(0L)
                .build();

        Session savedSession;
        try {
            savedSession = sessionRepository.save(session);
        } catch (Exception ex) {
            throw new IllegalStateException("failed to create session", ex);
        }

        return LoginResponse.builder()
                .user(safeUser)
                .session(savedSession)
                .token(null)
                .build();
    }

    @Override
    public String signAccessToken(UserDto user, Long accessTokenExpiry) {
        if (user == null || user.getId() == null) {
            throw new IllegalArgumentException("user and user id are required");
        }

        String secret = System.getenv("JWT_SECRET");
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("JWT_SECRET environment variable is not set");
        }

        long expirySeconds = accessTokenExpiry != null ? accessTokenExpiry : 1800L;
        Instant now = Instant.now();
        Instant exp = now.plusSeconds(expirySeconds);

        try {
            SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
            return Jwts.builder()
                    .subject(Long.toString(user.getId()))
                    .issuer("alexandrie")
                    .issuedAt(Date.from(now))
                    .expiration(Date.from(exp))
                    .claim("role", user.getRole() != null ? Integer.toString(user.getRole()) : "0")
                    .signWith(key, Jwts.SIG.HS256)
                    .compact();
        } catch (Exception ex) {
            throw new IllegalStateException("signaccesstoken: failed to sign token", ex);
        }
    }

    @Override
    public String signRefreshToken() {
        byte[] randBytes = new byte[45];
        SECURE_RANDOM.nextBytes(randBytes);
        return HexFormat.of().formatHex(randBytes);
    }

    @Override
    public String signPreAuthToken(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("user id is required");
        }

        String secret = System.getenv("JWT_SECRET");
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("JWT_SECRET environment variable is not set");
        }

        Instant now = Instant.now();
        Instant exp = now.plusSeconds(180L); // 3 minutes

        // pre-auth used when 2fa is enabled
        try {
            SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
            return Jwts.builder()
                    .subject(Long.toString(userId))
                    .issuer("alexandrie")
                    .issuedAt(Date.from(now))
                    .expiration(Date.from(exp))
                    .claim("pre_auth", true)
                    .signWith(key, Jwts.SIG.HS256)
                    .compact();
        } catch (Exception ex) {
            throw new IllegalStateException("failed to sign pre-auth token", ex);
        }
    }
}