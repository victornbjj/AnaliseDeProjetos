package br.com.barberpro.service;

import br.com.barberpro.database.model.Agendamento;
import br.com.barberpro.database.repository.AgendamentoRepository;
import br.com.barberpro.enums.StatusAgendamento;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AgendamentoAdminService {
  private final AgendamentoRepository repository;

  public AgendamentoAdminService(AgendamentoRepository repository) {
    this.repository = repository;
  }

  @Transactional(readOnly = true)
  public List<Agendamento> findForDay(LocalDate date) {
    return repository.findAllByDataHoraBetweenOrderByDataHoraAsc(
        date.atStartOfDay(), date.plusDays(1).atStartOfDay().minusNanos(1));
  }

  @Transactional
  public void changeStatus(Long id, StatusAgendamento requestedStatus) {
    Agendamento appointment =
        repository.findById(id).orElseThrow(() -> new NoSuchElementException("Agendamento não encontrado."));
    switch (requestedStatus) {
      case CONCLUIDO -> {
        appointment.concluir();
        appointment.getRegistroFidelidade().incrementar();
      }
      case FALTA -> appointment.registrarFalta();
      case CANCELADO, CANCELADO_TARDIO -> appointment.cancelar();
      default -> throw new IllegalArgumentException("Status de agendamento inválido.");
    }
  }
}
