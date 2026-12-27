package utez.edu.mx.Prestamos_Libro;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import utez.edu.mx.Prestamos_Libro.model.EstadoPrestamo;
import utez.edu.mx.Prestamos_Libro.model.Lector;
import utez.edu.mx.Prestamos_Libro.model.Libro;
import utez.edu.mx.Prestamos_Libro.model.Prestamo;
import utez.edu.mx.Prestamos_Libro.repository.LectorRepository;
import utez.edu.mx.Prestamos_Libro.repository.LibroRepository;
import utez.edu.mx.Prestamos_Libro.repository.PrestamoRepository;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Pruebas de la API completa: HTTP, reglas de negocio y base de datos. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PrestamosApiTests {

    private static final long NO_EXISTE = 999_999L;

    @Autowired private MockMvc mvc;
    @Autowired private LectorRepository lectores;
    @Autowired private LibroRepository libros;
    @Autowired private PrestamoRepository prestamos;

    private Lector lector(boolean activo, boolean premium) {
        return lectores.save(new Lector("Ana", activo, premium));
    }

    private Libro libro(int ejemplares) {
        return libros.save(new Libro("Pedro Páramo", ejemplares));
    }

    private Prestamo prestamo(Lector lector, Libro libro, LocalDate limite, EstadoPrestamo estado) {
        return prestamos.save(new Prestamo(lector, libro, limite.minusDays(14), limite, estado));
    }

    private ResultActions solicitar(Long lectorId, Long libroId) throws Exception {
        return mvc.perform(post("/api/prestamos/solicitar")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"lectorId\":" + lectorId + ",\"libroId\":" + libroId + "}"));
    }

    // --- Solicitar ---

    @Test
    void solicitarCreaElPrestamoPorCatorceDiasYDescuentaUnEjemplar() throws Exception {
        Lector lector = lector(true, false);
        Libro libro = libro(2);
        LocalDate hoy = LocalDate.now();

        solicitar(lector.getId(), libro.getId())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombreLector").value("Ana"))
                .andExpect(jsonPath("$.tituloLibro").value("Pedro Páramo"))
                .andExpect(jsonPath("$.estado").value("PRESTADO"))
                .andExpect(jsonPath("$.fechaDevolucionMaxima").value(hoy.plusDays(14).toString()));

        assertEquals(1, libros.findById(libro.getId()).orElseThrow().getEjemplaresDisponibles());
    }

    @Test
    void solicitarSinDatosDevuelveLosCamposQueFaltan() throws Exception {
        mvc.perform(post("/api/prestamos/solicitar").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.lectorId").exists())
                .andExpect(jsonPath("$.details.libroId").exists());
    }

    @Test
    void solicitarConLectorOLibroInexistenteDevuelve404() throws Exception {
        solicitar(NO_EXISTE, libro(1).getId()).andExpect(status().isNotFound());
        solicitar(lector(true, false).getId(), NO_EXISTE).andExpect(status().isNotFound());
    }

    @Test
    void unLectorInactivoNoPuedeSolicitar() throws Exception {
        Libro libro = libro(1);
        solicitar(lector(false, false).getId(), libro.getId()).andExpect(status().isBadRequest());
        assertEquals(1, libro.getEjemplaresDisponibles());
    }

    @Test
    void noSePrestaUnLibroSinEjemplares() throws Exception {
        solicitar(lector(true, false).getId(), libro(0).getId()).andExpect(status().isBadRequest());
    }

    @ParameterizedTest(name = "premium={0}: máximo {1}")
    @CsvSource({"false, 3", "true, 5"})
    void elLimiteDePrestamosDependeDeLaMembresia(boolean premium, int limite) throws Exception {
        Lector lector = lector(true, premium);
        Libro libro = libro(10);
        for (int i = 0; i < limite; i++) {
            solicitar(lector.getId(), libro.getId()).andExpect(status().isCreated());
        }
        solicitar(lector.getId(), libro.getId()).andExpect(status().isBadRequest());
        assertEquals(10 - limite, libro.getEjemplaresDisponibles());
    }

    // --- Devolver ---

    @Test
    void devolverATiempoRecuperaElEjemplarYMantieneActivoAlLector() throws Exception {
        Lector lector = lector(true, false);
        Libro libro = libro(0);
        Prestamo prestamo = prestamo(lector, libro, LocalDate.now(), EstadoPrestamo.PRESTADO);

        mvc.perform(put("/api/prestamos/devolver/{id}", prestamo.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("DEVUELTO"));

        assertEquals(1, libro.getEjemplaresDisponibles());
        assertTrue(lector.isActivo());
    }

    @Test
    void devolverTardeDesactivaAlLectorHastaQueSeRehabilita() throws Exception {
        Lector lector = lector(true, false);
        Libro libro = libro(0);
        Prestamo prestamo = prestamo(lector, libro, LocalDate.now().minusDays(1), EstadoPrestamo.PRESTADO);

        mvc.perform(put("/api/prestamos/devolver/{id}", prestamo.getId())).andExpect(status().isOk());
        assertFalse(lector.isActivo());
        solicitar(lector.getId(), libro.getId()).andExpect(status().isBadRequest());

        mvc.perform(put("/api/lectores/rehabilitar/{id}", lector.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(true));
        solicitar(lector.getId(), libro.getId()).andExpect(status().isCreated());
    }

    @Test
    void noSePuedeDevolverDosVeces() throws Exception {
        Libro libro = libro(1);
        Prestamo prestamo = prestamo(lector(true, false), libro, LocalDate.now(), EstadoPrestamo.DEVUELTO);

        mvc.perform(put("/api/prestamos/devolver/{id}", prestamo.getId())).andExpect(status().isBadRequest());
        assertEquals(1, libro.getEjemplaresDisponibles());
    }

    // --- Renovar ---

    @Test
    void renovarAgregaSieteDias() throws Exception {
        LocalDate limite = LocalDate.now().plusDays(3);
        Prestamo prestamo = prestamo(lector(true, false), libro(1), limite, EstadoPrestamo.PRESTADO);

        mvc.perform(put("/api/prestamos/renovar/{id}", prestamo.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fechaDevolucionMaxima").value(limite.plusDays(7).toString()));
    }

    @ParameterizedTest
    @EnumSource(value = EstadoPrestamo.class, names = {"VENCIDO", "DEVUELTO"})
    void noSeRenuevaUnPrestamoVencidoODevuelto(EstadoPrestamo estado) throws Exception {
        Prestamo prestamo = prestamo(lector(true, false), libro(1), LocalDate.now(), estado);
        mvc.perform(put("/api/prestamos/renovar/{id}", prestamo.getId())).andExpect(status().isBadRequest());
    }

    @Test
    void noSeRenuevaUnPrestamoAtrasadoAunqueSigaComoPrestado() throws Exception {
        LocalDate ayer = LocalDate.now().minusDays(1);
        Prestamo prestamo = prestamo(lector(true, false), libro(1), ayer, EstadoPrestamo.PRESTADO);

        mvc.perform(put("/api/prestamos/renovar/{id}", prestamo.getId())).andExpect(status().isBadRequest());
        assertEquals(ayer, prestamo.getFechaDevolucionMaxima());
    }

    @Test
    void sePuedeRenovarElUltimoDia() throws Exception {
        Prestamo prestamo = prestamo(lector(true, false), libro(1), LocalDate.now(), EstadoPrestamo.PRESTADO);
        mvc.perform(put("/api/prestamos/renovar/{id}", prestamo.getId())).andExpect(status().isOk());
    }

    // --- Consultar ---

    @Test
    void laListaDeActivosNoIncluyeLosDevueltos() throws Exception {
        Lector lector = lector(true, false);
        Libro libro = libro(1);
        for (EstadoPrestamo estado : EstadoPrestamo.values()) {
            prestamo(lector, libro, LocalDate.now(), estado);
        }

        mvc.perform(get("/api/prestamos/lector/{id}/activos", lector.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[?(@.estado == 'DEVUELTO')]").isEmpty());
    }

    @Test
    void losIdsInexistentesDevuelven404() throws Exception {
        mvc.perform(put("/api/prestamos/devolver/{id}", NO_EXISTE)).andExpect(status().isNotFound());
        mvc.perform(put("/api/prestamos/renovar/{id}", NO_EXISTE)).andExpect(status().isNotFound());
        mvc.perform(put("/api/lectores/rehabilitar/{id}", NO_EXISTE)).andExpect(status().isNotFound());
        mvc.perform(get("/api/prestamos/lector/{id}/activos", NO_EXISTE)).andExpect(status().isNotFound());
    }

    // --- Altas y documentación ---

    @Test
    void sePuedenRegistrarLectoresYLibros() throws Exception {
        mvc.perform(post("/api/lectores").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Luis\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.activo").value(true))
                .andExpect(jsonPath("$.membresiaPremium").value(false));
        mvc.perform(post("/api/libros").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Aura\",\"ejemplaresDisponibles\":3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber());
    }

    @Test
    void lasAltasRechazanDatosInvalidos() throws Exception {
        mvc.perform(post("/api/lectores").contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.nombre").exists());
        mvc.perform(post("/api/libros").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Aura\",\"ejemplaresDisponibles\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.ejemplaresDisponibles").exists());
        mvc.perform(post("/api/libros").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.titulo").exists())
                .andExpect(jsonPath("$.details.ejemplaresDisponibles").exists());
    }

    @Test
    void unAltaNoSobrescribeUnRegistroExistente() throws Exception {
        Libro libro = libro(2);
        mvc.perform(post("/api/libros").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":" + libro.getId() + ",\"titulo\":\"Otro\",\"ejemplaresDisponibles\":9}"))
                .andExpect(status().isOk());
        assertEquals("Pedro Páramo", libro.getTitulo());
        assertEquals(2, libro.getEjemplaresDisponibles());
    }

    @Test
    void swaggerEstaDisponible() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }
}
