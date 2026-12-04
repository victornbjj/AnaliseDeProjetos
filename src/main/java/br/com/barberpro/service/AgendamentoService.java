package br.com.barberpro.service;

import static br.com.barberpro.enums.StatusAgendamento.CONFIRMADO;

import br.com.barberpro.database.model.Agendamento;
import br.com.barberpro.database.model.Barbeiro;
import br.com.barberpro.database.model.Cliente;
import br.com.barberpro.database.model.RegistroFidelidade;
import br.com.barberpro.database.model.Servico;
import br.com.barberpro.database.repository.AgendamentoRepository;
import br.com.barberpro.database.repository.BarbeiroRepository;
import br.com.barberpro.database.repository.ClienteRepository;
import br.com.barberpro.database.repository.RegistroFidelidadeRepository;
import jakarta.validation.Validator;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AgendamentoService {
  private static final int LIMITE_AGENDAMENTOS_FUTUROS = 3;

  private final AgendamentoRepository agendamentos;
  private final BarbeiroRepository barbeiros;
  private final ClienteRepository clientes;
  private final RegistroFidelidadeRepository fidelidade;
  private final DisponibilidadeService disponibilidade;
  private final Validator validator;

  public AgendamentoService(AgendamentoRepository agendamentos, BarbeiroRepository barbeiros,
      ClienteRepository clientes, RegistroFidelidadeRepository fidelidade,
      DisponibilidadeService disponibilidade, Validator validator) {
    this.agendamentos = agendamentos;
    this.barbeiros = barbeiros;
    this.clientes = clientes;
    this.fidelidade = fidelidade;
    this.disponibilidade = disponibilidade;
    this.validator = validator;
  }

  public record Contato(
      @NotBlank @Size(min = 3, max = 100) String nome,
      @NotBlank @Pattern(regexp = "\\([1-9][0-9]\\) 9[0-9]{4}-[0-9]{4}") String telefone,
      @NotBlank @Email @Size(max = 254) String email) {
    public Contato {
      nome = nome == null ? null : nome.strip();
      telefone = telefone == null ? null : telefone.strip();
      email = email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }
  }

  /** Um ID de barbeiro nulo atribui o primeiro profissional disponível por ID. */
  public Agendamento reservar(Long barbeiroId, Long servicoId, LocalDateTime inicio,
      Contato contato) {
    if (contato == null || !validator.validate(contato).isEmpty()) {
      throw new IllegalArgumentException("Informe nome, telefone celular e e-mail válidos.");
    }
    exigirHorarioFuturo(inicio);
    // A ordem fixa também serializa reservas do mesmo e-mail para barbeiros diferentes.
    List<Barbeiro> profissionais = barbeiros.bloquearParaReserva();
    LocalDateTime agora = LocalDateTime.now();
    Servico servico = disponibilidade.buscarServicoAtivo(servicoId);
    if (agendamentos.countByCliente_EmailIgnoreCaseAndStatusAndDataHoraAfter(
        contato.email(), CONFIRMADO, agora) >= LIMITE_AGENDAMENTOS_FUTUROS) {
      throw new IllegalStateException("Este e-mail já tem três agendamentos futuros.");
    }
    Barbeiro barbeiro = profissionais.stream()
        .filter(profissional -> barbeiroId == null || barbeiroId.equals(profissional.getId()))
        .filter(profissional -> disponibilidade.estaDisponivel(profissional, servico, inicio,
            agora, null))
        .findFirst()
        .orElseThrow(() -> new IllegalStateException("Horário indisponível. Escolha outro horário."));
    RegistroFidelidade registro = fidelidade.findByEmailIgnoreCase(contato.email())
        .orElseGet(() -> fidelidade.save(new RegistroFidelidade(contato.email())));
    Cliente cliente = clientes.save(new Cliente(contato.nome(), null, null, contato.email()));
    Agendamento agendamento = new Agendamento(
        barbeiro, servico, cliente, registro, inicio, contato.telefone());
    agendamento.confirmar();
    return agendamentos.save(agendamento);
  }

  @Transactional(readOnly = true)
  public Agendamento consultar(String token) {
    return agendamentos.findByTokenAcesso(token)
        .orElseThrow(() -> new NoSuchElementException("Agendamento não encontrado."));
  }

  @Transactional(readOnly = true)
  public List<Agendamento> listarAgenda(Long barbeiroId, LocalDate inicio, LocalDate fim) {
    if (inicio == null || fim == null || fim.isBefore(inicio)) {
      throw new IllegalArgumentException("Informe um período válido.");
    }
    return agendamentos.listarAgenda(barbeiroId, inicio.atStartOfDay(),
        fim.plusDays(1).atStartOfDay());
  }

  public void cancelar(String token) {
    Agendamento agendamento = bloquearAgendamento(token);
    exigirHorarioFuturo(agendamento.getDataHora());
    agendamento.cancelar();
  }

  public void remarcar(String token, LocalDateTime novoHorario) {
    exigirHorarioFuturo(novoHorario);
    Agendamento agendamento = bloquearAgendamento(token);
    Barbeiro barbeiro = barbeiros.bloquearPorId(agendamento.getBarbeiro().getId())
        .orElseThrow(() -> new NoSuchElementException("Barbeiro não encontrado."));
    if (!disponibilidade.estaDisponivel(barbeiro, agendamento.getServico(), novoHorario,
        LocalDateTime.now(), agendamento.getId())) {
      throw new IllegalStateException("Horário indisponível. Escolha outro horário.");
    }
    agendamento.remarcar(novoHorario);
  }

  public void concluir(Long id) {
    Agendamento agendamento = bloquearAgendamentoPorId(id);
    exigirAtendimentoIniciado(agendamento);
    agendamento.concluir();
    RegistroFidelidade registro = fidelidade.bloquearPorEmail(
        agendamento.getRegistroFidelidade().getEmail()).orElseThrow();
    registro.incrementar();
  }

  public void registrarFalta(Long id) {
    Agendamento agendamento = bloquearAgendamentoPorId(id);
    exigirAtendimentoIniciado(agendamento);
    agendamento.registrarFalta();
  }

  private Agendamento bloquearAgendamentoPorId(Long id) {
    return agendamentos.bloquearPorId(id)
        .orElseThrow(() -> new NoSuchElementException("Agendamento não encontrado."));
  }

  private void exigirAtendimentoIniciado(Agendamento agendamento) {
    if (agendamento.getDataHora().isAfter(LocalDateTime.now())) {
      throw new IllegalStateException("O horário do atendimento ainda não chegou.");
    }
  }

  private Agendamento bloquearAgendamento(String token) {
    return agendamentos.bloquearPorToken(token)
        .orElseThrow(() -> new NoSuchElementException("Agendamento não encontrado."));
  }

  private void exigirHorarioFuturo(LocalDateTime horario) {
    if (horario == null || !horario.isAfter(LocalDateTime.now())) {
      throw new IllegalArgumentException("O horário do atendimento deve estar no futuro.");
    }
  }
}
