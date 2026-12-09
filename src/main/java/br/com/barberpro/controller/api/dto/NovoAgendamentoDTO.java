package br.com.barberpro.controller.api.dto;

import java.time.LocalDateTime;

/**
 * Sem barbeiroId, o sistema atribui um barbeiro livre. Nome, telefone e e-mail são validados pelo
 * AgendamentoService.Contato.
 */
public record NovoAgendamentoDTO(
    Long barbeiroId,
    Long servicoId,
    LocalDateTime dataHora,
    String nome,
    String telefone,
    String email) {}
