package com.financetracker.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class OAuth2CodeRequest {

    @NotBlank
    private String code;
}
