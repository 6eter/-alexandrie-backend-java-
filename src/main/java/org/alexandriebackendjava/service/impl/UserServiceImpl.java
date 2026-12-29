package org.alexandriebackendjava.service.impl;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.alexandriebackendjava.dto.UpdateUserRequest;
import org.alexandriebackendjava.dto.UserDto;
import org.alexandriebackendjava.entity.User;
import org.alexandriebackendjava.mapper.UserMapper;
import org.alexandriebackendjava.repository.UserRepository;
import org.alexandriebackendjava.service.SnowFlake;
import org.alexandriebackendjava.service.UserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import permissions.UserRole;
import security.Actor;
import security.CurrentActor;

import java.security.SecureRandom;
import java.util.*;
import java.util.regex.Pattern;

import static org.alexandriebackendjava.mapper.UserMapper.blankIfNull;
@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final SnowFlake snowFlake;
    private final BCryptPasswordEncoder passwordEncoder;

    @Override
    public List<UserDto> getAllUsers() {
        return userRepository.findAll().stream()
                .map(UserMapper::mapToUserDto)
                .toList();
    }

    @Override

    public UserDto getUserByUsername(String username) {

        if (username == null || username.isBlank()){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username is null or blank");
        }

        User dbUser = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "no such user exist"));

        return UserMapper.mapToUserDto(dbUser);
    }

    @Override
    public List<UserDto> searchPublicUsers(String query) {
        return List.of();
    }

    @Override
    public UserDto getUserById(Actor actor, Long userId) {
        if (actor == null || actor.userId() == null || actor.userId() == 0L) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthorized");
        }

        boolean isAdmin = actor.role() != null && UserRole.ADMINISTRATOR.hasRole(actor.role());
        boolean isSelf = actor.userId().equals(userId);
        if (!isSelf && !isAdmin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Forbidden");
        }

        User dbUser = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        return UserMapper.mapToUserDto(dbUser); // or return dbUser if you return the entity directly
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
    public UserDto updateUser(Actor actor, Long userId, UpdateUserRequest request) {
        if (actor == null || actor.userId() == null || actor.userId() == 0L) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthorized");
        }

        boolean isAdmin = actor.role() != null && UserRole.ADMINISTRATOR.hasRole(actor.role());
        boolean isSelf = actor.userId().equals(userId);
        if (!isSelf && !isAdmin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Forbidden nigga");
        }

        User dbUser = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

//        Boolean resolvedTotpForced = dbUser.getTotpForced();
//        if (isAdmin && request.getTotpForced() != null) {
//            resolvedTotpForced = request.getTotpForced();
//        }

        if (request.getFirstName() != null) {
            dbUser.setFirstName(request.getFirstName());
        }
        if (request.getLastName() != null) {
            dbUser.setLastName(request.getLastName());
        }
        if (request.getAvatar() != null) {
            dbUser.setAvatar(request.getAvatar());
        }
        if (request.getEmail() != null) {
            dbUser.setEmail(request.getEmail());
        }

        dbUser.setTotpForced(request.getTotpForced());
        dbUser.setTotpEnabled(request.getTotpEnabled());
        dbUser.setUpdatedTimestamp(System.currentTimeMillis());

        User saved = userRepository.save(dbUser);
        return UserMapper.mapToUserDto(saved);
    }


    @Override
    public void updatePassword(Long id, String currentPassword, String newPassword) {
        Actor actor = CurrentActor.get();
        if (actor == null || actor.userId() == null || actor.userId() == 0L) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthorized");
        }

        boolean isAdmin = actor.role() != null && UserRole.ADMINISTRATOR.hasRole(actor.role());
        boolean isSelf = actor.userId().equals(id);
        if (!isSelf && !isAdmin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Forbidden");
        }

        if (newPassword == null || newPassword.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password is required");
        }

        User dbUser = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (isSelf && dbUser.getPassword() != null) {
            if (currentPassword == null || currentPassword.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is required");
            }
            if (!passwordEncoder.matches(currentPassword, dbUser.getPassword())) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid current password");
            }
        }

        String hash = passwordEncoder.encode(newPassword);
        dbUser.setPassword(hash);
        userRepository.save(dbUser);
    }


    @Override
    public void deleteUser(Actor actor, Long id) {
        if (actor == null || actor.userId() == null || actor.userId() == 0L){
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthorized");
        }

        boolean isAdmin = actor.role() != null && UserRole.ADMINISTRATOR.hasRole(actor.role());
        boolean isSelf = actor.userId().equals(id);
        if (!isAdmin && !isSelf) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Forbidden");
        }

        User dbUser = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        userRepository.delete(dbUser);

    }
    private static final List<String> USERNAME_ADJECTIVES = List.of(
            "Brave", "Clever", "Swift", "Mighty", "Nimble",
            "Wise", "Bold", "Fierce", "Loyal", "Gentle",
            "Bright", "Calm", "Daring", "Epic", "Fast"
    );

    private static final Pattern DISALLOWED_USERNAME_CHARS = Pattern.compile("[^a-zA-Z0-9_-]");
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    public String generateUniqueUsername(String givenName, Long userId) {
        String baseUsername = "";

        if (givenName != null && !givenName.isBlank()) {
            baseUsername = sanitizeUsername(givenName.trim());
        }

        if (baseUsername.isEmpty()) {
            baseUsername = generateRandomBase();
        }

        long safeId = userId != null ? userId : 0L;
        long suffixNum = Math.floorMod(safeId, 1_000_000L);
        String idSuffix = String.format("%06d", suffixNum);

        return baseUsername + "-" + idSuffix;
    }

    private String sanitizeUsername(String name) {
        String replaced = name.replace(" ", "_");
        String cleaned = DISALLOWED_USERNAME_CHARS.matcher(replaced).replaceAll("");
        if (cleaned.length() > 20) {
            cleaned = cleaned.substring(0, 20);
        }
        return cleaned;
    }

    private String generateRandomBase() {
        byte[] randBytes = new byte[2];
        SECURE_RANDOM.nextBytes(randBytes);
        int idx = Byte.toUnsignedInt(randBytes[0]) % USERNAME_ADJECTIVES.size();
        return "Alex-" + USERNAME_ADJECTIVES.get(idx);
    }

    @Value("${app.admin-accounts:}") // maps ADMIN_ACCOUNTS if configured via Spring property/env
    private String adminAccountsRaw;

    public void loadAppAdmins() {
        List<Long> adminIds = parseAdminIds(adminAccountsRaw);
        Set<Long> adminIdSet = new HashSet<>(adminIds);

        List<User> existingAdmins;
        try {
            existingAdmins = userRepository.findByRole(UserRole.ADMINISTRATOR.getMask());
        } catch (Exception ex) {
            log.warn("app-admins: Failed to load existing admin users: {}", ex.getMessage());
            return;
        }

        for (User admin : existingAdmins) {
            if (!adminIdSet.contains(admin.getId())) {
                try {
                    admin.setRole(UserRole.NONE.getMask());
                    userRepository.save(admin);
                    log.info("app-admins: User {} has been set to regular role.", admin.getUsername());
                } catch (Exception ex) {
                    log.error("app-admins: Failed to update user {} to regular role: {}",
                            admin.getUsername(), ex.getMessage());
                }
            }
        }

        for (Long id : adminIds) {
            Optional<User> optUser = userRepository.findById(id);
            if (optUser.isEmpty()) {
                log.warn("app-admins: Failed to load admin user with ID {}\nCheck if the ID is correct and if the user exists.", id);
                continue;
            }

            User user = optUser.get();
            int adminMask = UserRole.ADMINISTRATOR.getMask();
            Integer currentRole = user.getRole();

            if (currentRole == null || currentRole != adminMask) {
                try {
                    user.setRole(adminMask);
                    userRepository.save(user);
                    log.info("app-admins: User {} has been granted admin role.", user.getUsername());
                } catch (Exception ex) {
                    log.warn("app-admins: Failed to update user {} to admin role: {}",
                            user.getUsername(), ex.getMessage());
                }
            } else {
                log.info("app-admins: User {} is already an admin.", user.getUsername());
            }
        }
    }

    private List<Long> parseAdminIds(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        List<Long> ids = new ArrayList<>();
        for (String part : raw.split(",")) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) continue;
            try {
                ids.add(Long.parseLong(trimmed));
            } catch (NumberFormatException ex) {
                log.warn("app-admins: Invalid admin user ID: {}", trimmed);
            }
        }
        return ids;
    }
}