package br.com.barberpro.service;

import static br.com.barberpro.enums.StatusAgendamento.CONFIRMADO;

import br.com.barberpro.database.model.Agendamento;
import br.com.barberpro.database.model.Barbeiro;
import br.com.barberpro.database.model.HorarioTrabalho;
import br.com.barberpro.database.model.Servico;
import br.com.barberpro.database.repository.AgendamentoRepository;
import br.com.barberpro.database.repository.BarbeiroRepository;
import br.com.barberpro.database.repository.BloqueioHorarioRepository;
import br.com.barberpro.database.repository.HorarioTrabalhoRepository;
import br.com.barberpro.database.repository.ServicoRepository;
import br.com.barberpro.enums.TipoBloqueio;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DisponibilidadeService {
  private static final int INTERVALO_MINUTOS = 5;
  private static final int GRADE_MINUTOS = 15;

  private final BarbeiroRepository barbeiros;
  private final ServicoRepository servicos;
  private final HorarioTrabalhoRepository expedientes;
  private final BloqueioHorarioRepository bloqueios;
  private final AgendamentoRepository agendamentos;

  public DisponibilidadeService(BarbeiroRepository barbeiros, ServicoRepository servicos,
      HorarioTrabalhoRepository expedientes, BloqueioHorarioRepository bloqueios,
      AgendamentoRepository agendamentos) {
    this.barbeiros = barbeiros;
    this.servicos = servicos;
    this.expedientes = expedientes;
    this.bloqueios = bloqueios;
    this.agendamentos = agendamentos;
  }

  /** Sem ID de barbeiro, retorna a união dos horários dos profissionais habilitados. */
  public List<LocalTime> listarHorarios(Long barbeiroId, Long servicoId, LocalDate data) {
    if (data == null) {
      throw new IllegalArgumentException("Informe a data do atendimento.");
    }
    Servico servico = buscarServicoAtivo(servicoId);
    List<Barbeiro> profissionais = barbeiroId == null ? barbeiros.findAll() : List.of(
        barbeiros.findById(barbeiroId)
            .orElseThrow(() -> new NoSuchElementException("Barbeiro não encontrado.")));
    LocalDateTime agora = LocalDateTime.now();
    return profissionais.stream()
        .flatMap(barbeiro -> horarios(barbeiro, servico, data, agora, null))
        .distinct()
        .sorted()
        .toList();
  }

  Servico buscarServicoAtivo(Long id) {
    if (id == null) {
      throw new IllegalArgumentException("Informe o serviço do atendimento.");
    }
    return servicos.findById(id)
        .filter(Servico::isAtivo)
        .orElseThrow(() -> new NoSuchElementException("Serviço ativo não encontrado."));
  }

  boolean estaDisponivel(Barbeiro barbeiro, Servico servico, LocalDateTime inicio,
      LocalDateTime agora, Long ignorarAgendamentoId) {
    return horarios(barbeiro, servico, inicio.toLocalDate(), agora, ignorarAgendamentoId)
        .anyMatch(inicio.toLocalTime()::equals);
  }

  private Stream<LocalTime> horarios(Barbeiro barbeiro, Servico servico, LocalDate data,
      LocalDateTime agora, Long ignorarAgendamentoId) {
    if (!servico.isAtivo() || data.isBefore(agora.toLocalDate())
        || barbeiro.getServicos().stream().noneMatch(s -> s.getId().equals(servico.getId()))) {
      return Stream.empty();
    }
    int dia = data.getDayOfWeek().getValue();
    return expedientes.findByBarbeiro_IdAndDiaSemana(barbeiro.getId(), dia)
        .map(expediente -> horariosDoExpediente(barbeiro.getId(), servico.getDuracaoMinutos(),
            data, agora, expediente, ignorarAgendamentoId))
        .orElseGet(Stream::empty);
  }

  private Stream<LocalTime> horariosDoExpediente(Long barbeiroId, int duracao, LocalDate data,
      LocalDateTime agora, HorarioTrabalho expediente, Long ignorarAgendamentoId) {
    LocalDateTime abertura = data.atTime(expediente.getHorarioInicio());
    LocalDateTime fechamento = data.atTime(expediente.getHoraFim());
    List<Intervalo> indisponiveis = intervalosIndisponiveis(barbeiroId, data, ignorarAgendamentoId);
    if (expediente.getInicioAlmoco() != null && expediente.getFimAlmoco() != null) {
      indisponiveis.add(new Intervalo(data.atTime(expediente.getInicioAlmoco()),
          data.atTime(expediente.getFimAlmoco())));
    }
    LocalDateTime inicioDia = data.atStartOfDay();
    return Stream.iterate(inicioDia, inicio -> inicio.isBefore(fechamento),
            inicio -> inicio.plusMinutes(GRADE_MINUTOS))
        .filter(inicio -> !inicio.isBefore(abertura) && inicio.isAfter(agora))
        .filter(inicio -> {
          LocalDateTime fim = inicio.plusMinutes(duracao);
          return !fim.isAfter(fechamento)
              && indisponiveis.stream().noneMatch(intervalo -> intervalo.sobrepoe(inicio, fim));
        })
        .map(LocalDateTime::toLocalTime);
  }

  private List<Intervalo> intervalosIndisponiveis(
      Long barbeiroId, LocalDate data, Long ignorarAgendamentoId) {
    LocalDateTime inicioDia = data.atStartOfDay();
    LocalDateTime fimDia = inicioDia.plusDays(1);
    List<Intervalo> intervalos = new ArrayList<>();
    for (Agendamento agendamento :
        agendamentos.findAllByBarbeiro_IdAndStatusAndDataHoraGreaterThanEqualAndDataHoraLessThan(
            barbeiroId, CONFIRMADO, inicioDia, fimDia)) {
      if (!agendamento.getId().equals(ignorarAgendamentoId)) {
        LocalDateTime inicio = agendamento.getDataHora();
        intervalos.add(new Intervalo(inicio.minusMinutes(INTERVALO_MINUTOS),
            inicio.plusMinutes(agendamento.getServico().getDuracaoMinutos() + INTERVALO_MINUTOS)));
      }
    }
    bloqueios.findAllByBarbeiro_IdAndTipoAndDataHoraInicioLessThanAndDataHoraFimGreaterThan(
        barbeiroId, TipoBloqueio.PONTUAL, fimDia, inicioDia).forEach(bloqueio ->
            intervalos.add(new Intervalo(bloqueio.getDataHoraInicio(), bloqueio.getDataHoraFim())));
    bloqueios.findAllByBarbeiro_IdAndTipoAndDiaSemanaRecorrencia(
        barbeiroId, TipoBloqueio.RECORRENTE, data.getDayOfWeek().getValue()).forEach(bloqueio ->
            intervalos.add(new Intervalo(data.atTime(bloqueio.getDataHoraInicio().toLocalTime()),
                data.atTime(bloqueio.getDataHoraFim().toLocalTime()))));
    return intervalos;
  }

  private record Intervalo(LocalDateTime inicio, LocalDateTime fim) {
    boolean sobrepoe(LocalDateTime outroInicio, LocalDateTime outroFim) {
      return inicio.isBefore(outroFim) && fim.isAfter(outroInicio);
    }
  }
}
