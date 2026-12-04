package br.com.barberpro.controller.api.dto;

import br.com.barberpro.database.model.Avaliacao;
import java.time.LocalDateTime;

public record AvaliacaoDTO(Long id, int nota, String comentario, LocalDateTime dataAvaliacao) {
  public static AvaliacaoDTO de(Avaliacao avaliacao) {
    return new AvaliacaoDTO(
        avaliacao.getId(),
        avaliacao.getNota(),
        avaliacao.getComentario(),
        avaliacao.getDataAvaliacao());
  }
}
