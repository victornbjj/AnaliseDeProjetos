package br.com.barberpro.controller.api.dto;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/** Nome, múltiplo de 15 minutos e preço são validados pelo CatalogoService. */
public record NovoServicoDTO(
    String nome,
    @NotNull(message = "informe a duração em minutos") Integer duracaoMinutos,
    BigDecimal preco) {}
