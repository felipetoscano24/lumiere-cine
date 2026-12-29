package com.uade.tpo.demo.scheduler;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.uade.tpo.demo.entity.Funcion;
import com.uade.tpo.demo.entity.Pelicula;
import com.uade.tpo.demo.entity.Sala;
import com.uade.tpo.demo.repository.FuncionRepository;
import com.uade.tpo.demo.repository.PeliculaRepository;
import com.uade.tpo.demo.repository.SalaRepository;

// Mantiene siempre una semana de funciones por delante, asi la cartelera nunca queda vacia.
// Corre al arrancar (el server gratis se duerme y se vuelve a prender) y todas las madrugadas.
@Component
public class FuncionesScheduler {

    private static final Logger log = LoggerFactory.getLogger(FuncionesScheduler.class);

    private static final int DIAS = 8;
    private static final int MINUTOS_LIMPIEZA = 30;
    private static final int MAXIMO_POR_SALA_Y_DIA = 4;
    private static final LocalTime PRIMERA_FUNCION = LocalTime.of(13, 0);
    private static final LocalTime ULTIMA_FUNCION = LocalTime.of(22, 30);

    @Autowired
    private FuncionRepository funcionRepository;

    @Autowired
    private PeliculaRepository peliculaRepository;

    @Autowired
    private SalaRepository salaRepository;

    @EventListener(ApplicationReadyEvent.class)
    @Scheduled(cron = "0 0 4 * * *")
    @Transactional
    public void completarSemana() {
        LocalDate hoy = LocalDate.now();
        funcionRepository.borrarViejasSinEntradas(hoy.minusDays(1).atStartOfDay());

        List<Pelicula> peliculas = peliculaRepository.findAll(Sort.by("id"));
        List<Sala> salas = salaRepository.findAll(Sort.by("id"));
        if (peliculas.isEmpty() || salas.isEmpty()) {
            return;
        }

        int creadas = 0;
        for (int i = 0; i < DIAS; i++) {
            creadas += completarDia(hoy.plusDays(i), peliculas, salas);
        }
        log.info("Funciones nuevas creadas: {}.", creadas);
    }

    private int completarDia(LocalDate dia, List<Pelicula> peliculas, List<Sala> salas) {
        int creadas = 0;
        for (int s = 0; s < salas.size(); s++) {
            Sala sala = salas.get(s);
            // Si la sala ya tiene algo ese dia (automatico o cargado por el admin) no se toca.
            if (funcionRepository.existsBySalaIdAndHorarioGreaterThanEqualAndHorarioLessThan(sala.getId(),
                    dia.atStartOfDay(), dia.plusDays(1).atStartOfDay())) {
                continue;
            }

            // Cada sala arranca 10 minutos despues que la anterior.
            LocalDateTime inicio = dia.atTime(PRIMERA_FUNCION).plusMinutes(s * 10L);
            for (int n = 0; n < MAXIMO_POR_SALA_Y_DIA && !inicio.isAfter(dia.atTime(ULTIMA_FUNCION)); n++) {
                // La pelicula sale del dia, la sala y el turno: van rotando y no se repite siempre la misma.
                long turno = dia.toEpochDay() * 5 + s * (long) MAXIMO_POR_SALA_Y_DIA + n;
                Pelicula pelicula = peliculas.get((int) (turno % peliculas.size()));

                Funcion funcion = new Funcion();
                funcion.setPelicula(pelicula);
                funcion.setSala(sala);
                funcion.setHorario(inicio);
                funcion.setIdioma((dia.toEpochDay() + s + n) % 2 == 0 ? "Español Latino" : "Inglés Subtitulado");
                funcion.setFormato(es3D(sala) ? "3D" : "2D");
                funcion.setPrecio_base(precio(sala));
                funcionRepository.save(funcion);
                creadas++;

                int duracion = pelicula.getDuracion() != null ? pelicula.getDuracion() : 120;
                inicio = redondear(inicio.plusMinutes(duracion + MINUTOS_LIMPIEZA));
            }
        }
        return creadas;
    }

    private boolean es3D(Sala sala) {
        return sala.getNombre() != null && sala.getNombre().toUpperCase().contains("3D");
    }

    private BigDecimal precio(Sala sala) {
        if ("VIP".equals(sala.getTipo())) {
            return new BigDecimal("14000.00");
        }
        return new BigDecimal(es3D(sala) ? "11500.00" : "9000.00");
    }

    // Lleva el horario al proximo multiplo de 5 minutos.
    private LocalDateTime redondear(LocalDateTime horario) {
        int resto = horario.getMinute() % 5;
        return resto == 0 ? horario : horario.plusMinutes(5 - resto);
    }
}
