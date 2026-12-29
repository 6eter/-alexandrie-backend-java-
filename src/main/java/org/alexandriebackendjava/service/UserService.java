package org.alexandriebackendjava.service;

import org.alexandriebackendjava.dto.UpdateUserRequest;
import org.alexandriebackendjava.dto.UserDto;
import security.Actor;

import java.util.List;

public interface UserService {

    List<UserDto> getAllUsers();

    UserDto getUserById(Actor actor, Long id);

    UserDto getUserByUsername(String username);

    List<UserDto> searchPublicUsers(String query);

    UserDto createUser(UserDto userDto);

    UserDto updateUser(Actor actor, Long userId, UpdateUserRequest request);

    void updatePassword(Long id, String currentPassword, String newPassword);

    void deleteUser(Actor actor, Long id);

    String generateUniqueUsername(String givenName, Long userId);

    void loadAppAdmins();
}