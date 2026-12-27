package utez.edu.mx.Prestamos_Libro.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CrearLectorDTO {

    @NotBlank(message = "El nombre del lector es obligatorio.")
    @Size(max = 255, message = "El nombre admite máximo 255 caracteres.")
    private String nombre;

    private boolean activo = true;

    private boolean membresiaPremium = false;

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }

    public boolean isMembresiaPremium() { return membresiaPremium; }
    public void setMembresiaPremium(boolean membresiaPremium) { this.membresiaPremium = membresiaPremium; }
}
