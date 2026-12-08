package br.com.barberpro.controller.form;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class AppointmentForm {
  private Long barberId;
  private Long serviceId;
  @NotNull(message = "Selecione a data do atendimento.")
  private LocalDate date = LocalDate.now().plusDays(1);
  private LocalTime time;
  @NotBlank(message = "Informe seu nome.")
  @Size(max = 100, message = "O nome deve ter no máximo 100 caracteres.")
  private String name;
  @NotBlank(message = "Informe seu e-mail.")
  @Email(message = "Informe um e-mail válido.")
  @Size(max = 254, message = "O e-mail deve ter no máximo 254 caracteres.")
  private String email;
  @NotBlank(message = "Informe seu telefone.")
  @Pattern(regexp = "[+0-9() .-]{8,20}", message = "Informe um telefone válido.")
  private String phone;
  private List<LocalTime> availableTimes = new ArrayList<>();

  public Long getBarberId() {
    return barberId;
  }

  public void setBarberId(Long barberId) {
    this.barberId = barberId;
  }

  public Long getServiceId() {
    return serviceId;
  }

  public void setServiceId(Long serviceId) {
    this.serviceId = serviceId;
  }

  public LocalDate getDate() {
    return date;
  }

  public void setDate(LocalDate date) {
    this.date = date;
  }

  public LocalTime getTime() {
    return time;
  }

  public void setTime(LocalTime time) {
    this.time = time;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getEmail() {
    return email;
  }

  public void setEmail(String email) {
    this.email = email;
  }

  public String getPhone() {
    return phone;
  }

  public void setPhone(String phone) {
    this.phone = phone;
  }

  public List<LocalTime> getAvailableTimes() {
    return availableTimes;
  }

  public void setAvailableTimes(List<LocalTime> availableTimes) {
    this.availableTimes = availableTimes == null ? new ArrayList<>() : availableTimes;
  }
}
