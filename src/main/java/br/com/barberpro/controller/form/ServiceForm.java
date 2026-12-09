package br.com.barberpro.controller.form;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public class ServiceForm {
  @NotBlank(message = "Informe o nome do serviço.")
  @Size(max = 60, message = "O nome deve ter no máximo 60 caracteres.")
  private String name;

  @Min(value = 15, message = "A duração mínima é de 15 minutos.")
  @Max(value = 480, message = "A duração máxima é de 480 minutos.")
  private int durationMinutes = 30;

  @NotNull(message = "Informe o preço.")
  @DecimalMin(value = "0.00", message = "O preço não pode ser negativo.")
  @Digits(integer = 6, fraction = 2, message = "Use até 6 dígitos e 2 casas decimais.")
  private BigDecimal price = BigDecimal.ZERO;

  private boolean active = true;

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public int getDurationMinutes() {
    return durationMinutes;
  }

  public void setDurationMinutes(int durationMinutes) {
    this.durationMinutes = durationMinutes;
  }

  public BigDecimal getPrice() {
    return price;
  }

  public void setPrice(BigDecimal price) {
    this.price = price;
  }

  public boolean isActive() {
    return active;
  }

  public void setActive(boolean active) {
    this.active = active;
  }
}
