package com.fiap.centimeterx.controllers;

import com.fiap.centimeterx.domain.dto.rover.CreateRoverRequestDTO;
import com.fiap.centimeterx.domain.dto.rover.RoverDetailDTO;
import com.fiap.centimeterx.domain.dto.rover.RoverListItemDTO;
import com.fiap.centimeterx.domain.dto.rover.UpdateRoverRequestDTO;
import com.fiap.centimeterx.infra.responses.PageResponse;
import com.fiap.centimeterx.infra.security.SecurityUtils;
import com.fiap.centimeterx.service.RoverService;
import com.fiap.centimeterx.specs.RoverControllerSpecs;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/rovers")
@RequiredArgsConstructor
public class RoverController implements RoverControllerSpecs {

    private final RoverService roverService;

    @Override
    @GetMapping
    public PageResponse<RoverListItemDTO> list(
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return roverService.list(SecurityUtils.requireCurrentUser(), search, pageable);
    }

    @Override
    @GetMapping("/{id}")
    public RoverDetailDTO getOne(@PathVariable UUID id) {
        return roverService.get(id, SecurityUtils.requireCurrentUser());
    }

    @Override
    @PostMapping
    public ResponseEntity<RoverDetailDTO> create(@Valid @RequestBody CreateRoverRequestDTO request) {
        RoverDetailDTO created = roverService.create(request, SecurityUtils.requireCurrentUser());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @Override
    @PutMapping("/{id}")
    public RoverDetailDTO update(@PathVariable UUID id, @Valid @RequestBody UpdateRoverRequestDTO request) {
        return roverService.update(id, request, SecurityUtils.requireCurrentUser());
    }

    @Override
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        roverService.delete(id, SecurityUtils.requireCurrentUser());
        return ResponseEntity.noContent().build();
    }
}
