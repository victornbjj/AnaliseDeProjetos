package br.com.barberpro.controller.api;

import br.com.barberpro.controller.api.dto.NovoServicoDTO;
import br.com.barberpro.controller.api.dto.ServicoDTO;
import br.com.barberpro.service.CatalogoService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ServicoApiController {
  private final CatalogoService catalogo;

  public ServicoApiController(CatalogoService catalogo) {
    this.catalogo = catalogo;
  }

  /** RF03: serviços ativos; com barbeiroId, só os que esse barbeiro executa. */
  @GetMapping("/servicos")
  public List<ServicoDTO> listar(@RequestParam(required = false) Long barbeiroId) {
    return catalogo.listarAtivos(barbeiroId).stream().map(ServicoDTO::de).toList();
  }

  /** RF11: cadastro de serviço. */
  @PostMapping("/admin/servicos")
  @ResponseStatus(HttpStatus.CREATED)
  public ServicoDTO cadastrar(@Valid @RequestBody NovoServicoDTO requisicao) {
    return ServicoDTO.de(
        catalogo.cadastrar(
            requisicao.nome(), requisicao.duracaoMinutos(), requisicao.preco()));
  }

  /** RF11: inativa sem apagar o histórico de agendamentos. */
  @PostMapping("/admin/servicos/{id}/inativar")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void inativar(@PathVariable Long id) {
    catalogo.inativar(id);
  }
}
