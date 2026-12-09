package br.com.barberpro.controller.api;

import br.com.barberpro.controller.api.dto.BloqueioDTO;
import br.com.barberpro.controller.api.dto.BloqueioPontualDTO;
import br.com.barberpro.controller.api.dto.BloqueioRecorrenteDTO;
import br.com.barberpro.service.BloqueioHorarioService;
import jakarta.validation.Valid;
import java.time.DayOfWeek;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** RF17: bloqueios pontuais ou recorrentes, que somem dos horários livres do cliente. */
@RestController
@RequestMapping("/api/admin/bloqueios")
public class BloqueioHorarioApiController {
  private final BloqueioHorarioService bloqueios;

  public BloqueioHorarioApiController(BloqueioHorarioService bloqueios) {
    this.bloqueios = bloqueios;
  }

  @PostMapping("/pontuais")
  @ResponseStatus(HttpStatus.CREATED)
  public BloqueioDTO bloquear(@Valid @RequestBody BloqueioPontualDTO requisicao) {
    return BloqueioDTO.de(
        bloqueios.bloquear(requisicao.barbeiroId(), requisicao.inicio(), requisicao.fim()));
  }

  @PostMapping("/recorrentes")
  @ResponseStatus(HttpStatus.CREATED)
  public BloqueioDTO bloquearSemanalmente(@Valid @RequestBody BloqueioRecorrenteDTO requisicao) {
    return BloqueioDTO.de(
        bloqueios.bloquearSemanalmente(
            requisicao.barbeiroId(),
            DayOfWeek.of(requisicao.diaSemana()),
            requisicao.inicio(),
            requisicao.fim()));
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void remover(@PathVariable Long id) {
    bloqueios.remover(id);
  }
}
