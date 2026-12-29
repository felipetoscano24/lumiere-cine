package com.uade.tpo.demo.entity;

public enum Rol {
    ADMIN,
    USER,
    // Visitante del portfolio: ve el panel y compra, pero no modifica nada (ver SecurityConfig).
    ADMIN_DEMO
}
