package br.com.barberpro.database.repository;

import br.com.barberpro.database.model.Agendamento;
import br.com.barberpro.enums.StatusAgendamento;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select a from Agendamento a where a.tokenAcesso = :token")
  Optional<Agendamento> bloquearPorToken(@Param("token") String token);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select a from Agendamento a where a.id = :id")
  Optional<Agendamento> bloquearPorId(@Param("id") Long id);

  @EntityGraph(attributePaths = "servico")
  List<Agendamento> findAllByBarbeiro_IdAndStatusAndDataHoraGreaterThanEqualAndDataHoraLessThan(
      Long barbeiroId, StatusAgendamento status, LocalDateTime inicio, LocalDateTime fim);

  @EntityGraph(attributePaths = {"barbeiro", "servico", "cliente"})
  @Query("""
      select a from Agendamento a
      where (:barbeiroId is null or a.barbeiro.id = :barbeiroId)
        and a.dataHora >= :inicio and a.dataHora < :fim
      order by a.dataHora, a.id
      """)
  List<Agendamento> listarAgenda(@Param("barbeiroId") Long barbeiroId,
      @Param("inicio") LocalDateTime inicio, @Param("fim") LocalDateTime fim);
}
