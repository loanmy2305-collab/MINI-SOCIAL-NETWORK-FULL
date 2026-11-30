package com.minisocial.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AdminPasswordResetResponse {
    private Long userId;
    private String email;
    private String temporaryPassword;
    private boolean emailSent;
}
