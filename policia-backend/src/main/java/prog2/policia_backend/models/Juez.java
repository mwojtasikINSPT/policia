package prog2.policia_backend.models;

import prog2.policia_backend.exceptions.ConflictoNegocioException;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Column;

import java.time.LocalDate;
import java.time.Period;

import lombok.Getter;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import prog2.policia_backend.enums.MotivoBajaPersona;
import prog2.policia_backend.exceptions.OperacionNoPermitidaException;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Juez extends EntidadAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nombre;
    private LocalDate juezDesde;
    private boolean activo = true;

    @Column(unique = true)
    private String codigo;

    @Enumerated(EnumType.STRING)
    private MotivoBajaPersona motivoBaja;

    public Juez(String nombre, LocalDate juezDesde) {
        cambiarNombre(nombre);
        cambiarJuezDesde(juezDesde);
    }

    public void darDeBaja(MotivoBajaPersona motivo) {
        if (motivo == null) {
            throw new ConflictoNegocioException("MotivoBajaObligatorioException", "El motivo de baja es obligatorio");
        }
        if (!activo) {
            throw new ConflictoNegocioException(
                    "PersonaYaInactivaException",
                    "La persona ya está dada de baja");
        }

        this.activo = false;
        this.motivoBaja = motivo;
    }

    public void reactivar() {
        if (motivoBaja == MotivoBajaPersona.FALLECIMIENTO) {
            throw new ConflictoNegocioException(
                    "PersonaNoReactivableException",
                    "La persona no puede ser reactivada porque su baja es definitiva");
        }
        if (activo) {
            throw new ConflictoNegocioException(
                    "PersonaYaActivaException",
                    "La persona ya está activa");
        }

        this.activo = true;
        this.motivoBaja = null;
    }

    public void cambiarNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new OperacionNoPermitidaException("El nombre del juez es obligatorio.");
        }
        this.nombre = nombre;
    }

    public void cambiarJuezDesde(LocalDate fecha) {
        if (fecha == null) {
            throw new OperacionNoPermitidaException("La fecha de inicio del juez es obligatoria.");
        }
        if (fecha.isAfter(LocalDate.now())) {
            throw new ConflictoNegocioException(
                    "FechaFuturaException",
                    "La fecha a guardar no puede ser futura.");
        }

        this.juezDesde = fecha;
    }

    public void asignarCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            throw new OperacionNoPermitidaException("El código del juez es obligatorio.");
        }
        if (this.codigo != null && !this.codigo.equals(codigo)) {
            throw new OperacionNoPermitidaException("El código definitivo no puede modificarse.");
        }
        this.codigo = codigo;
    }

    public int calcularAniosServicio() {
        if (juezDesde == null) {
            return 0;
        }

        return Period.between(juezDesde, LocalDate.now()).getYears();
    }
}
