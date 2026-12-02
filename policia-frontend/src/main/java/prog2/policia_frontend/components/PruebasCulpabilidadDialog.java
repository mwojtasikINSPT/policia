package prog2.policia_frontend.components;

import java.util.ArrayList;
import java.util.List;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;
import prog2.policia_frontend.clients.CasoJudicialClient;
import prog2.policia_frontend.dtos.PruebaCulpabilidadDTO;
import prog2.policia_frontend.security.PermisosInterfaz;
import prog2.policia_frontend.utils.ErrorBackendUtils;
import prog2.policia_frontend.utils.NormalizadorBusqueda;
import prog2.policia_frontend.utils.NotificacionUtils;

/** Consulta pruebas históricas y confirma presentaciones textuales irreversibles. */
public class PruebasCulpabilidadDialog extends Dialog {
    private final CasoJudicialClient client;
    private final PermisosInterfaz permisos;
    private final String caso;
    private final TextArea descripcion = new TextArea("Descripción de la prueba");
    private final Grid<PruebaCulpabilidadDTO> tabla = new Grid<>(PruebaCulpabilidadDTO.class, false);
    private final PaginadorGrid<PruebaCulpabilidadDTO> paginador = new PaginadorGrid<>(tabla, 10);
    private final Select<String> criterio = new Select<>();
    private final TextField busqueda = new TextField("Buscar");
    private List<PruebaCulpabilidadDTO> datos = List.of();

    public PruebasCulpabilidadDialog(CasoJudicialClient client, PermisosInterfaz permisos,
            String caso, boolean permitirPresentacion) {
        this.client = client;
        this.permisos = permisos;
        this.caso = caso;
        setHeaderTitle("Pruebas de culpabilidad · " + caso);
        setWidth("1050px");
        setMaxWidth("95vw");
        VerticalLayout cuerpo = new VerticalLayout();
        cuerpo.setPadding(false);
        if (permisos.puedeConsultarPruebasCulpabilidad()) {
            tabla.addColumn(PruebaCulpabilidadDTO::getId).setHeader("ID").setAutoWidth(true);
            tabla.addColumn(PruebaCulpabilidadDTO::getDescripcion).setHeader("Descripción").setFlexGrow(2);
            tabla.addColumn(PruebaCulpabilidadDTO::getFiscalCodigo).setHeader("Autor original");
            tabla.addColumn(PruebaCulpabilidadDTO::getFechaPresentacion).setHeader("Presentada");
            tabla.addComponentColumn(p -> new Button("Ver descripción", e -> mostrarDescripcion(p)));
            tabla.setHeight("300px");
            criterio.setLabel("Criterio de búsqueda");
            criterio.setItems("Todas", "Descripción", "Autor original", "Fecha de presentación");
            criterio.setValue("Todas");
            busqueda.setClearButtonVisible(true);
            busqueda.setVisible(false);
            criterio.addValueChangeListener(e -> {
                busqueda.clear();
                busqueda.setVisible(!"Todas".equals(e.getValue()));
                busqueda.setLabel(e.getValue());
            });
            Button limpiar = new Button("Limpiar", e -> {
                criterio.setValue("Todas"); busqueda.clear(); filtrar();
            });
            HorizontalLayout filtros = new HorizontalLayout(criterio, busqueda,
                    new Button("Buscar", e -> filtrar()), limpiar, new Button("Actualizar", e -> cargar()));
            filtros.setAlignItems(HorizontalLayout.Alignment.END);
            cuerpo.add(filtros, tabla, paginador.getControles());
            cargar();
        }
        if (permitirPresentacion && permisos.puedePresentarPruebasCulpabilidad()) {
            descripcion.setRequiredIndicatorVisible(true);
            descripcion.setMaxLength(4000);
            descripcion.setManualValidation(true);
            descripcion.setWidthFull();
            descripcion.setHelperText("Texto obligatorio, hasta 4000 caracteres. Sin archivos adjuntos.");
            cuerpo.add(descripcion, new Button("Presentar prueba", e -> confirmarPresentacion()));
        } else {
            cuerpo.add(new Paragraph("Solo consulta. La presentación requiere un caso abierto asignado al fiscal."));
        }
        add(cuerpo);
        getFooter().add(new Button("Cerrar", e -> close()));
    }

    private void confirmarPresentacion() {
        boolean invalida = descripcion.getValue().isBlank() || descripcion.getValue().length() > 4000;
        descripcion.setInvalid(invalida);
        descripcion.setErrorMessage(invalida ? "Ingrese una descripción de hasta 4000 caracteres." : null);
        if (invalida) { return; }
        ConfirmDialog confirmacion = new ConfirmDialog();
        confirmacion.setHeader("Presentar prueba de culpabilidad");
        confirmacion.setText("Una vez presentada, no podrá modificar ni eliminar esta prueba. ¿Desea continuar?");
        confirmacion.setCancelable(true);
        confirmacion.setCancelText("Cancelar");
        confirmacion.setConfirmText("Confirmar presentación");
        confirmacion.addConfirmListener(e -> presentar());
        confirmacion.open();
    }

    private void presentar() {
        try {
            client.presentarPruebaCulpabilidad(caso, descripcion.getValue().trim());
            descripcion.clear();
            descripcion.setInvalid(false);
            descripcion.setErrorMessage(null);
            cargar();
            NotificacionUtils.mostrarExito("Prueba presentada correctamente.");
        } catch (RestClientResponseException | ResourceAccessException | IllegalArgumentException ex) {
            mostrarError(ex);
        }
    }

    private void cargar() {
        if (!permisos.puedeConsultarPruebasCulpabilidad()) { return; }
        datos = List.of();
        filtrar();
        try { datos = client.consultarPruebasCulpabilidad(caso); filtrar(); }
        catch (RestClientResponseException | ResourceAccessException ex) { mostrarError(ex); }
    }

    private void filtrar() {
        String texto = NormalizadorBusqueda.normalizar(busqueda.getValue());
        List<PruebaCulpabilidadDTO> filtrados = new ArrayList<>();
        for (PruebaCulpabilidadDTO prueba : datos) {
            Object valor = switch (criterio.getValue()) {
                case "Descripción" -> prueba.getDescripcion();
                case "Autor original" -> prueba.getFiscalCodigo();
                case "Fecha de presentación" -> prueba.getFechaPresentacion();
                default -> "";
            };
            if ("Todas".equals(criterio.getValue()) || NormalizadorBusqueda.normalizar(valor).contains(texto)) {
                filtrados.add(prueba);
            }
        }
        paginador.setItems(filtrados);
    }

    private void mostrarDescripcion(PruebaCulpabilidadDTO prueba) {
        Dialog detalle = new Dialog();
        detalle.setHeaderTitle("Prueba " + prueba.getId() + " · Autor original: " + prueba.getFiscalCodigo());
        detalle.setWidth("700px"); detalle.setMaxWidth("95vw");
        Paragraph texto = new Paragraph(prueba.getDescripcion());
        texto.getStyle().set("white-space", "pre-wrap").set("overflow-wrap", "anywhere");
        detalle.add(texto);
        detalle.getFooter().add(new Button("Cerrar", e -> detalle.close()));
        detalle.open();
    }

    private void mostrarError(RuntimeException ex) {
        NotificacionUtils.mostrarAdvertencia(ex instanceof RestClientResponseException
                ? ErrorBackendUtils.obtenerMensaje((RestClientResponseException) ex)
                : ex instanceof ResourceAccessException ? "No se puede conectar con el backend." : ex.getMessage());
    }
}
