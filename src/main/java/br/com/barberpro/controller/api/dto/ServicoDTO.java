package br.com.barberpro.controller.api.dto;

import br.com.barberpro.database.model.Servico;
import java.math.BigDecimal;

public record ServicoDTO(Long id, String nome, int duracaoMinutos, BigDecimal preco) {
  public static ServicoDTO de(Servico servico) {
    return new ServicoDTO(
        servico.getId(), servico.getNome(), servico.getDuracaoMinutos(), servico.getPreco());
  }
}
