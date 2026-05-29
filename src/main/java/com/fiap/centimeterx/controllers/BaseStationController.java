package com.fiap.centimeterx.controllers;

import com.fiap.centimeterx.domain.dto.basestation.BaseStationDetailResponseDTO;
import com.fiap.centimeterx.domain.dto.basestation.BaseStationResponseDTO;
import com.fiap.centimeterx.service.BaseStationService;
import com.fiap.centimeterx.specs.BaseStationControllerSpecs;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/base-stations")
@RequiredArgsConstructor
public class BaseStationController implements BaseStationControllerSpecs {

    private final BaseStationService baseStationService;

    @Override
    @GetMapping
    public List<BaseStationResponseDTO> list(@RequestParam(required = false) Double lat,
                                             @RequestParam(required = false) Double lon) {
        return baseStationService.list(lat, lon);
    }

    @Override
    @GetMapping("/{id}")
    public BaseStationDetailResponseDTO getOne(@PathVariable UUID id) {
        return baseStationService.getDetail(id);
    }
}
