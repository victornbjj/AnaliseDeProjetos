package br.com.barberpro.service;

import br.com.barberpro.controller.form.ServiceForm;
import br.com.barberpro.database.model.Servico;
import br.com.barberpro.database.repository.ServicoRepository;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ServicoAdminService {
  private final ServicoRepository repository;

  public ServicoAdminService(ServicoRepository repository) {
    this.repository = repository;
  }

  @Transactional(readOnly = true)
  public List<Servico> findAll() {
    return repository.findAllByOrderByIdAsc();
  }

  @Transactional(readOnly = true)
  public ServiceForm formFor(Long id) {
    Servico service = findService(id);
    ServiceForm form = new ServiceForm();
    form.setName(service.getNome());
    form.setDurationMinutes(service.getDuracaoMinutos());
    form.setPrice(service.getPreco());
    form.setActive(service.isAtivo());
    return form;
  }

  @Transactional
  public Servico create(ServiceForm form) {
    return repository.save(
        new Servico(
            form.getName().trim(),
            form.getDurationMinutes(),
            form.getPrice()));
  }

  @Transactional
  public Servico update(Long id, ServiceForm form) {
    Servico service = findService(id);
    service.atualizar(
        form.getName().trim(),
        form.getDurationMinutes(),
        form.getPrice(),
        form.isActive());
    return repository.save(service);
  }

  @Transactional
  public void toggleActive(Long id) {
    Servico service = findService(id);
    service.alternarAtivo();
  }

  private Servico findService(Long id) {
    return repository.findById(id).orElseThrow(() -> new NoSuchElementException("Serviço não encontrado."));
  }
}
