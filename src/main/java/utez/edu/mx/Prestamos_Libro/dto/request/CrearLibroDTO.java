package utez.edu.mx.Prestamos_Libro.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public class CrearLibroDTO {

    @NotBlank(message = "El título del libro es obligatorio.")
    @Size(max = 255, message = "El título admite máximo 255 caracteres.")
    private String titulo;

    @NotNull(message = "Los ejemplares disponibles son obligatorios.")
    @PositiveOrZero(message = "Los ejemplares disponibles no pueden ser negativos.")
    private Integer ejemplaresDisponibles;

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public Integer getEjemplaresDisponibles() { return ejemplaresDisponibles; }
    public void setEjemplaresDisponibles(Integer ejemplaresDisponibles) { this.ejemplaresDisponibles = ejemplaresDisponibles; }
}
