package org.alexandriebackendjava.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class VerifyTotpRequest {
    @NotBlank(message = "pre_auth_token is required")
    private String preAuthToken;

    @NotBlank(message = "code is required")
    private String code;
}
