package br.com.barberpro.service;

import br.com.barberpro.database.model.Agendamento;
import br.com.barberpro.database.model.Avaliacao;
import br.com.barberpro.database.repository.AgendamentoRepository;
import br.com.barberpro.database.repository.AvaliacaoRepository;
import br.com.barberpro.enums.StatusAgendamento;
import java.util.NoSuchElementException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AvaliacaoService {
  private final AgendamentoRepository agendamentos;
  private final AvaliacaoRepository avaliacoes;

  public AvaliacaoService(AgendamentoRepository agendamentos, AvaliacaoRepository avaliacoes) {
    this.agendamentos = agendamentos;
    this.avaliacoes = avaliacoes;
  }

  @Transactional
  public Avaliacao registrar(String token, int nota, String comentario) {
    if (nota < 1 || nota > 5 || (comentario != null && comentario.length() > 500)) {
      throw new IllegalArgumentException("Informe uma nota de 1 a 5 e um comentário de até 500 caracteres.");
    }
    Agendamento agendamento = agendamentos.bloquearPorToken(token)
        .orElseThrow(() -> new NoSuchElementException("Agendamento não encontrado."));
    if (agendamento.getStatus() != StatusAgendamento.CONCLUIDO) {
      throw new IllegalStateException("A avaliação só é permitida após a conclusão do atendimento.");
    }
    if (avaliacoes.existsByAgendamento_Id(agendamento.getId())) {
      throw new IllegalStateException("Este atendimento já foi avaliado.");
    }
    return avaliacoes.save(new Avaliacao(agendamento, nota, comentario));
  }
}
