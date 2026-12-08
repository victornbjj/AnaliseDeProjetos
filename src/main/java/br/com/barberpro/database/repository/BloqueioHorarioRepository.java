package br.com.barberpro.database.repository;

import br.com.barberpro.database.model.BloqueioHorario;
import br.com.barberpro.enums.TipoBloqueio;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BloqueioHorarioRepository extends JpaRepository<BloqueioHorario, Long> {
  @EntityGraph(attributePaths = "barbeiro")
  List<BloqueioHorario> findAllByOrderByDataHoraInicioAsc();

  List<BloqueioHorario>
      findAllByBarbeiro_IdAndTipoAndDataHoraInicioLessThanAndDataHoraFimGreaterThan(
          Long barbeiroId,
          TipoBloqueio tipo,
          LocalDateTime fim,
          LocalDateTime inicio);

  List<BloqueioHorario> findAllByBarbeiro_IdAndTipoAndDiaSemanaRecorrencia(
      Long barbeiroId, TipoBloqueio tipo, Integer diaSemanaRecorrencia);
}
