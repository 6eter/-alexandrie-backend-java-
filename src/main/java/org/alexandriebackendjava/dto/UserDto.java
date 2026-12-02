package org.alexandriebackendjava.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDto {

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long id;

    private String username;
    private String firstName;
    private String lastName;
    private String avatar;
    private String email;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;

    private Integer role;
    private Integer type;
    private Boolean totpEnabled;
    private Boolean totpForced;
    private Long createdTimestamp;
    private Long updatedTimestamp;
}