package br.com.barberpro.database.repository;

import br.com.barberpro.database.model.Barbeiro;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BarbeiroRepository extends JpaRepository<Barbeiro, Long> {
  @Override
  @EntityGraph(attributePaths = { "servicos", "horariosTrabalho" })
  List<Barbeiro> findAll();

  boolean existsByNomeUsuario(String nomeUsuario);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select b from Barbeiro b order by b.id")
  List<Barbeiro> bloquearParaReserva();

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select b from Barbeiro b where b.id = :id")
  Optional<Barbeiro> bloquearPorId(@Param("id") Long id);
}
