package org.alexandriebackendjava.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DisableTotpRequest {
    @NotBlank(message = "code is required")
    private String code ;
}
