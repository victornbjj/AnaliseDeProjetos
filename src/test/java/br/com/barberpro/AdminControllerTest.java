package br.com.barberpro;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import br.com.barberpro.database.model.Barbeiro;
import br.com.barberpro.database.model.Agendamento;
import br.com.barberpro.database.model.HorarioTrabalho;
import br.com.barberpro.database.model.Cliente;
import br.com.barberpro.database.model.RegistroFidelidade;
import br.com.barberpro.database.repository.AgendamentoRepository;
import br.com.barberpro.database.repository.BarbeiroRepository;
import br.com.barberpro.database.repository.BloqueioHorarioRepository;
import br.com.barberpro.database.repository.ClienteRepository;
import br.com.barberpro.database.repository.RegistroFidelidadeRepository;
import br.com.barberpro.database.repository.ServicoRepository;
import br.com.barberpro.enums.DayOfWeek;
import java.util.List;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import org.springframework.security.test.context.support.WithMockUser;

@SpringBootTest
@AutoConfigureMockMvc
class AdminControllerTest {
  @Autowired MockMvc mockMvc;
  @Autowired BarbeiroRepository barbeiroRepository;
  @Autowired ServicoRepository servicoRepository;
  @Autowired BloqueioHorarioRepository bloqueioRepository;
  @Autowired AgendamentoRepository agendamentoRepository;
  @Autowired ClienteRepository clienteRepository;
  @Autowired RegistroFidelidadeRepository fidelidadeRepository;

  @BeforeEach
  void clearBarbers() {
    agendamentoRepository.deleteAll();
    bloqueioRepository.deleteAll();
    barbeiroRepository.deleteAll();
    clienteRepository.deleteAll();
    fidelidadeRepository.deleteAll();
  }

  @Test
  void rendersLoginAndBarberForm() throws Exception {
    mockMvc
        .perform(get("/admin/login"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("name=\"username\"")))
        .andExpect(content().string(containsString("name=\"password\"")));
    mockMvc
        .perform(get("/admin/barbeiros/novo"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("http://localhost/admin/login"));
  }

  @Test
  @WithMockUser
  void authenticatedUserCanRenderBarberForm() throws Exception {
    mockMvc
        .perform(get("/admin/barbeiros/novo"))
        .andExpect(status().isOk())
        .andExpect(view().name("admin/barber-form"))
        .andExpect(content().string(containsString("Horários de trabalho")));
  }

  @Test
  void loginAcceptsConfiguredCredentials() throws Exception {
    mockMvc
        .perform(formLogin("/admin/login").user("test-admin").password("test-password"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/admin/barbeiros"));
  }

  @Test
  void loginRejectsInvalidCredentials() throws Exception {
    mockMvc
        .perform(formLogin("/admin/login").user("test-admin").password("wrong-password"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/admin/login?error"));
  }

  @Test
  @WithMockUser
  void editsAndDeletesBarber() throws Exception {
    Barbeiro barber = barbeiroRepository.save(new Barbeiro("Nome antigo", null));
    Long serviceId = servicoRepository.findAllByAtivoTrueOrderByIdAsc().get(0).getId();
    mockMvc
        .perform(get("/admin/barbeiros/" + barber.getId() + "/editar"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("Editar barbeiro")))
        .andExpect(content().string(containsString("Nome antigo")));

    mockMvc
        .perform(validBarberForm("/admin/barbeiros/" + barber.getId() + "/editar", "Nome atualizado", serviceId))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/admin/barbeiros?atualizado=true"));
    Barbeiro updated = barbeiroRepository.findAll().get(0);
    org.junit.jupiter.api.Assertions.assertEquals("Nome atualizado", updated.getNome());
    org.junit.jupiter.api.Assertions.assertEquals(1, updated.getServicos().size());
    org.junit.jupiter.api.Assertions.assertEquals(6, updated.getHorariosTrabalho().size());

    mockMvc
        .perform(post("/admin/barbeiros/" + barber.getId() + "/excluir").with(csrf()))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/admin/barbeiros?removido=true"));
    org.junit.jupiter.api.Assertions.assertTrue(barbeiroRepository.findAll().isEmpty());
  }

  @Test
  @WithMockUser
  void managesServicesWithoutDeletingHistoricalRecords() throws Exception {
    mockMvc
        .perform(
            post("/admin/servicos")
                .param("name", "Hidratação")
                .param("durationMinutes", "45")
                .param("price", "55.90")
                .with(csrf()))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/admin/servicos"));

    var service =
        servicoRepository.findAllByOrderByIdAsc().stream()
            .filter(item -> item.getNome().equals("Hidratação"))
            .findFirst()
            .orElseThrow();
    org.junit.jupiter.api.Assertions.assertTrue(service.isAtivo());
    org.junit.jupiter.api.Assertions.assertEquals(new java.math.BigDecimal("55.90"), service.getPreco());
    mockMvc
        .perform(get("/admin/servicos/" + service.getId() + "/editar"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("Editar serviço")))
        .andExpect(content().string(containsString("value=\"55.90\"")));

    mockMvc
        .perform(
            post("/admin/servicos/" + service.getId() + "/editar")
                .param("name", "Hidratação premium")
                .param("durationMinutes", "60")
                .param("price", "75.00")
                .param("_active", "on")
                .with(csrf()))
        .andExpect(status().is3xxRedirection());
    org.junit.jupiter.api.Assertions.assertFalse(
        servicoRepository.findById(service.getId()).orElseThrow().isAtivo());

    mockMvc
        .perform(post("/admin/servicos/" + service.getId() + "/status").with(csrf()))
        .andExpect(status().is3xxRedirection());
    org.junit.jupiter.api.Assertions.assertTrue(
        servicoRepository.findById(service.getId()).orElseThrow().isAtivo());
  }

  @Test
  @WithMockUser
  void rejectsInvalidServiceValues() throws Exception {
    mockMvc
        .perform(
            post("/admin/servicos")
                .param("name", " ")
                .param("durationMinutes", "10")
                .param("price", "-5")
                .with(csrf()))
        .andExpect(status().isOk())
        .andExpect(view().name("admin/service-form"))
        .andExpect(content().string(containsString("O preço não pode ser negativo")));
  }

  @Test
  @WithMockUser
  void managesOneTimeAndRecurringBlocks() throws Exception {
    Barbeiro barber = barbeiroRepository.save(new Barbeiro("Profissional", null));
    mockMvc
        .perform(
            post("/admin/bloqueios")
                .param("barberId", barber.getId().toString())
                .param("type", "PONTUAL")
                .param("date", "2099-12-20")
                .param("startTime", "13:00")
                .param("endTime", "15:00")
                .with(csrf()))
        .andExpect(status().is3xxRedirection());

    mockMvc
        .perform(
            post("/admin/bloqueios")
                .param("barberId", barber.getId().toString())
                .param("type", "RECORRENTE")
                .param("dayOfWeek", "FRIDAY")
                .param("startTime", "09:00")
                .param("endTime", "11:00")
                .with(csrf()))
        .andExpect(status().is3xxRedirection());

    var blocks = bloqueioRepository.findAllByOrderByDataHoraInicioAsc();
    org.junit.jupiter.api.Assertions.assertEquals(2, blocks.size());
    var oneTimeBlock =
        blocks.stream().filter(block -> block.getTipo().name().equals("PONTUAL")).findFirst().orElseThrow();
    var recurringBlock =
        blocks.stream().filter(block -> block.getTipo().name().equals("RECORRENTE")).findFirst().orElseThrow();
    org.junit.jupiter.api.Assertions.assertNull(oneTimeBlock.getDiaSemanaRecorrencia());
    org.junit.jupiter.api.Assertions.assertEquals(5, recurringBlock.getDiaSemanaRecorrencia());
    mockMvc
        .perform(get("/admin/bloqueios"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("Bloqueios de horário")));
    mockMvc
        .perform(post("/admin/bloqueios/" + oneTimeBlock.getId() + "/excluir").with(csrf()))
        .andExpect(status().is3xxRedirection());
    org.junit.jupiter.api.Assertions.assertEquals(1, bloqueioRepository.count());
  }

  @Test
  @WithMockUser
  void rejectsInvalidBlockTimeRange() throws Exception {
    Barbeiro barber = barbeiroRepository.save(new Barbeiro("Profissional", null));
    mockMvc
        .perform(
            post("/admin/bloqueios")
                .param("barberId", barber.getId().toString())
                .param("type", "PONTUAL")
                .param("date", "2099-12-20")
                .param("startTime", "15:00")
                .param("endTime", "13:00")
                .with(csrf()))
        .andExpect(status().isOk())
        .andExpect(view().name("admin/block-form"))
        .andExpect(content().string(containsString("O horário inicial deve ser anterior ao final")));
    org.junit.jupiter.api.Assertions.assertEquals(0, bloqueioRepository.count());
  }

  @Test
  void publicClientCanBookAnAvailableTimeOnce() throws Exception {
    LocalDate date = LocalDate.now().plusDays(1);
    if (date.getDayOfWeek() == java.time.DayOfWeek.SUNDAY) date = date.plusDays(1);
    var service = servicoRepository.findAllByAtivoTrueOrderByIdAsc().get(0);
    Barbeiro barber = new Barbeiro("Barbeiro do agendamento", null);
    barber.addServico(service);
    barber.addHorarioTrabalho(
        new HorarioTrabalho(date.getDayOfWeek().getValue(), LocalTime.of(8, 0), LocalTime.of(18, 0), LocalTime.of(12, 0), LocalTime.of(13, 0)));
    barber = barbeiroRepository.save(barber);

    mockMvc
        .perform(get("/agendar"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("Agende seu horário")));
    mockMvc
        .perform(
            get("/agendar/horarios")
                .param("barberId", barber.getId().toString())
                .param("serviceId", service.getId().toString())
                .param("date", date.toString()))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("08:00")));

    var booking =
        mockMvc
            .perform(
                post("/agendar")
                    .param("barberId", barber.getId().toString())
                    .param("serviceId", service.getId().toString())
                    .param("date", date.toString())
                    .param("time", "08:00")
                    .param("name", "Cliente de teste")
                    .param("email", "cliente@example.com")
                    .param("phone", "11999990000")
                    .with(csrf()))
            .andExpect(status().is3xxRedirection())
            .andReturn();
    String redirect = booking.getResponse().getRedirectedUrl();
    org.junit.jupiter.api.Assertions.assertNotNull(redirect);
    org.junit.jupiter.api.Assertions.assertTrue(redirect.startsWith("/agendar/confirmado/"));
    mockMvc
        .perform(get(redirect))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("Agendamento confirmado")));
    Agendamento saved = agendamentoRepository.findAll().get(0);
    org.junit.jupiter.api.Assertions.assertEquals("CONFIRMADO", saved.getStatus().name());
    org.junit.jupiter.api.Assertions.assertEquals(1, clienteRepository.count());
    org.junit.jupiter.api.Assertions.assertEquals(1, fidelidadeRepository.count());

    mockMvc
        .perform(
            post("/agendar")
                .param("barberId", barber.getId().toString())
                .param("serviceId", service.getId().toString())
                .param("date", date.toString())
                .param("time", "08:00")
                .param("name", "Outra pessoa")
                .param("email", "outra@example.com")
                .param("phone", "11988887777")
                .with(csrf()))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("não está mais disponível")));
    org.junit.jupiter.api.Assertions.assertEquals(1, agendamentoRepository.count());
  }

  @Test
  @WithMockUser
  void adminCanReviewAgendaAndCompleteAppointment() throws Exception {
    var service = servicoRepository.findAllByAtivoTrueOrderByIdAsc().get(0);
    Barbeiro barber = barbeiroRepository.save(new Barbeiro("Barbeiro da agenda", null));
    Cliente client = clienteRepository.save(new Cliente("Cliente da agenda", null, null, "agenda@example.com"));
    RegistroFidelidade loyalty = fidelidadeRepository.save(new RegistroFidelidade("agenda@example.com"));
    LocalDate date = LocalDate.now().plusDays(1);
    Agendamento appointment =
        new Agendamento(
            barber,
            service,
            client,
            loyalty,
            date.atTime(10, 0),
            "11999990000");
    appointment.confirmar();
    appointment = agendamentoRepository.save(appointment);

    mockMvc
        .perform(get("/admin/agenda").param("date", date.toString()))
        .andExpect(status().isOk())
        .andExpect(view().name("admin/agenda"))
        .andExpect(content().string(containsString("Cliente da agenda")));
    mockMvc
        .perform(get("/admin/agendamentos").param("date", date.toString()))
        .andExpect(status().isOk())
        .andExpect(view().name("admin/appointments"))
        .andExpect(content().string(containsString("Registrar falta")));
    mockMvc
        .perform(
            post("/admin/agendamentos/" + appointment.getId() + "/status")
                .param("status", "CONCLUIDO")
                .param("date", date.toString())
                .with(csrf()))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/admin/agendamentos?date=" + date));

    org.junit.jupiter.api.Assertions.assertEquals(
        "CONCLUIDO", agendamentoRepository.findById(appointment.getId()).orElseThrow().getStatus().name());
    org.junit.jupiter.api.Assertions.assertEquals(
        1, fidelidadeRepository.findById("agenda@example.com").orElseThrow().getQuantidadeAtendimentos());
  }

  @Test
  @WithMockUser
  void reportsAppointmentTotalsAndCompletedRevenue() throws Exception {
    var service = servicoRepository.findAllByAtivoTrueOrderByIdAsc().get(0);
    Barbeiro barber = barbeiroRepository.save(new Barbeiro("Barbeiro de relatório", null));
    LocalDate today = LocalDate.now();
    createAppointmentForReport(barber, service, "concluido@example.com", today.minusDays(1), "CONCLUIDO");
    createAppointmentForReport(barber, service, "confirmado@example.com", today, "CONFIRMADO");
    createAppointmentForReport(barber, service, "cancelado@example.com", today.plusDays(1), "CANCELADO");
    createAppointmentForReport(barber, service, "falta@example.com", today, "FALTA");

    mockMvc
        .perform(
            get("/admin/relatorios")
                .param("start", today.minusDays(1).toString())
                .param("end", today.plusDays(1).toString()))
        .andExpect(status().isOk())
        .andExpect(view().name("admin/reports"))
        .andExpect(content().string(containsString("Total de agendamentos")))
        .andExpect(content().string(containsString("Receita concluída")))
        .andExpect(content().string(containsString("4")));
  }

  @Test
  @WithMockUser
  void adminNavigationAndStylesheetSupportMobileLayout() throws Exception {
    mockMvc
        .perform(get("/admin/barbeiros"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("name=\"viewport\"")))
        .andExpect(content().string(containsString("href=\"/admin/agenda\"")))
        .andExpect(content().string(containsString("href=\"/admin/servicos\"")))
        .andExpect(content().string(containsString("href=\"/admin/relatorios\"")));
    mockMvc
        .perform(get("/css/app.css"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("@media(max-width:767px)")))
        .andExpect(content().string(containsString(".side-nav .nav-item:not(.active){display:flex}")));
  }

  @Test
  @WithMockUser
  void savesBarberServicesAndWeeklySchedule() throws Exception {
    Long serviceId = servicoRepository.findAllByAtivoTrueOrderByIdAsc().get(0).getId();
    var request =
        multipart("/admin/barbeiros")
            .param("name", "João da Silva")
            .param("serviceIds", serviceId.toString())
            .param("lunchStart", "12:00")
            .param("lunchEnd", "13:00")
            .with(csrf());
    List<DayOfWeek> days = List.of(DayOfWeek.values());
    for (int i = 0; i < days.size(); i++) {
      request
          .param("schedules[" + i + "].dayOfWeek", days.get(i).name())
          .param("schedules[" + i + "].working", Boolean.toString(days.get(i) != DayOfWeek.SUNDAY));
      if (days.get(i) != DayOfWeek.SUNDAY)
        request
            .param("schedules[" + i + "].startTime", "08:00")
            .param(
                "schedules[" + i + "].endTime",
                days.get(i) == DayOfWeek.SATURDAY ? "14:00" : "18:00");
    }
    mockMvc
        .perform(request)
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/admin/barbeiros?criado=true"));
    Barbeiro saved = barbeiroRepository.findAll().get(0);
    org.junit.jupiter.api.Assertions.assertEquals("João da Silva", saved.getNome());
    org.junit.jupiter.api.Assertions.assertEquals(1, saved.getServicos().size());
    // Domingo não é dia de trabalho, então só há HorarioTrabalho de segunda (1) a sábado (6).
    org.junit.jupiter.api.Assertions.assertEquals(6, saved.getHorariosTrabalho().size());
    org.junit.jupiter.api.Assertions.assertTrue(
        saved.getHorariosTrabalho().stream()
            .allMatch(h -> h.getDiaSemana() >= 1 && h.getDiaSemana() <= 6));
    HorarioTrabalho sabado =
        saved.getHorariosTrabalho().stream()
            .filter(h -> h.getDiaSemana() == 6)
            .findFirst()
            .orElseThrow();
    org.junit.jupiter.api.Assertions.assertEquals(14, sabado.getHoraFim().getHour());
    org.junit.jupiter.api.Assertions.assertEquals(12, sabado.getInicioAlmoco().getHour());
    mockMvc
        .perform(get("/admin/barbeiros?criado=true"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("João da Silva")));
  }

  @Test
  @WithMockUser
  void rejectsInvalidHoursWithoutPersisting() throws Exception {
    Long serviceId = servicoRepository.findAllByAtivoTrueOrderByIdAsc().get(0).getId();
    var request =
        multipart("/admin/barbeiros")
            .param("name", "Barbeiro válido")
            .param("serviceIds", serviceId.toString())
            .param("lunchStart", "12:00")
            .param("lunchEnd", "13:00")
            .with(csrf());
    for (int i = 0; i < DayOfWeek.values().length; i++) {
      DayOfWeek day = DayOfWeek.values()[i];
      request
          .param("schedules[" + i + "].dayOfWeek", day.name())
          .param("schedules[" + i + "].working", Boolean.toString(day != DayOfWeek.SUNDAY));
      if (day != DayOfWeek.SUNDAY)
        request
            .param("schedules[" + i + "].startTime", "08:05")
            .param("schedules[" + i + "].endTime", "18:00");
    }
    mockMvc
        .perform(request)
        .andExpect(status().isOk())
        .andExpect(view().name("admin/barber-form"))
        .andExpect(content().string(containsString("intervalos de 15 minutos")));
    org.junit.jupiter.api.Assertions.assertTrue(barbeiroRepository.findAll().isEmpty());
  }

  private MockHttpServletRequestBuilder validBarberForm(String path, String name, Long serviceId) {
    var request =
        multipart(path)
            .param("name", name)
            .param("serviceIds", serviceId.toString())
            .param("lunchStart", "12:00")
            .param("lunchEnd", "13:00")
            .with(csrf());
    List<DayOfWeek> days = List.of(DayOfWeek.values());
    for (int i = 0; i < days.size(); i++) {
      request
          .param("schedules[" + i + "].dayOfWeek", days.get(i).name())
          .param("schedules[" + i + "].working", Boolean.toString(days.get(i) != DayOfWeek.SUNDAY));
      if (days.get(i) != DayOfWeek.SUNDAY)
        request
            .param("schedules[" + i + "].startTime", "08:00")
            .param("schedules[" + i + "].endTime", "18:00");
    }
    return request;
  }

  private void createAppointmentForReport(
      Barbeiro barber,
      br.com.barberpro.database.model.Servico service,
      String email,
      LocalDate date,
      String status) {
    Cliente client = clienteRepository.save(new Cliente(email, null, null, email));
    RegistroFidelidade loyalty = fidelidadeRepository.save(new RegistroFidelidade(email));
    Agendamento appointment =
        new Agendamento(barber, service, client, loyalty, date.atTime(10, 0), "11999990000");
    appointment.confirmar();
    switch (status) {
      case "CONCLUIDO" -> appointment.concluir();
      case "CANCELADO" -> appointment.cancelar();
      case "FALTA" -> appointment.registrarFalta();
      default -> {
      }
    }
    agendamentoRepository.save(appointment);
  }
}
