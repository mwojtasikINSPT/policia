package prog2.policia_backend.models;

import lombok.Getter;
import lombok.NoArgsConstructor;
import prog2.policia_backend.enums.MotivoBajaContrato;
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
@NoArgsConstructor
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
        this.fecha = fecha;
        this.conArma = conArma;
        this.vigilante = vigilante;
        this.sucursal = sucursal;
    }

    public void darDeBaja(MotivoBajaContrato motivo) {
        this.activo = false;
        this.motivoBaja = motivo;
    }

    public void cambiarVigilante(Usuario vigilante) {
        this.vigilante = vigilante;
    }

    public void cambiarSucursal(Sucursal sucursal) {
        this.sucursal = sucursal;
    }

    public void cambiarFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public void actualizarConArma(Boolean conArma) {
        this.conArma = conArma;
    }

    public void asignarCodigo(String codigo) {
        this.codigo = codigo;
    }
}
