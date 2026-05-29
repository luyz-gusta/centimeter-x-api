package com.fiap.centimeterx.domain.entities;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Arrays;
import java.util.List;

/**
 * Converte uma lista de strings (ex.: constelações GNSS suportadas pela estação)
 * em uma única coluna VARCHAR separada por vírgulas. Evita uma tabela de junção
 * e mantém o DDL portável entre H2 e PostgreSQL.
 */
@Converter
public class StringListConverter implements AttributeConverter<List<String>, String> {

    private static final String SEP = ",";

    @Override
    public String convertToDatabaseColumn(List<String> attribute) {
        if (attribute == null || attribute.isEmpty()) {
            return "";
        }
        return String.join(SEP, attribute);
    }

    @Override
    public List<String> convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return List.of();
        }
        return Arrays.stream(dbData.split(SEP))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
