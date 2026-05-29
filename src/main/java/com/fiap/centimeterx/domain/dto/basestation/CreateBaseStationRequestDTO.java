package com.fiap.centimeterx.domain.dto.basestation;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Cadastro de estação-base (operação de ADMIN). */
public record CreateBaseStationRequestDTO(
        @NotBlank @Size(min = 2, max = 16) String code,
        @NotBlank @Size(min = 2, max = 160) String name,
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
        Boolean online,
        @NotEmpty List<@NotBlank @Size(max = 20) String> constellations
) {
}
