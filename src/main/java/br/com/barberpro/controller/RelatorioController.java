package br.com.barberpro.controller;

import br.com.barberpro.service.RelatorioService;
import java.time.LocalDate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class RelatorioController {
  private final RelatorioService reportService;

  public RelatorioController(RelatorioService reportService) {
    this.reportService = reportService;
  }

  @GetMapping("/admin/relatorios")
  public String report(
      @RequestParam(required = false) LocalDate start,
      @RequestParam(required = false) LocalDate end,
      Model model) {
    LocalDate selectedEnd = end == null ? LocalDate.now() : end;
    LocalDate selectedStart =
        start == null ? selectedEnd.withDayOfMonth(1) : start;
    model.addAttribute("selectedStart", selectedStart);
    model.addAttribute("selectedEnd", selectedEnd);
    if (selectedStart.isAfter(selectedEnd)) {
      model.addAttribute("error", "A data inicial deve ser anterior ou igual à data final.");
      return "admin/reports";
    }
    model.addAttribute("report", reportService.summarize(selectedStart, selectedEnd));
    return "admin/reports";
  }
}
