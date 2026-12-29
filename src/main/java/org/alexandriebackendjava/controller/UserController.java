package org.alexandriebackendjava.controller;

import org.alexandriebackendjava.dto.UpdatePasswordRequest;
import org.alexandriebackendjava.dto.UpdateUserRequest; // or Map<String, Object> / your request DTO
import org.alexandriebackendjava.dto.UserDto;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

public interface UserController {

    ResponseEntity<?> getUsers();

    ResponseEntity<?> getUserById(Long userId);

    ResponseEntity<?> getPublicUser(Long userId);

    @PostMapping
    public ResponseEntity<?> createUser(@RequestBody UserDto userDto);


    ResponseEntity<?> updateUser(Long userId, UpdateUserRequest request);

    ResponseEntity<?> updatePassword(Long userId, UpdatePasswordRequest request);

    ResponseEntity<?> deleteUser(Long userId);
}