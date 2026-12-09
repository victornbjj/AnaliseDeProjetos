package br.com.barberpro.controller.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalTime;

/** diaSemana: 1 = segunda ... 7 = domingo, igual ao HorarioTrabalho. */
public record BloqueioRecorrenteDTO(
    @NotNull(message = "informe o barbeiro") Long barbeiroId,
    @NotNull(message = "informe o dia da semana de 1 a 7")
        @Min(value = 1, message = "informe o dia da semana de 1 a 7")
        @Max(value = 7, message = "informe o dia da semana de 1 a 7")
        Integer diaSemana,
    LocalTime inicio,
    LocalTime fim) {}
