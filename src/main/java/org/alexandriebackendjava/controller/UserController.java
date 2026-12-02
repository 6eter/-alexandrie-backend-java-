package org.alexandriebackendjava.controller;

import org.alexandriebackendjava.dto.UserDto;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

public interface UserController {

    @PostMapping
    public ResponseEntity<?> createUser(@RequestBody UserDto userDto);
}
