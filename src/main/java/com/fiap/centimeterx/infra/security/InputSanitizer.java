package com.fiap.centimeterx.infra.security;

import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

/**
 * Sanitização de campos de texto livre (ex.: descrição de ocorrência) contra XSS.
 * Faz trim e escapa entidades HTML, centralizando a defesa em um único ponto
 * (Cybersecurity, frente de validação de entrada).
 */
@Component
public class InputSanitizer {

    public String sanitize(String input) {
        if (input == null) {
            return null;
        }
        String trimmed = input.trim();
        if (trimmed.isEmpty()) {
            return trimmed;
        }
        return HtmlUtils.htmlEscape(trimmed);
    }
}
