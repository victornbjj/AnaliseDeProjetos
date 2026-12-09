package br.com.barberpro.service;

import br.com.barberpro.database.model.Servico;
import br.com.barberpro.database.repository.BarbeiroRepository;
import br.com.barberpro.database.repository.ServicoRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CatalogoService {
  private final ServicoRepository servicos;
  private final BarbeiroRepository barbeiros;

  public CatalogoService(ServicoRepository servicos, BarbeiroRepository barbeiros) {
    this.servicos = servicos;
    this.barbeiros = barbeiros;
  }

  /** Sem ID de barbeiro, lista todo o catálogo ativo. */
  public List<Servico> listarAtivos(Long barbeiroId) {
    if (barbeiroId == null) {
      return servicos.findAllByAtivoTrueOrderByIdAsc();
    }
    return barbeiros.findById(barbeiroId)
        .orElseThrow(() -> new NoSuchElementException("Barbeiro não encontrado."))
        .getServicos().stream()
        .filter(Servico::isAtivo)
        .sorted(Comparator.comparing(Servico::getId))
        .toList();
  }

  @Transactional
  public Servico cadastrar(String nome, int duracaoMinutos, BigDecimal preco) {
    if (nome == null || nome.isBlank() || nome.strip().length() > 60) {
      throw new IllegalArgumentException("Informe um nome de serviço com até 60 caracteres.");
    }
    if (duracaoMinutos <= 0 || duracaoMinutos % 15 != 0) {
      throw new IllegalArgumentException("A duração deve ser um múltiplo positivo de 15 minutos.");
    }
    if (preco == null || preco.signum() <= 0 || preco.compareTo(new BigDecimal("999999.99")) > 0
        || preco.stripTrailingZeros().scale() > 2) {
      throw new IllegalArgumentException("Informe um preço positivo com até duas casas decimais.");
    }
    return servicos.save(new Servico(nome.strip(), duracaoMinutos,
        preco.setScale(2, RoundingMode.UNNECESSARY)));
  }

  @Transactional
  public void inativar(Long id) {
    servicos.findById(id)
        .orElseThrow(() -> new NoSuchElementException("Serviço não encontrado."))
        .inativar();
  }
}
