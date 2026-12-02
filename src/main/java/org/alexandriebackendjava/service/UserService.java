package org.alexandriebackendjava.service;

import org.alexandriebackendjava.dto.UserDto;

import java.util.List;

public interface UserService {

    List<UserDto> getAllUsers();

    UserDto getUserById(Long id);

    UserDto getUserByUsername(String username);

    List<UserDto> searchPublicUsers(String query);

    UserDto createUser(UserDto userDto);

    UserDto updateUser(UserDto userDto);

    void updatePassword(Long id, String currentPassword, String newPassword);

    void deleteUser(Long id);

    String generateUniqueUsername(String givenName, Long userId);

    void loadAppAdmins();
}