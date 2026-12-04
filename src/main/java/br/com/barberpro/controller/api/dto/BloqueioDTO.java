package br.com.barberpro.controller.api.dto;

import br.com.barberpro.database.model.BloqueioHorario;
import br.com.barberpro.enums.TipoBloqueio;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Bloqueio PONTUAL traz data e hora de início e fim. Bloqueio RECORRENTE traz o dia da semana (1 =
 * segunda ... 7 = domingo) e só as horas, porque a data gravada no banco é apenas uma referência.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record BloqueioDTO(
    Long id,
    Long barbeiroId,
    TipoBloqueio tipo,
    LocalDateTime dataHoraInicio,
    LocalDateTime dataHoraFim,
    Integer diaSemana,
    LocalTime horaInicio,
    LocalTime horaFim) {

  public static BloqueioDTO de(BloqueioHorario bloqueio) {
    Long barbeiroId = bloqueio.getBarbeiro().getId();
    if (bloqueio.getTipo() == TipoBloqueio.RECORRENTE) {
      return new BloqueioDTO(
          bloqueio.getId(),
          barbeiroId,
          bloqueio.getTipo(),
          null,
          null,
          bloqueio.getDiaSemanaRecorrencia(),
          bloqueio.getDataHoraInicio().toLocalTime(),
          bloqueio.getDataHoraFim().toLocalTime());
    }
    return new BloqueioDTO(
        bloqueio.getId(),
        barbeiroId,
        bloqueio.getTipo(),
        bloqueio.getDataHoraInicio(),
        bloqueio.getDataHoraFim(),
        null,
        null,
        null);
  }
}
