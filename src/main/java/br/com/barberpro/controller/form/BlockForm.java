package br.com.barberpro.controller.form;

import br.com.barberpro.enums.DayOfWeek;
import br.com.barberpro.enums.TipoBloqueio;
import java.time.LocalDate;
import java.time.LocalTime;

public class BlockForm {
  private Long barberId;
  private TipoBloqueio type = TipoBloqueio.PONTUAL;
  private LocalDate date = LocalDate.now();
  private DayOfWeek dayOfWeek;
  private LocalTime startTime;
  private LocalTime endTime;

  public Long getBarberId() {
    return barberId;
  }

  public void setBarberId(Long barberId) {
    this.barberId = barberId;
  }

  public TipoBloqueio getType() {
    return type;
  }

  public void setType(TipoBloqueio type) {
    this.type = type;
  }

  public LocalDate getDate() {
    return date;
  }

  public void setDate(LocalDate date) {
    this.date = date;
  }

  public DayOfWeek getDayOfWeek() {
    return dayOfWeek;
  }

  public void setDayOfWeek(DayOfWeek dayOfWeek) {
    this.dayOfWeek = dayOfWeek;
  }

  public LocalTime getStartTime() {
    return startTime;
  }

  public void setStartTime(LocalTime startTime) {
    this.startTime = startTime;
  }

  public LocalTime getEndTime() {
    return endTime;
  }

  public void setEndTime(LocalTime endTime) {
    this.endTime = endTime;
  }
}
