package org.alexandriebackendjava.service;

import org.alexandriebackendjava.dto.LoginResponse;
import org.alexandriebackendjava.dto.UserDto;
import org.alexandriebackendjava.entity.User;

public interface AuthService {

    LoginResponse login(String username, String password, String ip, String userAgent);
    String signAccessToken(UserDto user, Long accessToken);
    String signRefreshToken() ;
    String signPreAuthToken(Long userId) ;
}
