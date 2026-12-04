package br.com.barberpro.service;

import br.com.barberpro.database.model.Barbeiro;
import br.com.barberpro.database.model.BloqueioHorario;
import br.com.barberpro.database.repository.BarbeiroRepository;
import br.com.barberpro.database.repository.BloqueioHorarioRepository;
import br.com.barberpro.enums.TipoBloqueio;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.NoSuchElementException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BloqueioHorarioService {
  private final BarbeiroRepository barbeiros;
  private final BloqueioHorarioRepository bloqueios;

  public BloqueioHorarioService(BarbeiroRepository barbeiros, BloqueioHorarioRepository bloqueios) {
    this.barbeiros = barbeiros;
    this.bloqueios = bloqueios;
  }

  public BloqueioHorario bloquear(Long barbeiroId, LocalDateTime inicio, LocalDateTime fim) {
    validarIntervalo(inicio, fim);
    return bloqueios.save(new BloqueioHorario(
        buscarBarbeiro(barbeiroId), TipoBloqueio.PONTUAL, inicio, fim, null));
  }

  public BloqueioHorario bloquearSemanalmente(
      Long barbeiroId, DayOfWeek dia, LocalTime inicio, LocalTime fim) {
    if (dia == null || inicio == null || fim == null || !inicio.isBefore(fim)) {
      throw new IllegalArgumentException("Informe o dia da semana e um intervalo válido.");
    }
    LocalDate referencia = LocalDate.of(2000, 1, 3).plusDays(dia.getValue() - 1);
    return bloqueios.save(new BloqueioHorario(buscarBarbeiro(barbeiroId), TipoBloqueio.RECORRENTE,
        referencia.atTime(inicio), referencia.atTime(fim), dia.getValue()));
  }

  public void remover(Long id) {
    BloqueioHorario bloqueio = bloqueios.findById(id)
        .orElseThrow(() -> new NoSuchElementException("Bloqueio não encontrado."));
    buscarBarbeiro(bloqueio.getBarbeiro().getId());
    bloqueios.delete(bloqueio);
  }

  private Barbeiro buscarBarbeiro(Long id) {
    return barbeiros.bloquearPorId(id)
        .orElseThrow(() -> new NoSuchElementException("Barbeiro não encontrado."));
  }

  private void validarIntervalo(LocalDateTime inicio, LocalDateTime fim) {
    if (inicio == null || fim == null || !inicio.isBefore(fim)) {
      throw new IllegalArgumentException("O início do bloqueio deve ser anterior ao fim.");
    }
  }
}
