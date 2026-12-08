package br.com.barberpro.service;

import br.com.barberpro.controller.form.BlockForm;
import br.com.barberpro.database.model.Barbeiro;
import br.com.barberpro.database.model.BloqueioHorario;
import br.com.barberpro.database.repository.BarbeiroRepository;
import br.com.barberpro.database.repository.BloqueioHorarioRepository;
import br.com.barberpro.enums.TipoBloqueio;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BloqueioHorarioService {
  private final BloqueioHorarioRepository bloqueioRepository;
  private final BarbeiroRepository barbeiroRepository;

  public BloqueioHorarioService(
      BloqueioHorarioRepository bloqueioRepository, BarbeiroRepository barbeiroRepository) {
    this.bloqueioRepository = bloqueioRepository;
    this.barbeiroRepository = barbeiroRepository;
  }

  @Transactional(readOnly = true)
  public List<BloqueioHorario> findAll() {
    return bloqueioRepository.findAllByOrderByDataHoraInicioAsc();
  }

  @Transactional
  public BloqueioHorario create(BlockForm form) {
    Barbeiro barbeiro =
        barbeiroRepository
            .findById(form.getBarberId())
            .orElseThrow(() -> new NoSuchElementException("Barbeiro não encontrado."));
    boolean recurring = form.getType() == TipoBloqueio.RECORRENTE;
    LocalDate date = recurring ? LocalDate.of(2000, 1, 3) : form.getDate();
    int weekday =
        recurring
            ? java.time.DayOfWeek.valueOf(form.getDayOfWeek().name()).getValue()
            : 0;
    return bloqueioRepository.save(
        new BloqueioHorario(
            barbeiro,
            form.getType(),
            LocalDateTime.of(date, form.getStartTime()),
            LocalDateTime.of(date, form.getEndTime()),
            recurring ? weekday : null));
  }

  @Transactional
  public void delete(Long id) {
    BloqueioHorario block =
        bloqueioRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Bloqueio não encontrado."));
    bloqueioRepository.delete(block);
  }
}
