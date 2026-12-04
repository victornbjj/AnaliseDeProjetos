package br.com.barberpro.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.barberpro.database.model.Agendamento;
import br.com.barberpro.database.model.Barbeiro;
import br.com.barberpro.database.model.HorarioTrabalho;
import br.com.barberpro.database.model.Servico;
import br.com.barberpro.database.repository.BarbeiroRepository;
import br.com.barberpro.enums.StatusAgendamento;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:service-tests;DB_CLOSE_ON_EXIT=FALSE")
class AgendamentoServiceTest {
  @Autowired AgendamentoService agenda;
  @Autowired DisponibilidadeService disponibilidade;
  @Autowired CatalogoService catalogo;
  @Autowired BloqueioHorarioService bloqueios;
  @Autowired BarbeiroRepository barbeiros;

  private final LocalDate data = LocalDate.now().plusDays(3);
  private Servico servico;
  private Barbeiro barbeiro;

  @BeforeEach
  void prepararExpediente() {
    servico = catalogo.cadastrar("Corte de teste", 30, new BigDecimal("40.00"));
    Barbeiro profissional = new Barbeiro("Profissional de teste", null);
    profissional.addServico(servico);
    profissional.addHorarioTrabalho(new HorarioTrabalho(data.getDayOfWeek().getValue(),
        LocalTime.of(9, 0), LocalTime.of(18, 0), LocalTime.NOON, LocalTime.of(13, 0)));
    barbeiro = barbeiros.save(profissional);
  }

  @Test
  void consideraExpedienteAlmocoBloqueiosEIntervaloEntreAtendimentos() {
    bloqueios.bloquear(barbeiro.getId(), data.atTime(14, 0), data.atTime(15, 0));
    bloqueios.bloquearSemanalmente(barbeiro.getId(), data.getDayOfWeek(),
        LocalTime.of(16, 0), LocalTime.of(17, 0));
    Agendamento reserva = agenda.reservar(null, servico.getId(), data.atTime(9, 0),
        contato("horarios"));
    assertThat(reserva.getBarbeiro().getId()).isEqualTo(barbeiro.getId());

    assertThat(disponibilidade.listarHorarios(barbeiro.getId(), servico.getId(), data))
        .contains(LocalTime.of(9, 45), LocalTime.of(13, 0), LocalTime.of(17, 30))
        .doesNotContain(LocalTime.of(9, 30), LocalTime.of(11, 45), LocalTime.NOON,
            LocalTime.of(13, 45), LocalTime.of(14, 45), LocalTime.of(16, 0), LocalTime.of(17, 45));

    agenda.remarcar(reserva.getTokenAcesso(), data.atTime(9, 15));
    assertThat(agenda.consultar(reserva.getTokenAcesso()).getDataHora()).isEqualTo(data.atTime(9, 15));
    assertThat(agenda.listarAgenda(null, data, data)).extracting(Agendamento::getId)
        .contains(reserva.getId());

    agenda.cancelar(reserva.getTokenAcesso());
    assertThat(agenda.consultar(reserva.getTokenAcesso()).getStatus())
        .isEqualTo(StatusAgendamento.CANCELADO);
    assertThat(disponibilidade.listarHorarios(barbeiro.getId(), servico.getId(), data))
        .contains(LocalTime.of(9, 15));
  }

  @Test
  void rejeitaQuartaReservaParaOMesmoEmailMesmoEmOutroBarbeiro() {
    var contato = contato("limite");
    agenda.reservar(barbeiro.getId(), servico.getId(), data.atTime(9, 0), contato);
    agenda.reservar(barbeiro.getId(), servico.getId(), data.atTime(10, 0), contato);
    agenda.reservar(barbeiro.getId(), servico.getId(), data.atTime(11, 0), contato);

    Barbeiro segundo = new Barbeiro("Segundo profissional", null);
    segundo.addServico(servico);
    segundo.addHorarioTrabalho(new HorarioTrabalho(data.getDayOfWeek().getValue(),
        LocalTime.of(9, 0), LocalTime.of(18, 0), null, null));
    segundo = barbeiros.save(segundo);
    Long segundoId = segundo.getId();
    assertThatThrownBy(() -> agenda.reservar(segundoId, servico.getId(), data.atTime(9, 0), contato))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("três agendamentos");
  }

  @Test
  void apenasUmaReservaConcorrentePodeOcuparHorariosSobrepostos() throws Exception {
    CountDownLatch iniciar = new CountDownLatch(1);
    try (var executor = Executors.newFixedThreadPool(2)) {
      var primeira = executor.submit(() -> tentarReservar(iniciar, data.atTime(9, 0), "primeira"));
      var segunda = executor.submit(() -> tentarReservar(iniciar, data.atTime(9, 15), "segunda"));
      iniciar.countDown();

      assertThat(new boolean[] {primeira.get(10, TimeUnit.SECONDS),
          segunda.get(10, TimeUnit.SECONDS)}).containsExactlyInAnyOrder(true, false);
    }
  }

  private boolean tentarReservar(CountDownLatch iniciar, LocalDateTime horario, String email)
      throws InterruptedException {
    iniciar.await();
    try {
      agenda.reservar(barbeiro.getId(), servico.getId(), horario, contato(email));
      return true;
    } catch (IllegalStateException ex) {
      assertThat(ex).hasMessageContaining("Horário indisponível");
      return false;
    }
  }

  private AgendamentoService.Contato contato(String prefixo) {
    return new AgendamentoService.Contato("Cliente Teste", "(85) 99999-9999",
        prefixo + "@example.com");
  }
}
