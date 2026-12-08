package br.com.barberpro.controller;

import br.com.barberpro.controller.form.ServiceForm;
import br.com.barberpro.service.ServicoAdminService;
import jakarta.validation.Valid;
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
@RequestMapping("/admin/servicos")
public class ServicoAdminController {
  private final ServicoAdminService service;

  public ServicoAdminController(ServicoAdminService service) {
    this.service = service;
  }

  @GetMapping
  public String list(Model model) {
    model.addAttribute("services", service.findAll());
    return "admin/services";
  }

  @GetMapping("/novo")
  public String newService(Model model) {
    model.addAttribute("serviceForm", new ServiceForm());
    return "admin/service-form";
  }

  @GetMapping("/{id}/editar")
  public String editService(@PathVariable Long id, Model model) {
    try {
      model.addAttribute("serviceForm", service.formFor(id));
    } catch (NoSuchElementException ex) {
      throw notFound(ex);
    }
    model.addAttribute("serviceId", id);
    return "admin/service-form";
  }

  @PostMapping
  public String create(
      @Valid @ModelAttribute("serviceForm") ServiceForm form,
      BindingResult result,
      RedirectAttributes redirect) {
    if (result.hasErrors()) return "admin/service-form";
    service.create(form);
    redirect.addFlashAttribute("success", "Serviço cadastrado com sucesso.");
    return "redirect:/admin/servicos";
  }

  @PostMapping("/{id}/editar")
  public String update(
      @PathVariable Long id,
      @Valid @ModelAttribute("serviceForm") ServiceForm form,
      BindingResult result,
      Model model,
      RedirectAttributes redirect) {
    if (result.hasErrors()) {
      model.addAttribute("serviceId", id);
      return "admin/service-form";
    }
    try {
      service.update(id, form);
    } catch (NoSuchElementException ex) {
      throw notFound(ex);
    }
    redirect.addFlashAttribute("success", "Serviço atualizado com sucesso.");
    return "redirect:/admin/servicos";
  }

  @PostMapping("/{id}/status")
  public String toggleStatus(@PathVariable Long id, RedirectAttributes redirect) {
    try {
      service.toggleActive(id);
    } catch (NoSuchElementException ex) {
      throw notFound(ex);
    }
    redirect.addFlashAttribute("success", "Status do serviço atualizado.");
    return "redirect:/admin/servicos";
  }

  private ResponseStatusException notFound(NoSuchElementException cause) {
    return new ResponseStatusException(HttpStatus.NOT_FOUND, "Serviço não encontrado.", cause);
  }
}
