package br.com.barberpro.controller.api;

import br.com.barberpro.controller.api.dto.AvaliacaoDTO;
import br.com.barberpro.controller.api.dto.NovaAvaliacaoDTO;
import br.com.barberpro.service.AvaliacaoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AvaliacaoApiController {
  private final AvaliacaoService avaliacoes;

  public AvaliacaoApiController(AvaliacaoService avaliacoes) {
    this.avaliacoes = avaliacoes;
  }

  /** RF19: avaliação pelo link, só depois do atendimento concluído. */
  @PostMapping("/api/agendamentos/{token}/avaliacao")
  @ResponseStatus(HttpStatus.CREATED)
  public AvaliacaoDTO avaliar(
      @PathVariable String token, @Valid @RequestBody NovaAvaliacaoDTO requisicao) {
    return AvaliacaoDTO.de(
        avaliacoes.registrar(token, requisicao.nota(), requisicao.comentario()));
  }
}
