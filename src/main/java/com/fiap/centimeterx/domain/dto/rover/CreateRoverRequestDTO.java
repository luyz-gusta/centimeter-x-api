package com.fiap.centimeterx.domain.dto.rover;

import com.fiap.centimeterx.domain.entities.RoverType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateRoverRequestDTO(
        @NotBlank @Size(min = 1, max = 120) String name,
        @NotNull RoverType type,
        @NotNull UUID baseStationId
) {
}
