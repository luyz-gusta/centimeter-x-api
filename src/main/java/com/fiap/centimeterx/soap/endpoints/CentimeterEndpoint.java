package com.fiap.centimeterx.soap.endpoints;

import com.fiap.centimeterx.config.soap.SoapWebServiceConfig;
import com.fiap.centimeterx.domain.entities.BaseStation;
import com.fiap.centimeterx.domain.entities.CorrectionSession;
import com.fiap.centimeterx.service.BaseStationService;
import com.fiap.centimeterx.service.CorrectionService;
import com.fiap.centimeterx.soap.generated.BaseStationType;
import com.fiap.centimeterx.soap.generated.ComputeCorrectionRequest;
import com.fiap.centimeterx.soap.generated.ComputeCorrectionResponse;
import com.fiap.centimeterx.soap.generated.CorrectionResultType;
import com.fiap.centimeterx.soap.generated.GetBaseStationRequest;
import com.fiap.centimeterx.soap.generated.GetBaseStationResponse;
import com.fiap.centimeterx.soap.generated.ListBaseStationsRequest;
import com.fiap.centimeterx.soap.generated.ListBaseStationsResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;

import java.util.UUID;

/**
 * Endpoint SOAP do Centimeter-X. É uma camada de borda fina: delega para os
 * MESMOS serviços usados pela API REST ({@link BaseStationService} e
 * {@link CorrectionService}), demonstrando reutilização de serviços (SOA). A
 * entidade JPA nunca vaza: tudo é convertido para os tipos JAXB do contrato.
 */
@Endpoint
@RequiredArgsConstructor
public class CentimeterEndpoint {

    private static final String NS = SoapWebServiceConfig.NAMESPACE;

    private final BaseStationService baseStationService;
    private final CorrectionService correctionService;

    /** Consulta uma estação-base por código IGS. */
    @PayloadRoot(namespace = NS, localPart = "GetBaseStationRequest")
    @ResponsePayload
    public GetBaseStationResponse getBaseStation(@RequestPayload GetBaseStationRequest request) {
        BaseStation station = baseStationService.getByCode(request.getCode());
        GetBaseStationResponse response = new GetBaseStationResponse();
        response.setBaseStation(toSoap(station));
        return response;
    }

    /** Lista estações-base (reforço de consulta). */
    @PayloadRoot(namespace = NS, localPart = "ListBaseStationsRequest")
    @ResponsePayload
    public ListBaseStationsResponse listBaseStations(@RequestPayload ListBaseStationsRequest request) {
        boolean onlineOnly = Boolean.TRUE.equals(request.isOnlineOnly());
        ListBaseStationsResponse response = new ListBaseStationsResponse();
        baseStationService.listEntities(onlineOnly).forEach(s -> response.getBaseStation().add(toSoap(s)));
        return response;
    }

    /** Processa e PERSISTE uma sessão de correção (mesma regra do POST REST). */
    @PayloadRoot(namespace = NS, localPart = "ComputeCorrectionRequest")
    @ResponsePayload
    public ComputeCorrectionResponse computeCorrection(@RequestPayload ComputeCorrectionRequest request) {
        UUID roverId = UUID.fromString(request.getRoverId());
        CorrectionSession session = correctionService.computeForRoverId(
                roverId, request.getLatitude(), request.getLongitude());
        ComputeCorrectionResponse response = new ComputeCorrectionResponse();
        response.setSession(toSoap(session));
        return response;
    }

    // ----- Conversões entidade -> tipo JAXB -----

    private BaseStationType toSoap(BaseStation station) {
        BaseStationType type = new BaseStationType();
        type.setId(station.getId().toString());
        type.setCode(station.getCode());
        type.setName(station.getName());
        type.setLatitude(station.getLatitude());
        type.setLongitude(station.getLongitude());
        type.setOnline(station.isOnline());
        type.getConstellation().addAll(station.getConstellations());
        type.setLastProductUpdate(station.getLastProductUpdate() == null
                ? null : station.getLastProductUpdate().toString());
        return type;
    }

    private CorrectionResultType toSoap(CorrectionSession session) {
        CorrectionResultType type = new CorrectionResultType();
        type.setSessionId(session.getId().toString());
        type.setRoverId(session.getRover().getId().toString());
        type.setBaseStationId(session.getBaseStation().getId().toString());
        type.setBaseStationCode(session.getBaseStation().getCode());
        type.setConstellation(session.getConstellation());
        type.setFixStatus(session.getFixStatus().name());
        type.setHorizontalAccuracyCm(session.getHorizontalAccuracyCm());
        type.setVerticalAccuracyCm(session.getVerticalAccuracyCm());
        type.setSatellitesUsed(session.getSatellitesUsed());
        type.setCorrectionSource(session.getCorrectionSource().name());
        type.setStartedAt(session.getStartedAt().toString());
        return type;
    }
}
