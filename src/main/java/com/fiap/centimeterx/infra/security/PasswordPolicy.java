package com.fiap.centimeterx.infra.security;

import com.fiap.centimeterx.infra.errors.exceptions.BusinessRuleException;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Política de senha (Cybersecurity, frente de controle de acesso): mínimo de 8
 * caracteres e rejeição de senhas comuns/vazadas. Aplicada no cadastro.
 *
 * Observação: o contrato cita "≥ 6" no nível de campo, mas a seção de Requisitos
 * de Segurança (definição de pronto) exige "≥ 8" e rejeição de senhas comuns.
 * Adota-se o requisito mais forte.
 */
@Component
public class PasswordPolicy {

    private static final int MIN_LENGTH = 8;

    /** Lista curta de senhas notoriamente vazadas/comuns (amostra ilustrativa). */
    private static final Set<String> COMMON_PASSWORDS = Set.of(
            "12345678", "123456789", "senha123", "password", "password1", "qwertyui",
            "11111111", "00000000", "abc12345", "123123123", "iloveyou", "admin123",
            "12345678910", "senhasenha", "123mudar", "trocar123"
    );

    public void validate(String rawPassword) {
        if (rawPassword == null || rawPassword.length() < MIN_LENGTH) {
            throw new BusinessRuleException("A senha deve ter pelo menos " + MIN_LENGTH + " caracteres.");
        }
        if (COMMON_PASSWORDS.contains(rawPassword.toLowerCase())) {
            throw new BusinessRuleException("Senha muito comum. Escolha uma senha mais forte.");
        }
    }
}
