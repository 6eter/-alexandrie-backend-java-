package org.alexandriebackendjava.dto;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Data

public class UpdateUserRequest {
    private String username;
    private String firstName;
    private String lastName;
    private String avatar;
    private Integer role;       // or UserRole if you deserialize directly, Integer matches bitmask role
    private String email;
    private Boolean totpForced;
    private Boolean totpEnabled ;
}