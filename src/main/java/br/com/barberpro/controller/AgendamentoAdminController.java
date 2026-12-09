package br.com.barberpro.controller;

import br.com.barberpro.enums.StatusAgendamento;
import br.com.barberpro.service.AgendamentoAdminService;
import java.time.LocalDate;
import java.util.NoSuchElementException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AgendamentoAdminController {
  private final AgendamentoAdminService appointmentService;

  public AgendamentoAdminController(AgendamentoAdminService appointmentService) {
    this.appointmentService = appointmentService;
  }

  @GetMapping("/agenda")
  public String agenda(
      @RequestParam(required = false) LocalDate date, Model model) {
    LocalDate selectedDate = date == null ? LocalDate.now() : date;
    model.addAttribute("selectedDate", selectedDate);
    model.addAttribute("appointments", appointmentService.findForDay(selectedDate));
    return "admin/agenda";
  }

  @GetMapping("/agendamentos")
  public String appointments(
      @RequestParam(required = false) LocalDate date, Model model) {
    LocalDate selectedDate = date == null ? LocalDate.now() : date;
    model.addAttribute("selectedDate", selectedDate);
    model.addAttribute("appointments", appointmentService.findForDay(selectedDate));
    return "admin/appointments";
  }

  @PostMapping("/agendamentos/{id}/status")
  public String changeStatus(
      @PathVariable Long id,
      @RequestParam StatusAgendamento status,
      @RequestParam LocalDate date,
      RedirectAttributes redirect) {
    try {
      appointmentService.changeStatus(id, status);
    } catch (NoSuchElementException ex) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, ex.getMessage(), ex);
    } catch (IllegalArgumentException | IllegalStateException ex) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage(), ex);
    }
    redirect.addAttribute("date", date.toString());
    redirect.addFlashAttribute("success", "Status do agendamento atualizado.");
    return "redirect:/admin/agendamentos";
  }
}
