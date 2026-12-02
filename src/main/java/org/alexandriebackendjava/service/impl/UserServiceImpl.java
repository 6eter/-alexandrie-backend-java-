package org.alexandriebackendjava.service.impl;


import lombok.RequiredArgsConstructor;
import org.alexandriebackendjava.dto.UserDto;
import org.alexandriebackendjava.entity.User;
import org.alexandriebackendjava.mapper.UserMapper;
import org.alexandriebackendjava.repository.UserRepository;
import org.alexandriebackendjava.service.SnowFlake;
import org.alexandriebackendjava.service.UserService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

import static org.alexandriebackendjava.mapper.UserMapper.blankIfNull;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final SnowFlake snowFlake;
    private final BCryptPasswordEncoder passwordEncoder;

    @Override
    public List<UserDto> getAllUsers() {
        return List.of();
    }

    @Override
    public UserDto getUserById(Long id) {
        return null;
    }

    @Override
    public UserDto getUserByUsername(String username) {
        return null;
    }

    @Override
    public List<UserDto> searchPublicUsers(String query) {
        return List.of();
    }

    @Override
    public UserDto createUser(UserDto userDto) {
        if (userDto == null) {
            throw new IllegalArgumentException("request body is required");
        }

        String username = userDto.getUsername();
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("username is required");
        }
        if (username.length() < 5 || username.length() > 30) {
            throw new IllegalArgumentException("username must be between 5 and 30 characters");
        }

        if (userRepository.existsByUsername(username)) {
            throw new IllegalArgumentException("username already exists");
        }

        String firstName = UserMapper.blankIfNull(userDto.getFirstName());
        String lastName = UserMapper.blankIfNull(userDto.getLastName());
        String avatar = UserMapper.blankIfNull(userDto.getAvatar());
        String email = UserMapper.blankIfNull(userDto.getEmail());
        String rawPassword = UserMapper.blankIfNull(userDto.getPassword());

        if (rawPassword.isEmpty() && email.isEmpty()) {
            throw new IllegalArgumentException("no email provided");
        } else if (rawPassword.length() < 5){
            throw new IllegalArgumentException("password must be between 5 and 30 characters");
        }

        String hashStr;
        try {
            hashStr = passwordEncoder.encode(rawPassword);
        } catch (Exception ex) {
            throw new IllegalStateException("failed to hash password", ex);
        }

        long now = System.currentTimeMillis();
        User user = UserMapper.mapToUser(userDto);
        user.setId(snowFlake.generate());
        user.setUsername(username);
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setAvatar(avatar);
        user.setEmail(email);
        user.setPassword(hashStr);
        user.setRole(1);
        user.setType(userDto.getType() != null ? userDto.getType() : 0);
        user.setTotpForced(userDto.getTotpForced() != null ? userDto.getTotpForced() : false);
        user.setCreatedTimestamp(now);
        user.setUpdatedTimestamp(now);

        User savedUser = userRepository.save(user);
        savedUser.setPassword(null);

        return UserMapper.mapToUserDto(savedUser);
    }

    @Override
    public UserDto updateUser(UserDto userDto) {
        return null;
    }

    @Override
    public void updatePassword(Long id, String currentPassword, String newPassword) {

    }

    @Override
    public void deleteUser(Long id) {

    }

    @Override
    public String generateUniqueUsername(String givenName, Long userId) {
        return "";
    }

    @Override
    public void loadAppAdmins() {

    }
}