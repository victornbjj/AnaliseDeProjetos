package br.com.barberpro.service;

import br.com.barberpro.database.repository.AgendamentoRepository;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RelatorioService {
  private final AgendamentoRepository appointmentRepository;

  public RelatorioService(AgendamentoRepository appointmentRepository) {
    this.appointmentRepository = appointmentRepository;
  }

  @Transactional(readOnly = true)
  public RelatorioResumo summarize(LocalDate start, LocalDate end) {
    return new RelatorioResumo(
        appointmentRepository.findAllByDataHoraBetweenOrderByDataHoraAsc(
            start.atStartOfDay(), end.plusDays(1).atStartOfDay().minusNanos(1)));
  }
}
