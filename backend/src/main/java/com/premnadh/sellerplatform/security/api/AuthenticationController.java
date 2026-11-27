package com.premnadh.sellerplatform.security.api;

import com.premnadh.sellerplatform.security.api.dto.LoginRequest;
import com.premnadh.sellerplatform.security.api.dto.LoginResponse;
import com.premnadh.sellerplatform.security.application.AuthenticationService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Seller credential authentication and access-token issuance.")
public class AuthenticationController {

    private final AuthenticationService authenticationService;

    public AuthenticationController(
            AuthenticationService authenticationService
    ) {
        this.authenticationService = authenticationService;
    }

    @Operation(summary = "Authenticate a seller", description = "Validates seller credentials and returns an access token.")
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request
    ) {
        LoginResponse response = authenticationService.login(request);

        return ResponseEntity.ok(response);
    }
}
