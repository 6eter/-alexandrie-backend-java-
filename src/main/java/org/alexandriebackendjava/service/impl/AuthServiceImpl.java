package org.alexandriebackendjava.service.impl;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.alexandriebackendjava.dto.RefreshSessionResult;
import org.alexandriebackendjava.dto.TotpSetupResult;
import org.alexandriebackendjava.entity.UserTotpRecoveryCode;
import org.alexandriebackendjava.repository.UserTotpRecoveryCodeRepository;
import org.alexandriebackendjava.service.SnowFlake;

import org.alexandriebackendjava.dto.LoginResponse;
import org.alexandriebackendjava.dto.UserDto;
import org.alexandriebackendjava.entity.Session;
import org.alexandriebackendjava.entity.User;
import org.alexandriebackendjava.mapper.UserMapper;
import org.alexandriebackendjava.repository.SessionRepository;
import org.alexandriebackendjava.repository.UserRepository;
import org.alexandriebackendjava.service.AuthService;
import org.springframework.boot.jpa.autoconfigure.EntityManagerFactoryBuilderCustomizer;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import security.TotpValidator;

import javax.crypto.SecretKey;
import javax.swing.*;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.TimeUnit;

import static java.lang.IO.print;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final long THIRTY_DAYS_MILLIS = 30L * 24L * 60L * 60L * 1000L;

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final SessionRepository sessionRepository;
    private final UserTotpRecoveryCodeRepository userTotpRecoveryCodeRepository ;


    private final SnowFlake snowFlake;
    private static final String BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final String ISSUER = "Alexandrie";

    public List<String> enableTotp(Long userId, String secret, String code){

        if (!TotpValidator.validate(code, secret)){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "invalid verification") ;
        }
        List<String> plainCodes = generateBackupCodes() ;
        long now = System.currentTimeMillis() ;
        List<UserTotpRecoveryCode> entities = new ArrayList<>(plainCodes.size()) ;

        for (String plainCode : plainCodes){
            String hash = passwordEncoder.encode(plainCode);
            entities.add(UserTotpRecoveryCode.builder()
                    .id(snowFlake.generate())
                    .userId(userId)
                    .code(hash)
                    .used(false)
                    .createdTimestamp(now)
                    .build()) ;
        }

        System.out.println("here1");
        userTotpRecoveryCodeRepository.saveAll(entities) ;
        System.out.println("here2");

        int updated = userRepository.updateTotp(userId, secret, true) ;
        if (updated == 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "user not found");
        } else {
        System.out.println("here3");

        }
        System.out.println("here4");
        return plainCodes ;
    }

    private List<String> generateBackupCodes() {
        SecureRandom random = new SecureRandom();
        List<String> codes = new ArrayList<>(8);
        for (int i = 0; i < 8; i++) {
            long value = 10_000_000L + random.nextLong(90_000_000L);
            codes.add(String.format(Locale.ROOT, "%08d", value));
        }
        return codes;
    }
    private static String encodeBase32NoPadding(byte[] data) {
        StringBuilder out = new StringBuilder((data.length * 8 + 4) / 5);
        int buffer = 0;
        int bitsLeft = 0;

        for (byte b : data) {
            buffer = (buffer << 8) | (b & 0xFF);
            bitsLeft += 8;
            while (bitsLeft >= 5) {
                int index = (buffer >> (bitsLeft - 5)) & 0x1F;
                out.append(BASE32_ALPHABET.charAt(index));
                bitsLeft -= 5;
            }
        }

        if (bitsLeft > 0) {
            int index = (buffer << (5 - bitsLeft)) & 0x1F;
            out.append(BASE32_ALPHABET.charAt(index));
        }

        return out.toString();
    }
    private static String urlEncodeQuery(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private static String urlEncodePathSegment(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8)
                .replace("+", "%20")
                .replace("%3A", ":");
    }

    public TotpSetupResult generateTotpSecret(Long userId){
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "user not found"));

        if (user == null || user.getUsername() == null || user.getUsername().isBlank()){
            throw new IllegalArgumentException("account name is required") ;
        }

        byte[] randomBytes = new byte[20] ;
        SECURE_RANDOM.nextBytes(randomBytes);

        String secret = encodeBase32NoPadding(randomBytes) ;
        String accountName = user.getUsername() ;
        String label = urlEncodePathSegment(ISSUER + ":" + accountName) ;

        String qrCodeUrl = "otpauth://totp/" + label
                + "?secret=" + urlEncodeQuery(secret)
                +"&issuer=" + urlEncodeQuery(ISSUER)
                + "&period=30"
                + "&algorithm=SHA1"
                + "&digits=6" ;

        return new TotpSetupResult(secret, qrCodeUrl) ;

    }

    private SecretKey getSigningKey() {
        String secret = System.getenv("JWT_SECRET");
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public Long verifyPreAuth(String preAuthToken) {
        if (preAuthToken == null || preAuthToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "pre_auth_token is required");
        }

        Claims claims;
        try {
            claims = Jwts.parser()
                    .verifyWith(getSigningKey())
                    .requireIssuer("alexandrie")
                    .build()
                    .parseSignedClaims(preAuthToken)
                    .getPayload();
        } catch (JwtException | IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "invalid or expired pre-authentication token");
        }

        Object preAuthFlag = claims.get("pre_auth");
        if (!Boolean.TRUE.equals(preAuthFlag)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "invalid token type");
        }

        String subject = claims.getSubject();
        if (subject == null || subject.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "invalid user ID");
        }

        try {
            long userId = Long.parseLong(subject);
            if (userId <= 0) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "invalid user ID");
            }
            return userId;
        } catch (NumberFormatException ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "invalid user ID");
        }
    }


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

    @Override
    public RefreshSessionResult refreshToken(String refToken) {
        Session session = sessionRepository.findByRefreshToken(refToken)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid refresh token")) ;

        Long expireToken = session.getExpireToken() ;
        if (expireToken == null || expireToken < System.currentTimeMillis()){
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid refresh token");
        }

        User user = userRepository.findById(session.getUserId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        session.setRefreshToken(signRefreshToken());
        session.setExpireToken(System.currentTimeMillis() + TimeUnit.DAYS.toMillis(30));
        session.setLastRefreshTimestamp(System.currentTimeMillis());

        sessionRepository.save(session) ;

        user.setPassword(null);

        return new RefreshSessionResult(user, session);
    }

    @Override
    @Transactional
    public void logout(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing refresh token");
        }

        Session session = sessionRepository.findByRefreshToken(refreshToken)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid refresh token"));

        long now = System.currentTimeMillis();
        if (session.getExpireToken() < now) {
            // Optional: clean up the expired row before rejecting, or let a scheduled cleanup handle it
            sessionRepository.deleteByIdAndUserId(session.getId(), session.getUserId());
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token expired");
        }

        sessionRepository.deleteByIdAndUserId(session.getId(), session.getUserId());
    }

    @Override
    public void logoutAllDevices(Long userId) {
        sessionRepository.deleteAllByUserId(userId);
    }
}