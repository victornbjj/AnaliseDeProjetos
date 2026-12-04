package br.com.barberpro.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.barberpro.database.model.Barbeiro;
import br.com.barberpro.database.repository.BarbeiroRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.util.ReflectionTestUtils;

@SpringBootTest
class FakeSecurityTest {
  @Autowired FakeSecurity fakeSecurity;
  @Autowired BarbeiroRepository barbeiroRepository;

  @BeforeEach
  void clearBarbers() {
    barbeiroRepository.deleteAll();
  }

  @Test
  void usuarioInexistenteOuEmBrancoNaoPassa() {
    assertFalse(fakeSecurity.usuarioExiste("inexistente"));
    assertFalse(fakeSecurity.usuarioExiste(null));
    assertFalse(fakeSecurity.usuarioExiste("   "));
  }

  @Test
  void usuarioCadastradoNoBancoPassa() {
    Barbeiro barbeiro = new Barbeiro("João da Silva", null);
    ReflectionTestUtils.setField(barbeiro, "nomeUsuario", "joao");
    barbeiroRepository.save(barbeiro);

    assertTrue(fakeSecurity.usuarioExiste("joao"));
    assertTrue(fakeSecurity.usuarioExiste("  joao  "));
    assertFalse(fakeSecurity.usuarioExiste("outro"));
  }
}
