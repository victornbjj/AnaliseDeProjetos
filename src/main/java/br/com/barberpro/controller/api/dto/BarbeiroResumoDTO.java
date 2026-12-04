package br.com.barberpro.controller.api.dto;

import br.com.barberpro.database.model.Barbeiro;

public record BarbeiroResumoDTO(Long id, String nome) {
  public static BarbeiroResumoDTO de(Barbeiro barbeiro) {
    return new BarbeiroResumoDTO(barbeiro.getId(), barbeiro.getNome());
  }
}
