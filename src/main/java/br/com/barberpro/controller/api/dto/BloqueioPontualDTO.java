package br.com.barberpro.controller.api.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public record BloqueioPontualDTO(
    @NotNull(message = "informe o barbeiro") Long barbeiroId,
    LocalDateTime inicio,
    LocalDateTime fim) {}
