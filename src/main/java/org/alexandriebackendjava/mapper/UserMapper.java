

package org.alexandriebackendjava.mapper;

import org.alexandriebackendjava.dto.UserDto;
import org.alexandriebackendjava.entity.User;

public final class UserMapper {

    private UserMapper() {
    }

    public static String blankIfNull(String value){
        return value == null ? "" : value ;
    }

    public static User mapToUser(UserDto dto) {
        if (dto == null) {
            return null;
        }
        return User.builder()
                .id(dto.getId())
                .username(dto.getUsername())
                .firstName(dto.getFirstName())
                .lastName(dto.getLastName())
                .avatar(dto.getAvatar())
                .email(dto.getEmail())
                .password(dto.getPassword())
                .role(dto.getRole())
                .type(dto.getType() != null ? dto.getType() : 0)
                .totpEnabled(dto.getTotpEnabled() != null ? dto.getTotpEnabled() : false)
                .totpForced(dto.getTotpForced() != null ? dto.getTotpForced() : false)
                .createdTimestamp(dto.getCreatedTimestamp())
                .updatedTimestamp(dto.getUpdatedTimestamp())
                .build();
    }

    public static UserDto mapToUserDto(User user) {
        if (user == null) {
            return null;
        }
        return UserDto.builder()
                .id(user.getId())
                .username(user.getUsername())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .avatar(user.getAvatar())
                .email(user.getEmail())
                .role(user.getRole())
                .type(user.getType())
                .totpEnabled(user.getTotpEnabled())
                .totpForced(user.getTotpForced())
                .createdTimestamp(user.getCreatedTimestamp())
                .updatedTimestamp(user.getUpdatedTimestamp())
                .build();
    }
}