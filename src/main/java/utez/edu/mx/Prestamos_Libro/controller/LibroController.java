package utez.edu.mx.Prestamos_Libro.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import utez.edu.mx.Prestamos_Libro.dto.request.CrearLibroDTO;
import utez.edu.mx.Prestamos_Libro.model.Libro;
import utez.edu.mx.Prestamos_Libro.service.LibroService;

@RestController
@RequestMapping("/api/libros")
public class LibroController {

    private final LibroService libroService;

    public LibroController(LibroService libroService) {
        this.libroService = libroService;
    }

    @PostMapping
    public ResponseEntity<Libro> crearLibro(@Valid @RequestBody CrearLibroDTO request) {
        Libro libro = new Libro(request.getTitulo(), request.getEjemplaresDisponibles());
        return ResponseEntity.ok(libroService.guardar(libro));
    }
}