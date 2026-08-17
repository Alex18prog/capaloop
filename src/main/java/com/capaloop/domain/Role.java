package com.capaloop.domain;

/**
 * Rol bajo el cual actua un usuario en una transicion concreta.
 * Una misma persona puede tener varios roles en el sistema, pero cada
 * transicion se solicita explicitamente bajo UN solo rol: el motor de
 * estados nunca infiere permisos a partir de un conjunto de roles.
 */
public enum Role {
    REPORTER,
    DEPARTMENT_OWNER,
    QUALITY_MANAGER,
    AUDITOR
}
