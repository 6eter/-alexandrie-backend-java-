package org.alexandriebackendjava.controller.Impl;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.alexandriebackendjava.controller.AuthController;
import org.alexandriebackendjava.dto.LoginRequest;
import org.alexandriebackendjava.dto.LoginResponse;
import org.alexandriebackendjava.dto.UserDto;
import org.alexandriebackendjava.entity.Session;
import org.alexandriebackendjava.service.AuthService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/auth")
public class AuthControllerImpl implements AuthController {

    @Value("${app.auth.access-token-expiry:1800}")
    private Long accessTokenExpiry;

    @Value("${app.auth.refresh-token-expiry:604800}")
    private Long refreshTokenExpiry;

    @Value("${app.cookie.secure:false}")
    private boolean cookieSecure;

    @Value("${app.cookie.domain:}")
    private String cookieDomain;

    private final AuthService authService;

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

            long accessMaxAge = accessTokenExpiry != null ? accessTokenExpiry : 1800L;
            long refreshMaxAge = refreshTokenExpiry != null ? refreshTokenExpiry : 604800L;

            ResponseCookie.ResponseCookieBuilder authCookieBuilder = ResponseCookie
                    .from("Authorization", tokenString)
                    .httpOnly(true) // this makes no one can access the cookies
                    .secure(cookieSecure)
                    .path("/")
                    .sameSite("Lax")
                    .maxAge(accessMaxAge);

            if (cookieDomain != null && !cookieDomain.isBlank()) {
                authCookieBuilder.domain(cookieDomain);
            }
            ResponseCookie authCookie = authCookieBuilder.build();

            HttpHeaders headers = new HttpHeaders();
            headers.add(HttpHeaders.SET_COOKIE, authCookie.toString());

            // Replace with session.getRefreshToken() once Session model/DTO is wired up
            Session session = loginResponse.getSession();
            String refreshTokenValue = (session != null && session.getRefreshToken() != null)
                    ? session.getRefreshToken()
                    : "";
            ResponseCookie.ResponseCookieBuilder refreshCookieBuilder = ResponseCookie
                    .from("RefreshToken", refreshTokenValue)
                    .httpOnly(true)
                    .secure(cookieSecure)
                    .path("/")
                    .sameSite("Lax")
                    .maxAge(refreshMaxAge);

            if (cookieDomain != null && !cookieDomain.isBlank()) {
                refreshCookieBuilder.domain(cookieDomain);
            }
            ResponseCookie refreshCookie = refreshCookieBuilder.build();
            headers.add(HttpHeaders.SET_COOKIE, refreshCookie.toString());

            return ResponseEntity.status(HttpStatus.OK)
                    .headers(headers)
                    .body(userDto);
//                    .body(session);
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

    private String extractClientIp(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}