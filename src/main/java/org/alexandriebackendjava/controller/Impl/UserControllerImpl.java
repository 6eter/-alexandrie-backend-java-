package org.alexandriebackendjava.controller.Impl;

import lombok.RequiredArgsConstructor;
import org.alexandriebackendjava.controller.UserController;
import org.alexandriebackendjava.dto.UpdatePasswordRequest;
import org.alexandriebackendjava.dto.UpdateUserRequest;
import org.alexandriebackendjava.dto.UserDto;
import org.alexandriebackendjava.entity.User;
import org.alexandriebackendjava.service.UserService;
import org.apache.coyote.Response;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import permissions.UserRole;
import security.Actor;
import security.CurrentActor;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserControllerImpl implements UserController {

    private final UserService userService;

    @Override
    // Get Users
// @Summary Get all users
// @Method GET
// @Router /users [get]
// @Security Authenfification: Auth, Admin -> if condition and actor logic
// @Success 200 {object} Success([]models.User)
// @Failure 400 {object} Error
// @Failure 401 {object} Error
    @GetMapping("/users")
    public ResponseEntity<?> getUsers() {
        Actor actor = CurrentActor.get() ;
        Boolean admin = actor.role() != null && UserRole.ADMINISTRATOR.hasRole(actor.role());

        if (!admin) return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Forbidden"));

        List<UserDto> users = userService.getAllUsers() ;
        return ResponseEntity.ok(users);
    }

    @Override
    @GetMapping("/{userId}")
    // Get User by ID
// @Summary Get user by ID
// @Method GET
// @Router /users/{id} [get]
// @Security Authenfification: Auth, Admin
// @Param id path int true "User ID"
// @Success 200 {object} Success(models.User)
// @Failure 400 {object} Error
// @Failure 401 {object} Error
    public ResponseEntity<?> getUserById(@PathVariable Long userId) {
        Actor actor = CurrentActor.get();
        Boolean admin = actor.role() != null && UserRole.ADMINISTRATOR.hasRole(actor.role());
        if (!admin) return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Forbidden"));

        UserDto result = userService.getUserById(actor, userId);

        return ResponseEntity.ok(result);
    }

    @Override
    public ResponseEntity<?> getPublicUser(Long userId) {
        return null;
    }

    @PostMapping("")
    // Create User
// @Summary Create a new user
// @Method POST
// @Router /users [post]
// @Security None
// @Body Username*, Firstname, Lastname, Avatar, Role, Email*, Password*
// @Success 201 {object} Success(models.User)
// @Failure 400 {object} Error
    public ResponseEntity<?> createUser(@RequestBody UserDto userDto) {
        String disabled = System.getenv("CONFIG_DISABLE_SIGNUP");
        if ("true".equals(disabled)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "user signup is disabled"));
        }

        try {
            UserDto createdUser = userService.createUser(userDto);
            return ResponseEntity.status(HttpStatus.CREATED).body(createdUser);
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", ex.getMessage() != null ? ex.getMessage() : "bad request"));
        }
    }

    // Update User
    // @Summary Update user information
    // @Method PATCH
    // @Router /users/{id} [patch]
    // @Security Authenfification: Auth
    // @Param id path int true "User ID"
    // @Body Username, Firstname, Lastname, Avatar, Role, Email
    // @Success 200 {object} Success(models.User)
    // @Failure 400 {object} Error
    // @Failure 401 {object} Error
    @Override
    @PatchMapping("/{userId}")
    public ResponseEntity<?> updateUser(
            @PathVariable Long userId,
            @RequestBody UpdateUserRequest request) {
        Actor actor = CurrentActor.get();
        System.out.println("DEBUG updateUser -> pathUserId=" + userId + ", actor=" + actor);
        UserDto updated = userService.updateUser(actor, userId, request);
        return ResponseEntity.ok(updated);
    }

    @Override
    // Update Password
// @Summary Update user password
// @Method PATCH
// @Router /users/{id}/password [patch]
// @Security Authenfification: Auth, {self, admin}
// @Param id path int true "User ID"
// @Body CurrentPassword, Password
// @Success 200 {object} Success(string)
// @Failure 400 {object} Error
// @Failure 401 {object} Error
    @PatchMapping("/{userId}/password")
    public ResponseEntity<?> updatePassword(@PathVariable Long userId, @RequestBody UpdatePasswordRequest request) {
        Actor actor = CurrentActor.get() ;
        System.out.println("DEBUGGING at UserControllerImpl updatePassword -> pathUserId=" + userId + ", actor=" + actor);
        userService.updatePassword(actor.userId(), request.getCurrentPassword(), request.getNewPassword());
        Map<String, Object> body = Map.of(
                "userId", actor.userId(),
                "process", "update password",
                "status", "successfully",
                "code", "204"
        ) ;
        return ResponseEntity.ok(body);

    }

    // Delete User
// @Summary Delete user
// @Method DELETE
// @Router /users/{id} [delete]
// @Security Authenfification: Auth, {self, admin}
// @Param id path int true "User ID"
// @Success 200 {object} Success(string)
// @Failure 400 {object} Error
// @Failure 401 {object} Error
    @Override
    @DeleteMapping("/{userId}")
    public ResponseEntity<?> deleteUser(@PathVariable Long userId) {
        Actor actor = CurrentActor.get() ;
        Boolean admin = actor.role() != null && UserRole.ADMINISTRATOR.hasRole(actor.role());
        Boolean self = actor.userId().equals(userId);
        if (!admin || !self) return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Forbidden"));
        System.out.println("DEBUGGING at UserControllerImpl deleteUser -> pathUserId=" + userId + ", actor=" + actor);
        userService.deleteUser(actor, userId);
        Map<String, Object> body = Map.of(
                "userId", actor.userId(),
                "process", "delete user",
                "status", "successfully",
                "code", "204"
        ) ;
        return ResponseEntity.ok(body);
    }
}