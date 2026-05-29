package com.fiap.centimeterx.service;

import com.fiap.centimeterx.domain.dto.occurrence.CreateOccurrenceRequestDTO;
import com.fiap.centimeterx.domain.dto.occurrence.OccurrenceResponseDTO;
import com.fiap.centimeterx.domain.dto.occurrence.PhotoContentDTO;
import com.fiap.centimeterx.domain.entities.Occurrence;
import com.fiap.centimeterx.domain.entities.OccurrenceType;
import com.fiap.centimeterx.domain.entities.Rover;
import com.fiap.centimeterx.domain.entities.User;
import com.fiap.centimeterx.infra.audit.AuditService;
import com.fiap.centimeterx.infra.errors.exceptions.InvalidUploadException;
import com.fiap.centimeterx.infra.errors.exceptions.ResourceNotFoundException;
import com.fiap.centimeterx.infra.responses.PageResponse;
import com.fiap.centimeterx.infra.security.InputSanitizer;
import com.fiap.centimeterx.infra.storage.FileStorageService;
import com.fiap.centimeterx.infra.storage.ImageMagicByteValidator;
import com.fiap.centimeterx.repositories.OccurrenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

/**
 * Regras de ocorrências de campo (GPS + câmera). O upload da foto é validado por
 * magic bytes, limitado em tamanho e salvo em storage de arquivos; o banco guarda
 * apenas a URL. Toda operação é filtrada pelo dono (anti-IDOR).
 */
@Service
@RequiredArgsConstructor
public class OccurrenceService {

    private static final long MAX_PHOTO_BYTES = 5L * 1024 * 1024;

    private final OccurrenceRepository occurrenceRepository;
    private final RoverService roverService;
    private final FileStorageService fileStorageService;
    private final ImageMagicByteValidator imageValidator;
    private final InputSanitizer inputSanitizer;
    private final AuditService auditService;

    @Transactional
    public OccurrenceResponseDTO create(CreateOccurrenceRequestDTO data, MultipartFile photo, User owner) {
        Rover rover = roverService.getOwnedEntity(data.roverId(), owner);

        if (photo == null || photo.isEmpty()) {
            throw new InvalidUploadException("A foto da ocorrência é obrigatória.");
        }
        if (photo.getSize() > MAX_PHOTO_BYTES) {
            throw new InvalidUploadException("A foto excede o tamanho máximo de 5 MB.");
        }

        byte[] bytes;
        try {
            bytes = photo.getBytes();
        } catch (IOException e) {
            throw new InvalidUploadException("Não foi possível ler o arquivo enviado.");
        }

        String contentType = imageValidator.detectContentType(bytes);
        String storageRef = fileStorageService.store(bytes, imageValidator.extensionFor(contentType));

        Occurrence occurrence = Occurrence.builder()
                .rover(rover)
                .type(data.type())
                .description(inputSanitizer.sanitize(data.description()))
                .latitude(data.latitude())
                .longitude(data.longitude())
                .storageRef(storageRef)
                .photoContentType(contentType)
                .build();
        occurrence.setPhotoUrl("/occurrences/" + occurrence.getId() + "/photo");
        occurrence = occurrenceRepository.save(occurrence);

        auditService.record("OCCURRENCE_CREATED", owner.getId(), "OCCURRENCE", occurrence.getId().toString(),
                "tipo=" + occurrence.getType());
        return OccurrenceResponseDTO.from(occurrence);
    }

    @Transactional(readOnly = true)
    public PageResponse<OccurrenceResponseDTO> list(User owner, UUID roverId, OccurrenceType type, Pageable pageable) {
        return PageResponse.from(
                occurrenceRepository.search(owner, roverId, type, pageable),
                OccurrenceResponseDTO::from);
    }

    @Transactional(readOnly = true)
    public PhotoContentDTO getPhoto(UUID id, User owner) {
        Occurrence occurrence = occurrenceRepository.findByIdAndRover_Owner(id, owner)
                .orElseThrow(() -> ResourceNotFoundException.of("Ocorrência", id));
        byte[] content = fileStorageService.load(occurrence.getStorageRef());
        String ext = imageValidator.extensionFor(occurrence.getPhotoContentType());
        return new PhotoContentDTO(content, occurrence.getPhotoContentType(), occurrence.getId() + "." + ext);
    }
}
