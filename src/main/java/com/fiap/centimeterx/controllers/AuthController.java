package com.fiap.centimeterx.controllers;

import com.fiap.centimeterx.domain.dto.auth.AuthResponseDTO;
import com.fiap.centimeterx.domain.dto.auth.LoginRequestDTO;
import com.fiap.centimeterx.domain.dto.auth.LogoutRequestDTO;
import com.fiap.centimeterx.domain.dto.auth.RefreshRequestDTO;
import com.fiap.centimeterx.domain.dto.auth.RegisterRequestDTO;
import com.fiap.centimeterx.domain.dto.auth.UserSummaryDTO;
import com.fiap.centimeterx.service.AuthService;
import com.fiap.centimeterx.specs.AuthControllerSpecs;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController implements AuthControllerSpecs {

    private final AuthService authService;

    @Override
    @PostMapping("/register")
    public ResponseEntity<UserSummaryDTO> register(@Valid @RequestBody RegisterRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @Override
    @PostMapping("/login")
    public ResponseEntity<AuthResponseDTO> login(@Valid @RequestBody LoginRequestDTO request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @Override
    @PostMapping("/refresh")
    public ResponseEntity<AuthResponseDTO> refresh(@Valid @RequestBody RefreshRequestDTO request) {
        return ResponseEntity.ok(authService.refresh(request.refreshToken()));
    }

    @Override
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody LogoutRequestDTO request) {
        authService.logout(request.refreshToken());
        return ResponseEntity.noContent().build();
    }
}
