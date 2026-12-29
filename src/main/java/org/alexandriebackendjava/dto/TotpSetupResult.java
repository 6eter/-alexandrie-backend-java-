package org.alexandriebackendjava.dto;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;

public record TotpSetupResult(String secret, String qrCodeUrl) {}