package br.com.barberpro.controller.api;

import br.com.barberpro.service.DisponibilidadeService;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DisponibilidadeApiController {
  private final DisponibilidadeService disponibilidade;

  public DisponibilidadeApiController(DisponibilidadeService disponibilidade) {
    this.disponibilidade = disponibilidade;
  }

  /**
   * RF04: horários livres do dia para o serviço. Sem barbeiroId ("qualquer disponível"), junta os
   * horários de todos os barbeiros que executam o serviço.
   */
  @GetMapping("/api/horarios")
  public List<LocalTime> listar(
      @RequestParam Long servicoId,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
      @RequestParam(required = false) Long barbeiroId) {
    return disponibilidade.listarHorarios(barbeiroId, servicoId, data);
  }
}
