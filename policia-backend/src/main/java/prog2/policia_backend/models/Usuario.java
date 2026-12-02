package prog2.policia_backend.models;

import prog2.policia_backend.exceptions.ConflictoNegocioException;
import java.time.LocalDate;
import java.time.Period;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import prog2.policia_backend.enums.MotivoBajaPersona;
import prog2.policia_backend.exceptions.OperacionNoPermitidaException;
import prog2.policia_backend.exceptions.EdadInvalidaException;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Usuario extends EntidadAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String codigo;

    private String nombre;
    private String password;

    @ManyToOne
    @JoinColumn(name = "rol_id", nullable = false, updatable = false)
    private Rol rol;

    private boolean activo = true;

    @Enumerated(EnumType.STRING)
    private MotivoBajaPersona motivoBaja;

    @Column(nullable = true)
    private LocalDate fechaNacimiento;

    public Usuario(String nombre, LocalDate fechaNacimiento, Rol rol) {
        cambiarNombre(nombre);
        cambiarFechaNacimiento(fechaNacimiento);
        asignarRolInicial(rol);
    }

    public void asignarCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            throw new OperacionNoPermitidaException("El código del usuario es obligatorio.");
        }
        if (this.codigo != null && !this.codigo.equals(codigo)) {
            throw new OperacionNoPermitidaException("El código definitivo no puede modificarse.");
        }
        this.codigo = codigo;
    }

    public void cambiarNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new OperacionNoPermitidaException("El nombre del usuario es obligatorio.");
        }
        this.nombre = nombre;
    }

    public void cambiarFechaNacimiento(LocalDate fechaNacimiento) {
        validarFechaNacimiento(fechaNacimiento);
        this.fechaNacimiento = fechaNacimiento;
    }

    public void cambiarPassword(String passwordCodificada) {
        if (passwordCodificada == null || passwordCodificada.isBlank()) {
            throw new OperacionNoPermitidaException("La contraseña codificada no puede ser nula ni vacía.");
        }
        this.password = passwordCodificada;
    }

    public void asignarRolInicial(Rol rol) {
        if (rol == null) {
            throw new OperacionNoPermitidaException("El rol del usuario es obligatorio.");
        }
        if (this.rol != null) {
            throw new OperacionNoPermitidaException("No se puede cambiar el rol de un usuario existente.");
        }
        this.rol = rol;
    }

    public void validarActivo() {
        if (!activo) {
            throw new ConflictoNegocioException(
                    "PersonaInactivaException",
                    "No se puede modificar, la persona está dada de baja");
        }
    }

    public void validarPuedeDarseDeBaja(MotivoBajaPersona motivo) {
        if (!activo) {
            throw new ConflictoNegocioException(
                    "PersonaYaInactivaException",
                    "La persona ya está dada de baja");
        }
        if (motivo == null) {
            throw new ConflictoNegocioException("MotivoBajaObligatorioException", "El motivo de baja es obligatorio");
        }
    }

    public void darDeBaja(MotivoBajaPersona motivo) {
        validarPuedeDarseDeBaja(motivo);
        this.activo = false;
        this.motivoBaja = motivo;
    }

    public void reactivar() {
        if (activo) {
            throw new ConflictoNegocioException(
                    "PersonaYaActivaException",
                    "La persona ya está activa");
        }
        if (motivoBaja == MotivoBajaPersona.FALLECIMIENTO) {
            throw new ConflictoNegocioException(
                    "PersonaNoReactivableException",
                    "La persona no puede ser reactivada porque su baja es definitiva");
        }
        this.activo = true;
        this.motivoBaja = null;
    }

    public int getEdad() {
        if (fechaNacimiento == null) {
            return 0;
        }

        return Period.between(fechaNacimiento, LocalDate.now()).getYears();
    }

    private void validarFechaNacimiento(LocalDate fechaNacimiento) {
        if (fechaNacimiento == null || fechaNacimiento.isAfter(LocalDate.now())) {
            throw new EdadInvalidaException();
        }
        int edad = Period.between(fechaNacimiento, LocalDate.now()).getYears();
        if (edad < 18 || edad > 70) {
            throw new EdadInvalidaException();
        }
    }
}
