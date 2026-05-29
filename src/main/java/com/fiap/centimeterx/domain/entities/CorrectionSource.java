package com.fiap.centimeterx.domain.entities;

/**
 * Fonte do produto GNSS usado na correção, em ordem decrescente de qualidade:
 * IGS_FINAL (produto final, mais preciso) > IGS_RAPID > IGS_ULTRA (ultra-rápido)
 * > BROADCAST (efemérides transmitidas, menos preciso).
 */
public enum CorrectionSource {
    IGS_FINAL,
    IGS_RAPID,
    IGS_ULTRA,
    BROADCAST
}
