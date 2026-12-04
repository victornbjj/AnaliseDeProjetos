package br.com.barberpro.controller.api.dto;

import jakarta.validation.constraints.NotNull;

/** Nota de 1 a 5 e comentário de até 500 caracteres são validados pelo AvaliacaoService. */
public record NovaAvaliacaoDTO(
    @NotNull(message = "informe uma nota de 1 a 5") Integer nota, String comentario) {}
