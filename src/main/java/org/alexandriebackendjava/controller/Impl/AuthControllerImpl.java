package org.alexandriebackendjava.controller.Impl;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.alexandriebackendjava.controller.AuthController;
import org.alexandriebackendjava.dto.*;
import org.alexandriebackendjava.entity.Session;
import org.alexandriebackendjava.entity.User;
import org.alexandriebackendjava.mapper.UserMapper;
import org.alexandriebackendjava.repository.SessionRepository;
import org.alexandriebackendjava.repository.UserRepository;
import org.alexandriebackendjava.service.AuthService;
import org.alexandriebackendjava.service.SessionService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.micrometer.metrics.autoconfigure.MetricsProperties;
import org.springframework.boot.micrometer.observation.autoconfigure.ObservationProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.parameters.P;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.WebUtils;
import security.Actor;
import security.CurrentActor;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequiredArgsConstructor
//@RequestMapping("/auth")
public class AuthControllerImpl implements AuthController {

//    private final UserRepository userRepository;
//    private final SessionRepository sessionRepository;




    @Value("${app.auth.access-token-expiry:30}")
    private Long accessTokenExpiry;

    @Value("${app.auth.refresh-token-expiry:60}")
    private Long refreshTokenExpiry;

//  if set true, browsers only transmit HttpOnly auth/refresh cookies over encrypted HTTPS connections.
    @Value("${app.cookie.secure:false}")
    private boolean cookieSecure;
    // its empty just for the sake of being in a local host, in production it's used to let HttpOnly cookies
    // like auth and refToken be shared across subdomains under urdomain.com when cookieDomain is non blank
    @Value("${app.cookie.domain:}")
    private String cookieDomain;


    private final SessionService sessionService;
    private final AuthService authService;

    @Override
    // GetSessions
// @Summary Get sessions of the logged-in user
// @Method GET
// @Router /api/auth/sessions [get]
// @Security Session validation
// @Success 200 {object} Success([]models.Session)
// @Failure 400 {object} Error
    public ResponseEntity<?> getSessions(HttpServletRequest request) {
        Actor actor = CurrentActor.get() ;
        if (actor == null ){
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        List<Session> sessions = sessionService.getSessionsByUserId(actor.userId()) ;
        if (sessions == null || sessions.isEmpty()){
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }

        return ResponseEntity.status(HttpStatus.OK).body(sessions);
    }

    @Override
//    @PostMapping("/refresh")
    public ResponseEntity<?> refreshSession(HttpServletRequest request) {
        Cookie cookie = WebUtils.getCookie(request, "RefreshToken");
        if (cookie == null){
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try{
            RefreshSessionResult refreshSessionResult = authService.refreshToken(cookie.getValue());
        System.out.println("refreshSessionResult: " + refreshSessionResult);

        String tokenString = authService.signAccessToken(UserMapper.mapToUserDto(refreshSessionResult.getUser()), accessTokenExpiry) ;

        Boolean secure = shouldUseSecureCookies() ;
        String domain = getCookieDomain() ;

        Duration accessMaxAge = Duration.ofSeconds(accessTokenExpiry != null ? accessTokenExpiry : 1800L) ;
        Duration refreshMaxAge = Duration.ofSeconds(refreshTokenExpiry != null ? refreshTokenExpiry : 604800L) ;

        Session session = refreshSessionResult.getSession();
        ResponseCookie authCookie = buildAuthCookie("Authorization", tokenString, "/", accessMaxAge) ;
        ResponseCookie refreshCookie = buildAuthCookie("RefreshToken", session.getRefreshToken(), "/api/auth", refreshMaxAge) ;

        HttpHeaders headers = new HttpHeaders() ;
        headers.add(HttpHeaders.SET_COOKIE, authCookie.toString()) ;
        headers.add(HttpHeaders.SET_COOKIE, refreshCookie.toString()) ;

        return ResponseEntity.status(HttpStatus.OK).headers(headers).body(refreshSessionResult.getUser()) ;



        } catch(ResponseStatusException ex){
            return ResponseEntity.status(ex.getStatusCode())
                    .body(Map.of("error", ex.getReason() != null ? ex.getReason() : "invalid refresh token")) ;
        }
    }

    @Override
    public ResponseEntity<?> deleteSession(String sessionId) {
        Actor actor = CurrentActor.get() ;
        // match the session and actor id first
        // we have the actor id

        // get session id
        Session session = sessionService.getSessionsByUserId(actor.userId()).get(0);
        if (session == null){
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "invalid session id") ;
        }

        if (actor == null){
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "invalid credentials") ;
        }
        sessionService.deleteSession(session.getId(), actor.userId());

        return null;
    }

    @Override
    @PostMapping("")
    public ResponseEntity<?> login(@RequestBody LoginRequest loginRequest, HttpServletRequest request) {
        String disabled = System.getenv("CONFIG_DISABLE_NATIVE_LOGIN");
        if ("true".equals(disabled)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "native login is disabled"));
        }

        if (loginRequest == null || loginRequest.getUsername() == null || loginRequest.getPassword() == null
                || loginRequest.getUsername().isBlank() || loginRequest.getPassword().isBlank()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "username and password are required"));
        }

        try {
            String ip = extractClientIp(request);
            String userAgent = request.getHeader("User-Agent");

            LoginResponse loginResponse = authService.login(
                    loginRequest.getUsername(),
                    loginRequest.getPassword(),
                    ip,
                    userAgent
            );

            if (loginResponse == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("error", "unauthorized"));
            }

            UserDto userDto = loginResponse.getUser();
            boolean totpForced = userDto != null && Boolean.TRUE.equals(userDto.getTotpForced());
            boolean totpEnabled = userDto != null && Boolean.TRUE.equals(userDto.getTotpEnabled());

            if (totpForced && !totpEnabled) {
                Map<String, Object> body = new LinkedHashMap<>();
                body.put("message", "2FA_TO_ENABLE");
                body.put("pre_auth_token", loginResponse.getToken());
                body.put("user_id", userDto.getId());
                return ResponseEntity.status(HttpStatus.ACCEPTED).body(body);
            }

            if (totpEnabled && loginResponse.getSession() == null) {
                Map<String, Object> body = new LinkedHashMap<>();
                body.put("message", "2FA_REQUIRED");
                body.put("pre_auth_token", loginResponse.getToken());
                body.put("user_id", userDto != null ? userDto.getId() : null);
                return ResponseEntity.status(HttpStatus.ACCEPTED).body(body);
            }

            String tokenString;
            try {
                tokenString = authService.signAccessToken(userDto, accessTokenExpiry);
            } catch (Exception ex) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body(Map.of("error", "auth-controller-impl failed to sign token",
                                "detail", ex.getMessage()));
            }
            Duration accessMaxAge = Duration.ofSeconds(accessTokenExpiry != null ? accessTokenExpiry : 1800L);
            Duration refreshMaxAge = Duration.ofSeconds(refreshTokenExpiry != null ? refreshTokenExpiry : 604800L);

            Session session = loginResponse.getSession();
            String refreshTokenValue = (session != null && session.getRefreshToken() != null)
                    ? session.getRefreshToken()
                    : "";

            ResponseCookie authCookie = buildAuthCookie("Authorization", tokenString, "/", accessMaxAge);
            ResponseCookie refreshCookie = buildAuthCookie("RefreshToken", refreshTokenValue, "/api/auth", refreshMaxAge);

            HttpHeaders headers = new HttpHeaders();
            headers.add(HttpHeaders.SET_COOKIE, authCookie.toString());
            headers.add(HttpHeaders.SET_COOKIE, refreshCookie.toString());

            return ResponseEntity.status(HttpStatus.OK)
                    .headers(headers)
                    .body(userDto);

        } catch (IllegalArgumentException ex) {
            String message = ex.getMessage() != null ? ex.getMessage() : "invalid credentials";
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", message));
        } catch (IllegalStateException ex) {
            String message = ex.getMessage() != null ? ex.getMessage() : "authentication error";
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", message));
        } catch (Exception ex) {
            String message = ex.getMessage() != null ? ex.getMessage() : "internal server error";
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", message));
        }
    }

    private ResponseCookie buildAuthCookie(String name, String value, String path, Duration maxAge){
        ResponseCookie.ResponseCookieBuilder builder = ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Lax")
                .path(path)
                .maxAge(maxAge);

        if (cookieDomain != null && !cookieDomain.isBlank()){
            builder.domain(cookieDomain);
        }

        return builder.build() ;
    }
    @Override
    public ResponseEntity<?> requestResetPassword(Object request) {
        return null;
    }

    @Override
    public ResponseEntity<?> resetPassword(Object request) {
        return null;
    }

    @Override
    // Logout
// @Summary Logout
// @Method POST
// @Router api/auth/logout [post]
// @Security Session validation
// @Success 200 {object} Success(string)
// @Failure 400 {object} Error
    public ResponseEntity<?> logout(HttpServletRequest request) {
        Cookie cookie = WebUtils.getCookie(request, "RefreshToken");
        String refToken = (cookie != null) ? cookie.getValue() : null;

        if (refToken == null || refToken.isBlank()) {
            // Decide whether logout clears cookies and succeeds idempotently,
            // or returns 401/400 depending on your Go endpoint's behavior.
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "refresh token missing"));
        }

        authService.logout(refToken) ;

        boolean secure = shouldUseSecureCookies() ;
        String domain = getCookieDomain() ;


        ResponseCookie authCookie = buildAuthCookie("Authorization", "/", domain, Duration.ZERO);
        ResponseCookie refreshCookie = buildAuthCookie("RefreshToken", "/", domain, Duration.ZERO) ;

        HttpHeaders headers = new HttpHeaders() ;

        headers.add(HttpHeaders.SET_COOKIE, authCookie.toString());
        headers.add(HttpHeaders.SET_COOKIE, refreshCookie.toString());

        return ResponseEntity.ok()
                .headers(headers)
                .body(Map.of("message", "Logged out successfully")) ;
    }

    @Override
    public ResponseEntity<?> logoutAllDevices(HttpServletRequest request) {
        Actor actor = CurrentActor.get() ;
        if (actor == null){
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "invalid credentials") ;
        }

        authService.logoutAllDevices(actor.userId());
        boolean secure = shouldUseSecureCookies() ;
        String domain = getCookieDomain() ;
        ResponseCookie authCookie = buildAuthCookie("Authorization", "/", domain, Duration.ZERO) ;
        ResponseCookie refreshCookie = buildAuthCookie("RefreshToken", "/", domain, Duration.ZERO) ;

        HttpHeaders headers = new HttpHeaders() ;

        headers.add(HttpHeaders.SET_COOKIE, authCookie.toString());
        headers.add(HttpHeaders.SET_COOKIE, refreshCookie.toString());
        return ResponseEntity
                .ok()
                .body(Map.of("message", "logged out of all devices successfully")) ;
    }

    @Override
    public ResponseEntity<?> verifyTOTP(Object request) {
        return null;
    }

    @Override
    public ResponseEntity<?> requestTOTPActivation(
            @RequestBody(required = false) TotpActivationRequest body,
            HttpServletRequest request
    ) {
        Long userId = resolveUserIdOrPreAuth(request, body != null ? body.getPreAuthToken() : null);
        if (userId == null){
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "unauthorized")) ;
        }
        TotpSetupResult totpSetupResult = authService.generateTotpSecret(userId) ;
        return ResponseEntity.status(HttpStatus.OK).body(totpSetupResult);
    }

    private Long extractAuthenticatedUserId(HttpServletRequest request) {
        // it basically returns the id of the previous authenticated request
        Object attr = request.getAttribute("userId");
        if (attr instanceof Long id) {
            return id;
        }
        if (attr instanceof String str && !str.isBlank()) {
            try {
                return Long.parseLong(str);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private Long resolveUserIdOrPreAuth(HttpServletRequest request, String preAuthToken) {
        Long sessionUserId = extractAuthenticatedUserId(request);
        if (sessionUserId != null) {
            return sessionUserId;
        }

        if (preAuthToken == null || preAuthToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "pre_auth_token is required");
        }

        return authService.verifyPreAuth(preAuthToken);
    }

    @Override
    public ResponseEntity<?> confirmTOTPActivation(
            @Valid @RequestBody ConfirmTotpRequest body,
            HttpServletRequest request
    ) {
        try {
            Long userId = resolveUserIdOrPreAuth(request, body.getPreAuthToken());
            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("error", "unauthorized"));
            }

            var backupCodes = authService.enableTotp(userId, body.getSecret(), body.getCode());
            return ResponseEntity.ok(Map.of(
                    "message", "2FA activated successfully.",
                    "backup_codes", backupCodes
            ));
        } catch (ResponseStatusException ex) {
            log.warn("TOTP confirm rejected: status={}, reason={}", ex.getStatusCode(), ex.getReason());
            return ResponseEntity.status(ex.getStatusCode())
                    .body(Map.of("error", ex.getReason() != null ? ex.getReason() : "failed to confirm TOTP"));
        } catch (Exception ex) {
            log.error("Unexpected error during TOTP confirmation", ex); // passing `ex` last prints the full stack trace
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", ex.getMessage() != null ? ex.getMessage() : "failed to activate 2FA"));
        }
    }

    @Override
    public ResponseEntity<?> disableTOTP(Object request) {
        return null;
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }


    private boolean shouldUseSecureCookies() {
        String value = System.getenv("ALLOW_UNSECURE");
        return !("true".equals(value) || "1".equals(value));
    }

    private String getCookieDomain() {
        String domain = System.getenv("COOKIE_DOMAIN");
        if (domain == null || domain.isEmpty()) {
            return "";
        }
        // Include leading dot for subdomains
        if (domain.charAt(0) != '.') {
            domain = "." + domain;
        }
        return domain;
    }

}