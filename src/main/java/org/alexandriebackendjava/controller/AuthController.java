package org.alexandriebackendjava.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.alexandriebackendjava.dto.LoginRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

public interface AuthController {
    public ResponseEntity<?> login(@RequestBody LoginRequest loginRequest, HttpServletRequest request);
}
