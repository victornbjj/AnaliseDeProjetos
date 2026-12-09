package br.com.barberpro.controller.api.dto;

import br.com.barberpro.database.model.Agendamento;
import br.com.barberpro.enums.StatusAgendamento;
import java.time.LocalDateTime;

/**
 * Visão do cliente, acessada pelo token do link (RF10). Não expõe e-mail nem telefone.
 *
 * @param dentroPrazoCancelamento true enquanto o agendamento está confirmado e faltam mais de 2
 *     horas: o cancelamento não é tardio e a remarcação é permitida.
 */
public record AgendamentoDTO(
    String token,
    LocalDateTime dataHora,
    StatusAgendamento status,
    BarbeiroResumoDTO barbeiro,
    ServicoDTO servico,
    String clienteNome,
    boolean dentroPrazoCancelamento) {

  public static AgendamentoDTO de(Agendamento agendamento) {
    return new AgendamentoDTO(
        agendamento.getTokenAcesso(),
        agendamento.getDataHora(),
        agendamento.getStatus(),
        BarbeiroResumoDTO.de(agendamento.getBarbeiro()),
        ServicoDTO.de(agendamento.getServico()),
        agendamento.getCliente().getNome(),
        agendamento.getStatus() == StatusAgendamento.CONFIRMADO
            && agendamento.estaDentroPrazoCancelamento());
  }
}
