package br.com.barberpro.controller.api;

import br.com.barberpro.controller.api.dto.AgendaItemDTO;
import br.com.barberpro.controller.api.dto.AgendamentoDTO;
import br.com.barberpro.controller.api.dto.NovoAgendamentoDTO;
import br.com.barberpro.controller.api.dto.RemarcacaoDTO;
import br.com.barberpro.database.model.Agendamento;
import br.com.barberpro.service.AgendamentoService;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api")
public class AgendamentoApiController {
  private final AgendamentoService agendamentos;

  public AgendamentoApiController(AgendamentoService agendamentos) {
    this.agendamentos = agendamentos;
  }

  // ---- Cliente (sem login, identificado pelo token do link) ----

  /** RF05/RF06: reserva. Sem barbeiroId, o sistema atribui um barbeiro livre. */
  @PostMapping("/agendamentos")
  public ResponseEntity<AgendamentoDTO> reservar(@RequestBody NovoAgendamentoDTO requisicao) {
    Agendamento agendamento =
        agendamentos.reservar(
            requisicao.barbeiroId(),
            requisicao.servicoId(),
            requisicao.dataHora(),
            new AgendamentoService.Contato(
                requisicao.nome(), requisicao.telefone(), requisicao.email()));
    URI local =
        ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{token}")
            .buildAndExpand(agendamento.getTokenAcesso())
            .toUri();
    return ResponseEntity.created(local).body(AgendamentoDTO.de(agendamento));
  }

  /** RF10: consulta de status pelo link. */
  @GetMapping("/agendamentos/{token}")
  public AgendamentoDTO consultar(@PathVariable String token) {
    return AgendamentoDTO.de(agendamentos.consultar(token));
  }

  /** RF08: com menos de 2 horas de antecedência, vira CANCELADO_TARDIO. */
  @PostMapping("/agendamentos/{token}/cancelar")
  public AgendamentoDTO cancelar(@PathVariable String token) {
    agendamentos.cancelar(token);
    return consultar(token);
  }

  /** RF09: remarcação, permitida até 2 horas antes do horário. */
  @PostMapping("/agendamentos/{token}/remarcar")
  public AgendamentoDTO remarcar(
      @PathVariable String token, @RequestBody RemarcacaoDTO requisicao) {
    agendamentos.remarcar(token, requisicao.novoHorario());
    return consultar(token);
  }

  // ---- Administração ----

  /** RF16: agenda do período (fim opcional, padrão = só o dia de início). */
  @GetMapping("/admin/agenda")
  public List<AgendaItemDTO> agenda(
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate fim,
      @RequestParam(required = false) Long barbeiroId) {
    return agendamentos.listarAgenda(barbeiroId, inicio, fim == null ? inicio : fim).stream()
        .map(AgendaItemDTO::de)
        .toList();
  }

  @PostMapping("/admin/agendamentos/{id}/concluir")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void concluir(@PathVariable Long id) {
    agendamentos.concluir(id);
  }

  @PostMapping("/admin/agendamentos/{id}/falta")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void registrarFalta(@PathVariable Long id) {
    agendamentos.registrarFalta(id);
  }
}
