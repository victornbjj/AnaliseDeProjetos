package br.com.barberpro.controller.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.barberpro.database.model.Agendamento;
import br.com.barberpro.database.model.Barbeiro;
import br.com.barberpro.database.model.Cliente;
import br.com.barberpro.database.model.HorarioTrabalho;
import br.com.barberpro.database.model.RegistroFidelidade;
import br.com.barberpro.database.model.Servico;
import br.com.barberpro.database.repository.AgendamentoRepository;
import br.com.barberpro.database.repository.BarbeiroRepository;
import br.com.barberpro.database.repository.ClienteRepository;
import br.com.barberpro.database.repository.RegistroFidelidadeRepository;
import br.com.barberpro.service.CatalogoService;
import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:api-tests;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class ApiControllerTest {
  @Autowired MockMvc mockMvc;
  @Autowired CatalogoService catalogo;
  @Autowired BarbeiroRepository barbeiros;
  @Autowired ClienteRepository clientes;
  @Autowired RegistroFidelidadeRepository fidelidade;
  @Autowired AgendamentoRepository agendamentos;

  private final LocalDate data = LocalDate.now().plusDays(3);
  private Servico servico;
  private Barbeiro barbeiro;

  @BeforeEach
  void prepararBarbeiro() {
    servico = catalogo.cadastrar("Corte API", 30, new BigDecimal("40.00"));
    Barbeiro profissional = new Barbeiro("Barbeiro API", null);
    profissional.addServico(servico);
    profissional.addHorarioTrabalho(
        new HorarioTrabalho(
            data.getDayOfWeek().getValue(),
            LocalTime.of(9, 0),
            LocalTime.of(18, 0),
            LocalTime.NOON,
            LocalTime.of(13, 0)));
    barbeiro = barbeiros.save(profissional);
  }

  @Test
  void clienteReservaConsultaRemarcaECancelaPeloToken() throws Exception {
    mockMvc
        .perform(get("/api/servicos").param("barbeiroId", barbeiro.getId().toString()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[*].nome", contains("Corte API")));
    horarios()
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasItem("09:00:00")))
        .andExpect(jsonPath("$", not(hasItem("12:00:00"))));

    String resposta =
        reservar(data.atTime(9, 0), "fluxo@example.com")
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", containsString("/api/agendamentos/")))
            .andExpect(jsonPath("$.status").value("CONFIRMADO"))
            .andExpect(jsonPath("$.barbeiro.nome").value("Barbeiro API"))
            .andExpect(jsonPath("$.servico.preco").value(40.0))
            .andExpect(jsonPath("$.clienteNome").value("Cliente API"))
            .andExpect(jsonPath("$.dentroPrazoCancelamento").value(true))
            .andReturn()
            .getResponse()
            .getContentAsString();
    String token = JsonPath.read(resposta, "$.token");

    mockMvc
        .perform(get("/api/agendamentos/" + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.dataHora").value(startsWith(data + "T09:00")));

    mockMvc
        .perform(
            post("/api/agendamentos/" + token + "/remarcar")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"novoHorario\": \"" + data.atTime(10, 0) + "\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.dataHora").value(startsWith(data + "T10:00")));

    mockMvc
        .perform(post("/api/agendamentos/" + token + "/cancelar"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("CANCELADO"))
        .andExpect(jsonPath("$.dentroPrazoCancelamento").value(false));
    mockMvc
        .perform(post("/api/agendamentos/" + token + "/cancelar"))
        .andExpect(status().isConflict());
  }

  @Test
  void errosVoltamComoProblemDetail() throws Exception {
    mockMvc
        .perform(get("/api/agendamentos/token-inexistente"))
        .andExpect(status().isNotFound())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.detail").value("Agendamento não encontrado."));

    mockMvc
        .perform(
            post("/api/agendamentos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    corpoReserva(data.atTime(9, 0), "erro@example.com")
                        .replace("(83) 99999-0000", "123")))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail", containsString("telefone celular")));

    reservar(data.atTime(9, 0), "primeiro@example.com").andExpect(status().isCreated());
    reservar(data.atTime(9, 0), "segundo@example.com")
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.detail", containsString("Horário indisponível")));

    mockMvc
        .perform(get("/api/horarios").param("data", data.toString()))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail").value("Informe o parâmetro 'servicoId'."));
    mockMvc
        .perform(get("/api/horarios").param("servicoId", "1").param("data", "amanha"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail").value("Valor inválido para 'data': amanha"));
    mockMvc
        .perform(
            post("/api/agendamentos")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"servicoId\": 1, \"dataHora\": \"amanhã\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail", containsString("Corpo da requisição inválido")));
  }

  @Test
  void adminCadastraEInativaServico() throws Exception {
    String resposta =
        mockMvc
            .perform(
                post("/api/admin/servicos")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"nome\": \"Sobrancelha\", \"duracaoMinutos\": 15, \"preco\": 20.00}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.nome").value("Sobrancelha"))
            .andReturn()
            .getResponse()
            .getContentAsString();
    Integer id = JsonPath.read(resposta, "$.id");

    mockMvc
        .perform(
            post("/api/admin/servicos")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\": \"Rápido\", \"duracaoMinutos\": 20, \"preco\": 10}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail", containsString("múltiplo positivo de 15")));
    mockMvc
        .perform(
            post("/api/admin/servicos")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\": \"Sem duração\", \"preco\": 10}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail").value("duracaoMinutos: informe a duração em minutos"));

    mockMvc
        .perform(post("/api/admin/servicos/" + id + "/inativar"))
        .andExpect(status().isNoContent());
    mockMvc
        .perform(get("/api/servicos"))
        .andExpect(jsonPath("$[*].nome", not(hasItem("Sobrancelha"))))
        .andExpect(jsonPath("$[*].nome", hasItem("Corte API")));
    mockMvc
        .perform(post("/api/admin/servicos/999999/inativar"))
        .andExpect(status().isNotFound());
  }

  @Test
  void adminCriaERemoveBloqueios() throws Exception {
    String pontual =
        mockMvc
            .perform(
                post("/api/admin/bloqueios/pontuais")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"barbeiroId\": %d, \"inicio\": \"%s\", \"fim\": \"%s\"}"
                            .formatted(
                                barbeiro.getId(), data.atTime(14, 0), data.atTime(15, 0))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.tipo").value("PONTUAL"))
            .andExpect(jsonPath("$.diaSemana").doesNotExist())
            .andReturn()
            .getResponse()
            .getContentAsString();
    Integer pontualId = JsonPath.read(pontual, "$.id");

    mockMvc
        .perform(
            post("/api/admin/bloqueios/recorrentes")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"barbeiroId\": %d, \"diaSemana\": %d, \"inicio\": \"16:00\", \"fim\": \"17:00\"}"
                        .formatted(barbeiro.getId(), data.getDayOfWeek().getValue())))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.tipo").value("RECORRENTE"))
        .andExpect(jsonPath("$.diaSemana").value(data.getDayOfWeek().getValue()))
        .andExpect(jsonPath("$.horaInicio").value("16:00:00"))
        .andExpect(jsonPath("$.dataHoraInicio").doesNotExist());

    horarios()
        .andExpect(jsonPath("$", not(hasItem("14:30:00"))))
        .andExpect(jsonPath("$", not(hasItem("16:00:00"))))
        .andExpect(jsonPath("$", hasItem("15:00:00")));

    mockMvc
        .perform(
            post("/api/admin/bloqueios/recorrentes")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"barbeiroId\": %d, \"diaSemana\": 8, \"inicio\": \"16:00\", \"fim\": \"17:00\"}"
                        .formatted(barbeiro.getId())))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail", containsString("diaSemana")));

    mockMvc
        .perform(delete("/api/admin/bloqueios/" + pontualId))
        .andExpect(status().isNoContent());
    mockMvc
        .perform(delete("/api/admin/bloqueios/" + pontualId))
        .andExpect(status().isNotFound());
    horarios().andExpect(jsonPath("$", hasItem("14:30:00")));
  }

  @Test
  void adminVeAgendaConcluiRegistraFaltaEClienteAvalia() throws Exception {
    Agendamento concluido = agendamentoPassado("avaliacao@example.com");
    Agendamento faltou = agendamentoPassado("falta@example.com");

    mockMvc
        .perform(
            get("/api/admin/agenda")
                .param("inicio", LocalDate.now().minusDays(1).toString())
                .param("fim", LocalDate.now().toString())
                .param("barbeiroId", barbeiro.getId().toString()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[*].id", hasItem(concluido.getId().intValue())))
        .andExpect(jsonPath("$[*].telefoneCliente", hasItem("(83) 98888-0000")))
        .andExpect(jsonPath("$[0].token").doesNotExist());

    String avaliar = "/api/agendamentos/" + concluido.getTokenAcesso() + "/avaliacao";
    mockMvc
        .perform(post(avaliar).contentType(MediaType.APPLICATION_JSON).content("{\"nota\": 5}"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.detail", containsString("após a conclusão")));

    mockMvc
        .perform(post("/api/admin/agendamentos/" + concluido.getId() + "/concluir"))
        .andExpect(status().isNoContent());
    mockMvc
        .perform(get("/api/agendamentos/" + concluido.getTokenAcesso()))
        .andExpect(jsonPath("$.status").value("CONCLUIDO"));

    mockMvc
        .perform(
            post(avaliar)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nota\": 5, \"comentario\": \"Ótimo atendimento\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.nota").value(5))
        .andExpect(jsonPath("$.comentario").value("Ótimo atendimento"));
    mockMvc
        .perform(post(avaliar).contentType(MediaType.APPLICATION_JSON).content("{\"nota\": 4}"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.detail", containsString("já foi avaliado")));
    mockMvc
        .perform(post(avaliar).contentType(MediaType.APPLICATION_JSON).content("{\"nota\": 6}"))
        .andExpect(status().isBadRequest());
    mockMvc
        .perform(post(avaliar).contentType(MediaType.APPLICATION_JSON).content("{}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail").value("nota: informe uma nota de 1 a 5"));

    mockMvc
        .perform(post("/api/admin/agendamentos/" + faltou.getId() + "/falta"))
        .andExpect(status().isNoContent());
    mockMvc
        .perform(get("/api/agendamentos/" + faltou.getTokenAcesso()))
        .andExpect(jsonPath("$.status").value("FALTA"));

    String futuro =
        reservar(data.atTime(11, 0), "futuro@example.com")
            .andReturn()
            .getResponse()
            .getContentAsString();
    Long futuroId =
        agendamentos.findByTokenAcesso(JsonPath.read(futuro, "$.token")).orElseThrow().getId();
    mockMvc
        .perform(post("/api/admin/agendamentos/" + futuroId + "/concluir"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.detail", containsString("ainda não chegou")));
  }

  private ResultActions horarios() throws Exception {
    return mockMvc.perform(
        get("/api/horarios")
            .param("servicoId", servico.getId().toString())
            .param("data", data.toString())
            .param("barbeiroId", barbeiro.getId().toString()));
  }

  private ResultActions reservar(LocalDateTime dataHora, String email) throws Exception {
    return mockMvc.perform(
        post("/api/agendamentos")
            .contentType(MediaType.APPLICATION_JSON)
            .content(corpoReserva(dataHora, email)));
  }

  private String corpoReserva(LocalDateTime dataHora, String email) {
    return """
        {"barbeiroId": %d, "servicoId": %d, "dataHora": "%s",
         "nome": "Cliente API", "telefone": "(83) 99999-0000", "email": "%s"}
        """
        .formatted(barbeiro.getId(), servico.getId(), dataHora, email);
  }

  /** Atendimentos no passado não podem ser criados pela API, então vão direto pelo repositório. */
  private Agendamento agendamentoPassado(String email) {
    Cliente cliente = clientes.save(new Cliente("Cliente Passado", null, null, email));
    RegistroFidelidade registro = fidelidade.save(new RegistroFidelidade(email));
    Agendamento agendamento =
        new Agendamento(
            barbeiro,
            servico,
            cliente,
            registro,
            LocalDateTime.now().minusHours(2),
            "(83) 98888-0000");
    agendamento.confirmar();
    return agendamentos.save(agendamento);
  }
}
