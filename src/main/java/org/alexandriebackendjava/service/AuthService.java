package org.alexandriebackendjava.service;

import org.alexandriebackendjava.dto.LoginResponse;
import org.alexandriebackendjava.dto.RefreshSessionResult;
import org.alexandriebackendjava.dto.TotpSetupResult;
import org.alexandriebackendjava.dto.UserDto;
import org.alexandriebackendjava.entity.Session;
import org.alexandriebackendjava.entity.User;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface AuthService {

    LoginResponse login(String username, String password, String ip, String userAgent);
    String signAccessToken(UserDto user, Long accessToken);
    String signRefreshToken() ;
    String signPreAuthToken(Long userId) ;
    RefreshSessionResult refreshToken (String refToken) ;
    void logout(String refreshToken) ;
    void logoutAllDevices (Long userId) ;
    Long verifyPreAuth(String preAuthToken) ;
    TotpSetupResult generateTotpSecret (Long userId) ;
    @Transactional
    List<String> enableTotp(Long userId, String secret, String code) ;
}
