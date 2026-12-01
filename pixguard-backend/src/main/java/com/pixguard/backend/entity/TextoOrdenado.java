package com.pixguard.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class TextoOrdenado {

    @Column(name = "ordem", nullable = false)
    private Short ordem;

    @Column(name = "texto", nullable = false, length = 500)
    private String texto;

    protected TextoOrdenado() {
    }

    public Short getOrdem() {
        return ordem;
    }

    public String getTexto() {
        return texto;
    }

    public TextoOrdenado(short ordem, String texto) {
        this.ordem = ordem;
        this.texto = texto.trim();
    }

}
