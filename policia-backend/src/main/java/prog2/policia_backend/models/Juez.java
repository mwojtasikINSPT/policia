package prog2.policia_backend.models;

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
import lombok.NoArgsConstructor;

import prog2.policia_backend.enums.MotivoBajaPersona;
import prog2.policia_backend.exceptions.FechaFuturaException;
import prog2.policia_backend.exceptions.MotivoBajaObligatorioException;
import prog2.policia_backend.exceptions.PersonaNoReactivableException;
import prog2.policia_backend.exceptions.PersonaYaActivaException;
import prog2.policia_backend.exceptions.PersonaYaInactivaException;

@Entity
@Getter
@NoArgsConstructor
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
        this.nombre = nombre;
        cambiarJuezDesde(juezDesde);
    }

    public void darDeBaja(MotivoBajaPersona motivo) {
        if (motivo == null) {
            throw new MotivoBajaObligatorioException();
        }
        if (!activo) {
            throw new PersonaYaInactivaException();
        }

        this.activo = false;
        this.motivoBaja = motivo;
    }

    public void reactivar() {
        if (motivoBaja == MotivoBajaPersona.FALLECIMIENTO) {
            throw new PersonaNoReactivableException();
        }
        if (activo) {
            throw new PersonaYaActivaException();
        }

        this.activo = true;
        this.motivoBaja = null;
    }

    public void cambiarNombre(String nombre) {
        this.nombre = nombre;
    }

    public void cambiarJuezDesde(LocalDate fecha) {
        if (fecha != null && fecha.isAfter(LocalDate.now())) {
            throw new FechaFuturaException();
        }

        this.juezDesde = fecha;
    }

    public void asignarCodigo(String codigo) {
        this.codigo = codigo;
    }

    public int calcularAniosServicio() {
        if (juezDesde == null) {
            return 0;
        }

        return Period.between(juezDesde, LocalDate.now()).getYears();
    }
}
