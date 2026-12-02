package prog2.policia_backend.models;

import prog2.policia_backend.exceptions.ConflictoNegocioException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;

import lombok.Getter;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import prog2.policia_backend.exceptions.OperacionNoPermitidaException;
import prog2.policia_backend.enums.MotivoBajaPersona;
import prog2.policia_backend.enums.Habilitacion;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Asaltante extends EntidadAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nombre;

    @ManyToOne
    private Banda banda;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "abogado_defensor_id")
    private Usuario abogadoDefensor;
    @Column(unique = true)
    private String codigo;
    private boolean activo = true;

    @Enumerated(EnumType.STRING)
    private MotivoBajaPersona motivoBaja;

    public Asaltante(String nombre, Banda banda) {
        cambiarNombre(nombre);
        if (banda != null) {
            cambiarBanda(banda);
        }
    }

    public void asignarCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            throw new OperacionNoPermitidaException("El código del asaltante es obligatorio.");
        }
        if (this.codigo != null && !this.codigo.equals(codigo)) {
            throw new OperacionNoPermitidaException("El código definitivo no puede modificarse.");
        }
        this.codigo = codigo;
    }

    public void cambiarNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new OperacionNoPermitidaException("El nombre del asaltante es obligatorio.");
        }
        this.nombre = nombre;
    }

    public void cambiarBanda(Banda banda) {
        if (banda == null) {
            throw new OperacionNoPermitidaException("La banda es obligatoria para asignar un asaltante.");
        }
        if (!banda.isActivo()) {
            throw new ConflictoNegocioException(
                    "BandaInactivaException",
                    "No se puede asignar, la banda está dada de baja");
        }
        this.banda = banda;
    }

    public void quitarDeBanda() {
        this.banda = null;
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
        if (motivo != MotivoBajaPersona.FALLECIMIENTO) {
            throw new ConflictoNegocioException(
                    "MotivoBajaAsaltanteInvalidoException",
                    "Un asaltante solo puede ser dado de baja por fallecimiento");
        }
    }

    public void darDeBaja(MotivoBajaPersona motivo) {
        validarPuedeDarseDeBaja(motivo);
        this.activo = false;
        this.motivoBaja = motivo;
    }

    public void asignarAbogadoDefensor(Usuario abogado) {
        if (abogado == null) {
            throw new OperacionNoPermitidaException("El abogado defensor es obligatorio para asignarlo.");
        }
        if (abogado.getRol() == null || !abogado.getRol().tieneHabilitacion(Habilitacion.DEFENSA)
                || !Boolean.TRUE.equals(abogado.getRol().getActivo())) {
            throw new ConflictoNegocioException("RolAbogadoInvalidoException", "El defensor debe tener usuario y rol activos y habilitación para defensa");
        }
        if (!abogado.isActivo()) {
            throw new ConflictoNegocioException(
                    "AbogadoInactivoException",
                    "El abogado defensor está inactivo");
        }
        this.abogadoDefensor = abogado;
    }

    public void desvincularAbogadoDefensor() {
        this.abogadoDefensor = null;
    }
}
