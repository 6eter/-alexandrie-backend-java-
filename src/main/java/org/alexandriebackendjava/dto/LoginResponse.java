package org.alexandriebackendjava.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.alexandriebackendjava.entity.Session;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder

public class LoginResponse {

    private UserDto user;
    private Session session;
    private String token;
    private String error ;
}