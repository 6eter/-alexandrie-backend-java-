package org.alexandriebackendjava.dto;

import lombok.Data;

@Data
public class TotpActivationRequest {
    private String preAuthToken ;
}
