package org.alexandriebackendjava.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.alexandriebackendjava.dto.ConfirmTotpRequest;
import org.alexandriebackendjava.dto.LoginRequest;
import org.alexandriebackendjava.dto.TotpActivationRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api/auth") // adjust base path to match your SecurityConfig / Go router
public interface AuthController {

    @GetMapping("/sessions")
    ResponseEntity<?> getSessions(HttpServletRequest request);

    @PostMapping("/refresh")
    ResponseEntity<?> refreshSession(HttpServletRequest request);

    @DeleteMapping("/sessions/{sessionId}")
    ResponseEntity<?> deleteSession(@PathVariable String sessionId);

    @PostMapping("/login")
    ResponseEntity<?> login(@RequestBody LoginRequest loginRequest, HttpServletRequest request);

    @PostMapping("/password/reset-request")
    ResponseEntity<?> requestResetPassword(@RequestBody Object request); // replace with dedicated DTO

    @PostMapping("/password/reset")
    ResponseEntity<?> resetPassword(@RequestBody Object request); // replace with dedicated DTO

    @PostMapping("/logout")
    ResponseEntity<?> logout(HttpServletRequest request);

    @PostMapping("/logout-all")
    ResponseEntity<?> logoutAllDevices(HttpServletRequest request);

    @PostMapping("/2fa/verify")
    ResponseEntity<?> verifyTOTP(@RequestBody Object request); // replace with dedicated DTO

    @PostMapping("/2fa/request")
    ResponseEntity<?> requestTOTPActivation(
            @RequestBody(required = false) TotpActivationRequest body,
            HttpServletRequest request);

    @PostMapping("/2fa/confirm")
    ResponseEntity<?> confirmTOTPActivation(
            @Valid @RequestBody ConfirmTotpRequest body,
            HttpServletRequest request
    ) ;
    @PostMapping("/2fa/disable")
    ResponseEntity<?> disableTOTP(@RequestBody Object request); // replace with dedicated DTO
}