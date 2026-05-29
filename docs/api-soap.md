# Web Service SOAP, Centimeter-X

Web Service SOAP **contract-first** (Spring-WS). O contrato é o XSD
[`src/main/resources/xsd/centimeter.xsd`](../src/main/resources/xsd/centimeter.xsd); as classes
Java são geradas dele no build (JAXB).

- Endpoint: `POST http://localhost:8080/ws`
- WSDL: `http://localhost:8080/ws/centimeter.wsdl`
- Namespace: `http://centimeterx.fiap.com/soap`
- portType: `CentimeterPort`

## Operações

| Operação | Tipo | Descrição |
|---|---|---|
| `GetBaseStation` | Consulta | Retorna uma estação-base pelo código IGS. |
| `ListBaseStations` | Consulta | Lista estações-base (opcionalmente só online). |
| `ComputeCorrection` | Processamento | Calcula e **persiste** uma sessão de correção GNSS para um rover, usando a mesma regra de negócio da rota REST `POST /rovers/{id}/sessions`. |

## Estruturas XML (resumo do XSD)

- `baseStationType`: `id, code, name, latitude, longitude, online, constellation*, lastProductUpdate?`
- `correctionResultType`: `sessionId, roverId, baseStationId, baseStationCode, constellation,
  fixStatus, horizontalAccuracyCm, verticalAccuracyCm, satellitesUsed, correctionSource, startedAt`

## Testando no SoapUI

1. Crie um projeto SOAP e informe a URL do WSDL: `http://localhost:8080/ws/centimeter.wsdl`.
2. O SoapUI gera automaticamente as requisições das três operações.
3. Preencha os campos e execute. Para `ComputeCorrection`, use um `roverId` válido (obtenha um pela
   rota REST `GET /rovers` após o login, ou pelo seed).

O endpoint SOAP é público (sem JWT) para facilitar o teste e por ser, no desenho SOA, uma interface
de serviço interna atrás de um gateway. Veja as notas em [`threat-model.md`](threat-model.md).

## Exemplos de envelope

### GetBaseStation (consulta)

Requisição:

```xml
<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/"
                  xmlns:gs="http://centimeterx.fiap.com/soap">
  <soapenv:Body>
    <gs:GetBaseStationRequest>
      <gs:code>BRAZ</gs:code>
    </gs:GetBaseStationRequest>
  </soapenv:Body>
</soapenv:Envelope>
```

Resposta:

```xml
<SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/">
  <SOAP-ENV:Body>
    <ns2:GetBaseStationResponse xmlns:ns2="http://centimeterx.fiap.com/soap">
      <ns2:baseStation>
        <ns2:id>a0000000-0000-0000-0000-0000000000b1</ns2:id>
        <ns2:code>BRAZ</ns2:code>
        <ns2:name>Brasília IGS Station</ns2:name>
        <ns2:latitude>-15.9475</ns2:latitude>
        <ns2:longitude>-47.8779</ns2:longitude>
        <ns2:online>true</ns2:online>
        <ns2:constellation>GPS</ns2:constellation>
        <ns2:constellation>GALILEO</ns2:constellation>
        <ns2:lastProductUpdate>2026-05-26T14:00:00Z</ns2:lastProductUpdate>
      </ns2:baseStation>
    </ns2:GetBaseStationResponse>
  </SOAP-ENV:Body>
</SOAP-ENV:Envelope>
```

### ComputeCorrection (processamento)

Requisição:

```xml
<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/"
                  xmlns:gs="http://centimeterx.fiap.com/soap">
  <soapenv:Body>
    <gs:ComputeCorrectionRequest>
      <gs:roverId>2317501b-6338-4933-8d6e-542e72467355</gs:roverId>
      <gs:latitude>-15.85</gs:latitude>
      <gs:longitude>-47.92</gs:longitude>
    </gs:ComputeCorrectionRequest>
  </soapenv:Body>
</soapenv:Envelope>
```

Resposta:

```xml
<SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/">
  <SOAP-ENV:Body>
    <ns2:ComputeCorrectionResponse xmlns:ns2="http://centimeterx.fiap.com/soap">
      <ns2:session>
        <ns2:sessionId>fbcd6c64-6eba-4396-801a-58d5818ad716</ns2:sessionId>
        <ns2:roverId>2317501b-6338-4933-8d6e-542e72467355</ns2:roverId>
        <ns2:baseStationId>a0000000-0000-0000-0000-0000000000b1</ns2:baseStationId>
        <ns2:baseStationCode>BRAZ</ns2:baseStationCode>
        <ns2:constellation>GPS+GALILEO</ns2:constellation>
        <ns2:fixStatus>FLOAT</ns2:fixStatus>
        <ns2:horizontalAccuracyCm>5.2</ns2:horizontalAccuracyCm>
        <ns2:verticalAccuracyCm>8.8</ns2:verticalAccuracyCm>
        <ns2:satellitesUsed>12</ns2:satellitesUsed>
        <ns2:correctionSource>IGS_RAPID</ns2:correctionSource>
        <ns2:startedAt>2026-05-26T14:03:11Z</ns2:startedAt>
      </ns2:session>
    </ns2:ComputeCorrectionResponse>
  </SOAP-ENV:Body>
</SOAP-ENV:Envelope>
```

### ListBaseStations (consulta)

```xml
<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/"
                  xmlns:gs="http://centimeterx.fiap.com/soap">
  <soapenv:Body>
    <gs:ListBaseStationsRequest>
      <gs:onlineOnly>true</gs:onlineOnly>
    </gs:ListBaseStationsRequest>
  </soapenv:Body>
</soapenv:Envelope>
```

## Teste via cURL

```bash
curl -s -X POST http://localhost:8080/ws \
  -H 'Content-Type: text/xml' -H 'SOAPAction: ""' \
  --data '<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:gs="http://centimeterx.fiap.com/soap"><soapenv:Body><gs:GetBaseStationRequest><gs:code>BRAZ</gs:code></gs:GetBaseStationRequest></soapenv:Body></soapenv:Envelope>'
```

O teste automatizado [`SoapEndpointTest`](../src/test/java/com/fiap/centimeterx/SoapEndpointTest.java)
valida `GetBaseStation` (consulta) e `ComputeCorrection` (processamento) com `MockWebServiceClient`.
