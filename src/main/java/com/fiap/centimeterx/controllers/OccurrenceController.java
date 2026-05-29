package com.fiap.centimeterx.controllers;

import com.fiap.centimeterx.domain.dto.occurrence.CreateOccurrenceRequestDTO;
import com.fiap.centimeterx.domain.dto.occurrence.OccurrenceResponseDTO;
import com.fiap.centimeterx.domain.dto.occurrence.PhotoContentDTO;
import com.fiap.centimeterx.domain.entities.OccurrenceType;
import com.fiap.centimeterx.infra.responses.PageResponse;
import com.fiap.centimeterx.infra.security.SecurityUtils;
import com.fiap.centimeterx.service.OccurrenceService;
import com.fiap.centimeterx.specs.OccurrenceControllerSpecs;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class OccurrenceController implements OccurrenceControllerSpecs {

    private final OccurrenceService occurrenceService;

    @Override
    @PostMapping(value = "/occurrences", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<OccurrenceResponseDTO> create(
            @Valid @RequestPart("data") CreateOccurrenceRequestDTO data,
            @RequestPart("photo") MultipartFile photo) {
        OccurrenceResponseDTO created = occurrenceService.create(data, photo, SecurityUtils.requireCurrentUser());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @Override
    @GetMapping("/occurrences")
    public PageResponse<OccurrenceResponseDTO> list(
            @RequestParam(required = false) UUID roverId,
            @RequestParam(required = false) OccurrenceType type,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return occurrenceService.list(SecurityUtils.requireCurrentUser(), roverId, type, pageable);
    }

    @Override
    @GetMapping("/occurrences/{id}/photo")
    public ResponseEntity<byte[]> photo(@PathVariable UUID id) {
        PhotoContentDTO photo = occurrenceService.getPhoto(id, SecurityUtils.requireCurrentUser());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + photo.filename() + "\"")
                .body(photo.content());
    }
}
