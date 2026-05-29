package com.fiap.centimeterx.domain.entities;

/**
 * Papéis de acesso (RBAC). ADMIN administra estações-base e o ingestor de
 * produtos GNSS; USER é o operador de campo, dono dos rovers.
 */
public enum UserRole {
    USER,
    ADMIN
}
