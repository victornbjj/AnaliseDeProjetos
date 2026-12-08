package br.com.barberpro.database.repository;

import br.com.barberpro.database.model.Agendamento;
import br.com.barberpro.enums.StatusAgendamento;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

public interface AgendamentoRepository extends JpaRepository<Agendamento, Long> {
  @EntityGraph(attributePaths = {"barbeiro", "servico", "cliente"})
  Optional<Agendamento> findByTokenAcesso(String tokenAcesso);

  boolean existsByBarbeiro_IdAndDataHora(Long barbeiroId, LocalDateTime dataHora);

  List<Agendamento> findAllByBarbeiro_IdAndDataHoraBetweenOrderByDataHoraAsc(
      Long barbeiroId, LocalDateTime inicio, LocalDateTime fim);

  @EntityGraph(attributePaths = {"barbeiro", "servico", "cliente"})
  List<Agendamento> findAllByDataHoraBetweenOrderByDataHoraAsc(
      LocalDateTime inicio, LocalDateTime fim);

  long countByCliente_EmailIgnoreCaseAndStatusAndDataHoraAfter(
      String email, StatusAgendamento status, LocalDateTime dataHora);
}
