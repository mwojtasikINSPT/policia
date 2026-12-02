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

import lombok.Getter;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import prog2.policia_backend.enums.MotivoCierreSucursal;
import prog2.policia_backend.exceptions.OperacionNoPermitidaException;

//Cada Suc pertenece a una EBa
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Sucursal extends EntidadAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String domicilio;
    private Integer cantEmpleados;

    @ManyToOne
    private EntidadBancaria entidadBancaria;
    private boolean activo = true;

    @Column(unique = true)
    private String codigo;

    @Enumerated(EnumType.STRING)
    private MotivoCierreSucursal motivoCierre;

    public Sucursal(String domicilio, Integer cantEmpleados, EntidadBancaria entidadBancaria) {
        cambiarDomicilio(domicilio);
        actualizarCantidadEmpleados(cantEmpleados);
        cambiarEntidadBancaria(entidadBancaria);
    }

    public void asignarCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            throw new OperacionNoPermitidaException("El código de la sucursal es obligatorio.");
        }
        if (this.codigo != null && !this.codigo.equals(codigo)) {
            throw new OperacionNoPermitidaException("El código definitivo no puede modificarse.");
        }
        this.codigo = codigo;
    }

    public void cambiarDomicilio(String domicilio) {
        if (domicilio == null || domicilio.isBlank()) {
            throw new OperacionNoPermitidaException("El domicilio de la sucursal es obligatorio");
        }
        this.domicilio = domicilio;
    }

    public void actualizarCantidadEmpleados(Integer cantidad) {
        if (cantidad == null || cantidad < 0) {
            throw new OperacionNoPermitidaException("La cantidad de empleados no puede ser negativa ni nula");
        }
        this.cantEmpleados = cantidad;
    }

    public void cambiarEntidadBancaria(EntidadBancaria entidadBancaria) {
        if (entidadBancaria == null) {
            throw new OperacionNoPermitidaException("La sucursal debe pertenecer a una entidad bancaria");
        }
        if (!entidadBancaria.isActivo()) {
            throw new ConflictoNegocioException("EntidadInactivaException", "La entidad se encuentra inactiva.");
        }
        this.entidadBancaria = entidadBancaria;
    }

    public void validarPuedeCerrarse(MotivoCierreSucursal motivo) {
        if (!activo) {
            throw new ConflictoNegocioException(
                    "SucursalYaCerradaException",
                    "La sucursal ya está cerrada.");
        }
        if (motivo == null) {
            throw new ConflictoNegocioException(
                    "MotivoCierreSucursalObligatorioException",
                    "El motivo de cierre es obligatorio");
        }
    }

    public void cerrar(MotivoCierreSucursal motivo) {
        validarPuedeCerrarse(motivo);
        this.activo = false;
        this.motivoCierre = motivo;
    }

    public void reactivar() {
        if (activo) {
            throw new ConflictoNegocioException(
                    "SucursalYaActivaException",
                    "La sucursal ya está activa");
        }
        if (motivoCierre == MotivoCierreSucursal.CIERRE_DEFINITIVO) {
            throw new ConflictoNegocioException(
                    "SucursalNoReactivableException",
                    "La sucursal tiene cierre definitivo y no puede reabrirse");
        }
        this.activo = true;
        this.motivoCierre = null;
    }
}
