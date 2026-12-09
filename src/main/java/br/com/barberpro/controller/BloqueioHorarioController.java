package br.com.barberpro.controller;

import br.com.barberpro.controller.form.BlockForm;
import br.com.barberpro.database.repository.BarbeiroRepository;
import br.com.barberpro.enums.DayOfWeek;
import br.com.barberpro.enums.TipoBloqueio;
import br.com.barberpro.service.BloqueioHorarioService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.NoSuchElementException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/bloqueios")
public class BloqueioHorarioController {
  private final BloqueioHorarioService blockService;
  private final BarbeiroRepository barbeiroRepository;

  public BloqueioHorarioController(
      BloqueioHorarioService blockService, BarbeiroRepository barbeiroRepository) {
    this.blockService = blockService;
    this.barbeiroRepository = barbeiroRepository;
  }

  @GetMapping
  public String list(Model model) {
    model.addAttribute("blocks", blockService.findAll());
    return "admin/blocks";
  }

  @GetMapping("/novo")
  public String newBlock(Model model) {
    model.addAttribute("blockForm", new BlockForm());
    addFormOptions(model);
    return "admin/block-form";
  }

  @PostMapping
  public String create(
      @ModelAttribute("blockForm") BlockForm form,
      BindingResult result,
      Model model,
      RedirectAttributes redirect) {
    validate(form, result);
    if (result.hasErrors()) {
      addFormOptions(model);
      return "admin/block-form";
    }
    try {
      blockService.create(form);
    } catch (NoSuchElementException ex) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, ex.getMessage(), ex);
    }
    redirect.addFlashAttribute("success", "Bloqueio cadastrado com sucesso.");
    return "redirect:/admin/bloqueios";
  }

  @PostMapping("/{id}/excluir")
  public String delete(@PathVariable Long id, RedirectAttributes redirect) {
    try {
      blockService.delete(id);
    } catch (NoSuchElementException ex) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, ex.getMessage(), ex);
    }
    redirect.addFlashAttribute("success", "Bloqueio removido com sucesso.");
    return "redirect:/admin/bloqueios";
  }

  private void addFormOptions(Model model) {
    model.addAttribute("barbers", barbeiroRepository.findAll());
    model.addAttribute("types", TipoBloqueio.values());
    model.addAttribute("days", DayOfWeek.values());
  }

  private void validate(BlockForm form, BindingResult result) {
    if (form.getBarberId() == null) result.reject("block.barber", "Selecione um barbeiro.");
    if (form.getType() == null) {
      result.reject("block.type", "Selecione o tipo de bloqueio.");
      return;
    }
    if (form.getStartTime() == null || form.getEndTime() == null) {
      result.reject("block.time", "Informe o início e o fim do bloqueio.");
      return;
    }
    if (!form.getStartTime().isBefore(form.getEndTime()))
      result.reject("block.time.order", "O horário inicial deve ser anterior ao final.");
    if (form.getType() == TipoBloqueio.PONTUAL) {
      if (form.getDate() == null) result.reject("block.date", "Informe a data do bloqueio.");
      else if (!LocalDateTime.now().isBefore(LocalDateTime.of(form.getDate(), form.getStartTime())))
        result.reject("block.date.past", "A data do bloqueio deve ser futura.");
    } else if (form.getDayOfWeek() == null) {
      result.reject("block.day", "Selecione o dia da semana para o bloqueio recorrente.");
    }
  }
}
