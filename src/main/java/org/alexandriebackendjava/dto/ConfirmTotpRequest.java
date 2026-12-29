package org.alexandriebackendjava.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ConfirmTotpRequest {
    private String preAuthToken ;

    @NotBlank(message = "secret is required")
    private String secret ;

    @NotBlank(message = "code is required")
    private String code ;
}
