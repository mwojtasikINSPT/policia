package prog2.policia_backend.models;

import prog2.policia_backend.exceptions.ConflictoNegocioException;
import lombok.Getter;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import prog2.policia_backend.enums.MotivoBajaContrato;
import prog2.policia_backend.exceptions.OperacionNoPermitidaException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

import java.time.LocalDate;

//relación entre Vigilante y Sucursal: Vigilante 1 - N ContratoVigilancia N ─ 1 Sucursal
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ContratoVigilancia extends EntidadAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDate fecha;
    private Boolean conArma;
    @Column(unique = true)
    private String codigo;

    @ManyToOne
    private Usuario vigilante;

    @ManyToOne
    private Sucursal sucursal;

    private Boolean activo = true;

    @Enumerated(EnumType.STRING)
    private MotivoBajaContrato motivoBaja;

    public ContratoVigilancia(LocalDate fecha, Boolean conArma, Usuario vigilante, Sucursal sucursal) {
        validarFecha(fecha);
        validarConArma(conArma);
        validarVigilante(vigilante);
        validarSucursal(sucursal);
        this.fecha = fecha;
        this.conArma = conArma;
        this.vigilante = vigilante;
        this.sucursal = sucursal;
    }

    public void validarActivo() {
        if (!Boolean.TRUE.equals(activo)) {
            throw new ConflictoNegocioException("ContratoVigilanciaCumplidoException", "No se puede eliminar un contrato de vigilancia ya iniciado o cumplido");
        }
    }

    public void validarModificable() {
        validarActivo();
        if (fecha == null || fecha.isBefore(LocalDate.now())) {
            throw new ConflictoNegocioException("ContratoVigilanciaCumplidoException", "No se puede eliminar un contrato de vigilancia ya iniciado o cumplido");
        }
    }

    public void validarFecha(LocalDate fecha) {
        if (fecha == null) {
            throw new OperacionNoPermitidaException("La fecha del contrato es obligatoria.");
        }
        if (fecha.isBefore(LocalDate.now())) {
            throw new ConflictoNegocioException(
                    "FechaPasadaException",
                    "La fecha a guardar no puede ser pasada.");
        }
    }

    public void validarPuedeDarseDeBaja(MotivoBajaContrato motivo) {
        if (!Boolean.TRUE.equals(activo)) {
            throw new ConflictoNegocioException("ContratoVigilanciaCumplidoException", "No se puede eliminar un contrato de vigilancia ya iniciado o cumplido");
        }
        if (fecha == null) {
            throw new OperacionNoPermitidaException("La fecha del contrato es obligatoria.");
        }
        if (fecha.isBefore(LocalDate.now())) {
            throw new ConflictoNegocioException("ContratoVigilanciaCumplidoException", "No se puede eliminar un contrato de vigilancia ya iniciado o cumplido");
        }
        if (motivo == null) {
            throw new ConflictoNegocioException("MotivoBajaObligatorioException", "El motivo de baja es obligatorio");
        }
    }

    public void darDeBaja(MotivoBajaContrato motivo) {
        validarPuedeDarseDeBaja(motivo);
        this.activo = false;
        this.motivoBaja = motivo;
    }

    public void cambiarVigilante(Usuario vigilante) {
        validarVigilante(vigilante);
        this.vigilante = vigilante;
    }

    public void cambiarSucursal(Sucursal sucursal) {
        validarSucursal(sucursal);
        this.sucursal = sucursal;
    }

    public void cambiarFecha(LocalDate fecha) {
        validarFecha(fecha);
        this.fecha = fecha;
    }

    public void actualizarConArma(Boolean conArma) {
        validarConArma(conArma);
        this.conArma = conArma;
    }

    public void asignarCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            throw new OperacionNoPermitidaException("El código del contrato es obligatorio.");
        }
        if (this.codigo != null && !this.codigo.equals(codigo)) {
            throw new OperacionNoPermitidaException("El código definitivo no puede modificarse.");
        }
        this.codigo = codigo;
    }

    private void validarConArma(Boolean conArma) {
        if (conArma == null) {
            throw new OperacionNoPermitidaException("Debe indicar si el contrato requiere arma.");
        }
    }

    private void validarVigilante(Usuario vigilante) {
        if (vigilante == null) {
            throw new OperacionNoPermitidaException("El vigilante del contrato es obligatorio.");
        }
    }

    private void validarSucursal(Sucursal sucursal) {
        if (sucursal == null) {
            throw new OperacionNoPermitidaException("La sucursal del contrato es obligatoria.");
        }
    }
}
