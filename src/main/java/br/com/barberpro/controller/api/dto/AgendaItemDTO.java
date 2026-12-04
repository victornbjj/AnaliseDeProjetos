package br.com.barberpro.controller.api.dto;

import br.com.barberpro.database.model.Agendamento;
import br.com.barberpro.enums.StatusAgendamento;
import java.time.LocalDateTime;

/** Linha da agenda administrativa (RF16): mostra nome e telefone do cliente, sem o token. */
public record AgendaItemDTO(
    Long id,
    LocalDateTime dataHora,
    StatusAgendamento status,
    BarbeiroResumoDTO barbeiro,
    ServicoDTO servico,
    String clienteNome,
    String telefoneCliente) {

  public static AgendaItemDTO de(Agendamento agendamento) {
    return new AgendaItemDTO(
        agendamento.getId(),
        agendamento.getDataHora(),
        agendamento.getStatus(),
        BarbeiroResumoDTO.de(agendamento.getBarbeiro()),
        ServicoDTO.de(agendamento.getServico()),
        agendamento.getCliente().getNome(),
        agendamento.getTelefoneCliente());
  }
}
