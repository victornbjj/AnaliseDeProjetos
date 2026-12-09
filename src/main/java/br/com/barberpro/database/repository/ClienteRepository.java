package br.com.barberpro.database.repository;

import br.com.barberpro.database.model.Cliente;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {
  List<Cliente> findAllByEmailIgnoreCase(String email);
  Optional<Cliente> findFirstByEmailIgnoreCase(String email);
}
