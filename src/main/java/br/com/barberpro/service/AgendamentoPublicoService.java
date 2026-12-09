package br.com.barberpro.service;

import br.com.barberpro.controller.form.AppointmentForm;
import br.com.barberpro.database.model.Agendamento;
import br.com.barberpro.database.model.Barbeiro;
import br.com.barberpro.database.model.Cliente;
import br.com.barberpro.database.model.HorarioTrabalho;
import br.com.barberpro.database.model.RegistroFidelidade;
import br.com.barberpro.database.model.Servico;
import br.com.barberpro.database.repository.AgendamentoRepository;
import br.com.barberpro.database.repository.BarbeiroRepository;
import br.com.barberpro.database.repository.BloqueioHorarioRepository;
import br.com.barberpro.database.repository.ClienteRepository;
import br.com.barberpro.database.repository.RegistroFidelidadeRepository;
import br.com.barberpro.database.repository.ServicoRepository;
import br.com.barberpro.enums.TipoBloqueio;
import br.com.barberpro.enums.StatusAgendamento;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AgendamentoPublicoService {
  private final BarbeiroRepository barbeiroRepository;
  private final ServicoRepository servicoRepository;
  private final AgendamentoRepository agendamentoRepository;
  private final BloqueioHorarioRepository bloqueioRepository;
  private final ClienteRepository clienteRepository;
  private final RegistroFidelidadeRepository fidelidadeRepository;

  public AgendamentoPublicoService(
      BarbeiroRepository barbeiroRepository,
      ServicoRepository servicoRepository,
      AgendamentoRepository agendamentoRepository,
      BloqueioHorarioRepository bloqueioRepository,
      ClienteRepository clienteRepository,
      RegistroFidelidadeRepository fidelidadeRepository) {
    this.barbeiroRepository = barbeiroRepository;
    this.servicoRepository = servicoRepository;
    this.agendamentoRepository = agendamentoRepository;
    this.bloqueioRepository = bloqueioRepository;
    this.clienteRepository = clienteRepository;
    this.fidelidadeRepository = fidelidadeRepository;
  }

  @Transactional(readOnly = true)
  public List<LocalTime> availableTimes(Long barberId, Long serviceId, LocalDate date) {
    if (barberId == null || serviceId == null || date == null) return List.of();
    Barbeiro barber =
        barbeiroRepository
            .findById(barberId)
            .orElseThrow(() -> new NoSuchElementException("Barbeiro não encontrado."));
    Servico service =
        servicoRepository
            .findById(serviceId)
            .filter(Servico::isAtivo)
            .orElseThrow(() -> new NoSuchElementException("Serviço não encontrado ou inativo."));
    if (barber.getServicos().stream().noneMatch(item -> item.getId().equals(serviceId)))
      throw new IllegalArgumentException("Este barbeiro não oferece o serviço selecionado.");
    if (date.isBefore(LocalDate.now())) return List.of();

    int weekday = date.getDayOfWeek().getValue();
    HorarioTrabalho schedule =
        barber.getHorariosTrabalho().stream()
            .filter(item -> item.getDiaSemana() == weekday)
            .findFirst()
            .orElse(null);
    if (schedule == null) return List.of();

    LocalDateTime dayStart = date.atStartOfDay();
    LocalDateTime dayEnd = date.plusDays(1).atStartOfDay();
    List<Agendamento> appointments =
        agendamentoRepository.findAllByDataHoraBetweenOrderByDataHoraAsc(dayStart, dayEnd);
    List<LocalTime> available = new ArrayList<>();
    for (LocalTime start = schedule.getHorarioInicio();
        !start.plusMinutes(service.getDuracaoMinutos()).isAfter(schedule.getHoraFim());
        start = start.plusMinutes(15)) {
      LocalDateTime startAt = LocalDateTime.of(date, start);
      LocalDateTime endAt = startAt.plusMinutes(service.getDuracaoMinutos());
      if (!startAt.isAfter(LocalDateTime.now())) continue;
      if (overlapsLunch(schedule, start, endAt.toLocalTime())) continue;
      if (hasPointBlock(barberId, startAt, endAt)) continue;
      if (hasRecurringBlock(barberId, weekday, start, endAt.toLocalTime())) continue;
      if (appointments.stream().anyMatch(appointment -> overlaps(appointment, startAt, endAt))) continue;
      available.add(start);
    }
    return available;
  }

  @Transactional
  public Agendamento book(AppointmentForm form) {
    if (!availableTimes(form.getBarberId(), form.getServiceId(), form.getDate()).contains(form.getTime()))
      throw new IllegalArgumentException("O horário selecionado não está mais disponível. Atualize os horários.");
    Barbeiro barber = barbeiroRepository.findById(form.getBarberId()).orElseThrow();
    Servico service = servicoRepository.findById(form.getServiceId()).orElseThrow();
    String email = form.getEmail().trim().toLowerCase(Locale.ROOT);
    Cliente client =
        clienteRepository
            .findFirstByEmailIgnoreCase(email)
            .orElseGet(
                () ->
                    clienteRepository.save(
                        new Cliente(form.getName().trim(), null, null, email)));
    RegistroFidelidade loyalty =
        fidelidadeRepository
            .findByEmailIgnoreCase(email)
            .orElseGet(() -> fidelidadeRepository.save(new RegistroFidelidade(email)));
    Agendamento appointment =
        new Agendamento(
            barber,
            service,
            client,
            loyalty,
            LocalDateTime.of(form.getDate(), form.getTime()),
            form.getPhone().trim());
    appointment.confirmar();
    return agendamentoRepository.save(appointment);
  }

  @Transactional(readOnly = true)
  public Agendamento findByToken(String token) {
    return agendamentoRepository
        .findByTokenAcesso(token)
        .orElseThrow(() -> new NoSuchElementException("Agendamento não encontrado."));
  }

  private boolean overlapsLunch(HorarioTrabalho schedule, LocalTime start, LocalTime end) {
    return schedule.getInicioAlmoco() != null
        && start.isBefore(schedule.getFimAlmoco())
        && end.isAfter(schedule.getInicioAlmoco());
  }

  private boolean hasPointBlock(Long barberId, LocalDateTime start, LocalDateTime end) {
    return !bloqueioRepository
        .findAllByBarbeiro_IdAndTipoAndDataHoraInicioLessThanAndDataHoraFimGreaterThan(
            barberId, TipoBloqueio.PONTUAL, end, start)
        .isEmpty();
  }

  private boolean hasRecurringBlock(Long barberId, int weekday, LocalTime start, LocalTime end) {
    return bloqueioRepository
        .findAllByBarbeiro_IdAndTipoAndDiaSemanaRecorrencia(
            barberId, TipoBloqueio.RECORRENTE, weekday)
        .stream()
        .anyMatch(
            block ->
                start.isBefore(block.getDataHoraFim().toLocalTime())
                    && end.isAfter(block.getDataHoraInicio().toLocalTime()));
  }

  private boolean overlaps(Agendamento appointment, LocalDateTime start, LocalDateTime end) {
    if (appointment.getStatus() != StatusAgendamento.CONFIRMADO) return false;
    LocalDateTime appointmentEnd =
        appointment.getDataHora().plusMinutes(appointment.getServico().getDuracaoMinutos());
    return appointment.getDataHora().isBefore(end) && appointmentEnd.isAfter(start);
  }
}
