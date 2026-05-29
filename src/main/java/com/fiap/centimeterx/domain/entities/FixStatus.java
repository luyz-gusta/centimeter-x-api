package com.fiap.centimeterx.domain.entities;

/**
 * Qualidade do "fix" GNSS resultante da correção.
 * FIX: ambiguidades resolvidas, precisão centimétrica.
 * FLOAT: solução flutuante, precisão decimétrica.
 * SINGLE: posição autônoma sem correção, precisão métrica.
 */
public enum FixStatus {
    FIX,
    FLOAT,
    SINGLE
}
