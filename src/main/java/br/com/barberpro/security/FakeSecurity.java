package br.com.barberpro.security;

import br.com.barberpro.database.repository.BarbeiroRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Verificação administrativa simplificada, conforme a decisão da equipe em 02/12/2026.
 * Consulta apenas se já existe um barbeiro com o nome de usuário informado.
 * Não valida senha, não abre sessão e não usa Spring Security nem JWT.
 */
@Service
public class FakeSecurity {
  private final BarbeiroRepository barbeiroRepository;

  public FakeSecurity(BarbeiroRepository barbeiroRepository) {
    this.barbeiroRepository = barbeiroRepository;
  }

  @Transactional(readOnly = true)
  public boolean usuarioExiste(String nomeUsuario) {
    if (nomeUsuario == null || nomeUsuario.isBlank()) {
      return false;
    }
    return barbeiroRepository.existsByNomeUsuario(nomeUsuario.trim());
  }
}
