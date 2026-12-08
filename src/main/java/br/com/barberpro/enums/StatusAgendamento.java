package br.com.barberpro.enums;

public enum StatusAgendamento {
  CONFIRMADO,
  CANCELADO,
  CANCELADO_TARDIO,
  CONCLUIDO,
  FALTA;

  public String getLabel() {
    return switch (this) {
      case CONFIRMADO -> "Confirmado";
      case CANCELADO -> "Cancelado";
      case CANCELADO_TARDIO -> "Cancelado fora do prazo";
      case CONCLUIDO -> "Concluído";
      case FALTA -> "Falta";
    };
  }
}
