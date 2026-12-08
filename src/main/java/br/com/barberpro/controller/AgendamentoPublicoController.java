package br.com.barberpro.controller;

import br.com.barberpro.controller.form.AppointmentForm;
import br.com.barberpro.database.model.Agendamento;
import br.com.barberpro.database.repository.BarbeiroRepository;
import br.com.barberpro.database.repository.ServicoRepository;
import br.com.barberpro.service.AgendamentoPublicoService;
import jakarta.validation.Valid;
import java.time.LocalDate;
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
@RequestMapping("/agendar")
public class AgendamentoPublicoController {
  private final AgendamentoPublicoService bookingService;
  private final BarbeiroRepository barbeiroRepository;
  private final ServicoRepository servicoRepository;

  public AgendamentoPublicoController(
      AgendamentoPublicoService bookingService,
      BarbeiroRepository barbeiroRepository,
      ServicoRepository servicoRepository) {
    this.bookingService = bookingService;
    this.barbeiroRepository = barbeiroRepository;
    this.servicoRepository = servicoRepository;
  }

  @GetMapping({"", "/horarios"})
  public String form(@ModelAttribute("bookingForm") AppointmentForm form, Model model) {
    addOptions(model);
    if (form.getBarberId() != null && form.getServiceId() != null && form.getDate() != null)
      loadAvailability(form, model);
    return "booking";
  }

  @PostMapping
  public String create(
      @Valid @ModelAttribute("bookingForm") AppointmentForm form,
      BindingResult result,
      Model model,
      RedirectAttributes redirect) {
    if (form.getBarberId() == null) result.reject("booking.barber", "Selecione um barbeiro.");
    if (form.getServiceId() == null) result.reject("booking.service", "Selecione um serviço.");
    if (form.getDate() != null && form.getDate().isBefore(LocalDate.now()))
      result.reject("booking.date", "A data do atendimento não pode estar no passado.");
    try {
      form.setAvailableTimes(
          bookingService.availableTimes(form.getBarberId(), form.getServiceId(), form.getDate()));
      if (form.getTime() == null) result.reject("booking.time", "Selecione um horário disponível.");
      else if (!form.getAvailableTimes().contains(form.getTime()))
        result.reject("booking.time.invalid", "Este horário não está mais disponível.");
    } catch (IllegalArgumentException | NoSuchElementException ex) {
      result.reject("booking.unavailable", ex.getMessage());
    }
    if (result.hasErrors()) {
      model.addAttribute("bookingErrors", result.getAllErrors());
      addOptions(model);
      return "booking";
    }
    Agendamento appointment = bookingService.book(form);
    redirect.addAttribute("token", appointment.getTokenAcesso());
    return "redirect:/agendar/confirmado/{token}";
  }

  @GetMapping("/confirmado/{token}")
  public String confirmation(@PathVariable String token, Model model) {
    try {
      model.addAttribute("appointment", bookingService.findByToken(token));
    } catch (NoSuchElementException ex) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Agendamento não encontrado.", ex);
    }
    return "booking-confirmation";
  }

  private void addOptions(Model model) {
    model.addAttribute("barbers", barbeiroRepository.findAll());
    model.addAttribute("services", servicoRepository.findAllByAtivoTrueOrderByIdAsc());
    model.addAttribute("minDate", LocalDate.now().toString());
  }

  private void loadAvailability(AppointmentForm form, Model model) {
    try {
      form.setAvailableTimes(
          bookingService.availableTimes(form.getBarberId(), form.getServiceId(), form.getDate()));
      if (form.getAvailableTimes().isEmpty())
        model.addAttribute("availabilityMessage", "Não há horários disponíveis para esta seleção.");
    } catch (IllegalArgumentException | NoSuchElementException ex) {
      form.setAvailableTimes(java.util.List.of());
      model.addAttribute("availabilityMessage", ex.getMessage());
    }
  }
}
