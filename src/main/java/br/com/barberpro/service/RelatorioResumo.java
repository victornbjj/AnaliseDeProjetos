package br.com.barberpro.service;

import br.com.barberpro.database.model.Agendamento;
import br.com.barberpro.enums.StatusAgendamento;
import java.math.BigDecimal;
import java.util.List;

public class RelatorioResumo {
  private final List<Agendamento> appointments;
  private final long total;
  private final long confirmed;
  private final long completed;
  private final long cancelled;
  private final long noShow;
  private final BigDecimal revenue;

  public RelatorioResumo(List<Agendamento> appointments) {
    this.appointments = List.copyOf(appointments);
    total = appointments.size();
    confirmed = appointments.stream().filter(item -> item.getStatus() == StatusAgendamento.CONFIRMADO).count();
    completed = appointments.stream().filter(item -> item.getStatus() == StatusAgendamento.CONCLUIDO).count();
    cancelled =
        appointments.stream()
            .filter(
                item ->
                    item.getStatus() == StatusAgendamento.CANCELADO
                        || item.getStatus() == StatusAgendamento.CANCELADO_TARDIO)
            .count();
    noShow = appointments.stream().filter(item -> item.getStatus() == StatusAgendamento.FALTA).count();
    revenue =
        appointments.stream()
            .filter(item -> item.getStatus() == StatusAgendamento.CONCLUIDO)
            .map(item -> item.getServico().getPreco())
            .reduce(BigDecimal.ZERO, BigDecimal::add);
  }

  public List<Agendamento> getAppointments() {
    return appointments;
  }

  public long getTotal() {
    return total;
  }

  public long getConfirmed() {
    return confirmed;
  }

  public long getCompleted() {
    return completed;
  }

  public long getCancelled() {
    return cancelled;
  }

  public long getNoShow() {
    return noShow;
  }

  public BigDecimal getRevenue() {
    return revenue;
  }
}
