package pe.edu.magistra.model;

import java.time.LocalDateTime;

public record FilaHistorial(LocalDateTime fecha, String tema, int correctas, int total,
                            double puntaje, int segundos) {}
