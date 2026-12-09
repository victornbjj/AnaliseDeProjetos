package br.com.barberpro.database.repository;

import br.com.barberpro.database.model.RegistroFidelidade;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RegistroFidelidadeRepository extends JpaRepository<RegistroFidelidade, String> {
  Optional<RegistroFidelidade> findByEmailIgnoreCase(String email);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select r from RegistroFidelidade r where r.email = :email")
  Optional<RegistroFidelidade> bloquearPorEmail(@Param("email") String email);
}
