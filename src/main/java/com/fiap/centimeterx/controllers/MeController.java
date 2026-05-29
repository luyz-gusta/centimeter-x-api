package com.fiap.centimeterx.controllers;

import com.fiap.centimeterx.domain.dto.auth.UserSummaryDTO;
import com.fiap.centimeterx.infra.security.SecurityUtils;
import com.fiap.centimeterx.specs.MeControllerSpecs;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/me")
@RequiredArgsConstructor
public class MeController implements MeControllerSpecs {

    @Override
    @GetMapping
    public ResponseEntity<UserSummaryDTO> me() {
        return ResponseEntity.ok(UserSummaryDTO.from(SecurityUtils.requireCurrentUser()));
    }
}
