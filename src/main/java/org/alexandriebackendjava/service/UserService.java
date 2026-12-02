package org.alexandriebackendjava.service;

import org.alexandriebackendjava.dto.UserDto;

public interface UserService {
    UserDto createUser(UserDto userDto);
}