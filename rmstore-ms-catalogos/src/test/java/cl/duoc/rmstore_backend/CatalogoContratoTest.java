package cl.duoc.rmstore_backend;

import cl.duoc.rmstore_backend.controller.*;
import cl.duoc.rmstore_backend.model.*;
import cl.duoc.rmstore_backend.service.*;
import cl.duoc.rmstore_backend.repository.*;
import cl.duoc.rmstore_backend.exception.*;
import cl.duoc.rmstore_backend.config.OpenApiConfig;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CatalogoContratoTest {
    private final Categoria categoria = Categoria.builder().id(1L).nombre("Star Wars").build();
    private final Producto producto = Producto.builder().id(1L).nombre("Lego Star Wars - Millennium Falcon").precio(169990.0).stock(12).categoria(categoria).build();

    @Test void categoriaServiceConservaContratoCrud() {
        CategoriaRepository repo=mock(CategoriaRepository.class);
        CategoriaService servicio=new CategoriaService();
        ReflectionTestUtils.setField(servicio,"categoriaRepository",repo);
        when(repo.findAll()).thenReturn(List.of(categoria));
        when(repo.findById(1L)).thenReturn(Optional.of(categoria));
        when(repo.findById(99L)).thenReturn(Optional.empty());
        when(repo.save(categoria)).thenReturn(categoria);
        assertEquals(List.of(categoria),servicio.getAllCategorias());
        assertSame(categoria,servicio.getCategoriaById(1L));
        assertNull(servicio.getCategoriaById(99L));
        assertSame(categoria,servicio.saveCategoria(categoria));
        servicio.deleteCategoria(1L);verify(repo).deleteById(1L);
    }
    @Test void productoServiceConservaContratoCrud() {
        ProductoRepository repo=mock(ProductoRepository.class);
        ProductoService servicio=new ProductoService();
        ReflectionTestUtils.setField(servicio,"productoRepository",repo);
        when(repo.findAll()).thenReturn(List.of(producto));
        when(repo.findById(1L)).thenReturn(Optional.of(producto));
        when(repo.findById(99L)).thenReturn(Optional.empty());
        when(repo.save(producto)).thenReturn(producto);
        assertEquals(List.of(producto),servicio.getAllProductos());
        assertSame(producto,servicio.getProductoById(1L));
        assertNull(servicio.getProductoById(99L));
        assertSame(producto,servicio.saveProducto(producto));
        servicio.deleteProducto(1L);verify(repo).deleteById(1L);
    }
    @Test void categoriaControllerDelegaOperacionesSinModificarDatos() {
        CategoriaService servicio=mock(CategoriaService.class);
        CategoriaController controller=new CategoriaController();
        ReflectionTestUtils.setField(controller,"categoriaService",servicio);
        when(servicio.getAllCategorias()).thenReturn(List.of(categoria));
        when(servicio.getCategoriaById(1L)).thenReturn(categoria);
        when(servicio.saveCategoria(categoria)).thenReturn(categoria);
        assertEquals(List.of(categoria),controller.getAllCategorias());
        assertSame(categoria,controller.getCategoriaById(1L));
        assertSame(categoria,controller.saveCategoria(categoria));
        controller.deleteCategoria(1L);verify(servicio).deleteCategoria(1L);
    }
    @Test void productoControllerDelegaOperacionesSinModificarDatos() {
        ProductoService servicio=mock(ProductoService.class);
        ProductoController controller=new ProductoController();
        ReflectionTestUtils.setField(controller,"productoService",servicio);
        when(servicio.getAllProductos()).thenReturn(List.of(producto));
        when(servicio.getProductoById(1L)).thenReturn(producto);
        when(servicio.saveProducto(producto)).thenReturn(producto);
        assertEquals(List.of(producto),controller.getAllProductos());
        assertSame(producto,controller.getProductoById(1L));
        assertSame(producto,controller.saveProducto(producto));
        controller.deleteProducto(1L);verify(servicio).deleteProducto(1L);
    }
    @Test void erroresIncluyenEstadoMensajeYValidaciones() {
        GlobalExceptionHandler handler=new GlobalExceptionHandler();
        var respuesta=handler.handleNotFound(new ResourceNotFoundException("Categoría inexistente"));
        assertEquals(404,respuesta.getStatusCode().value());
        assertEquals("Categoría inexistente",respuesta.getBody().getMessage());
        assertNotNull(respuesta.getBody().getTimestamp());
        var binding=new BeanPropertyBindingResult(categoria,"categoria");
        binding.addError(new FieldError("categoria","nombre","El nombre es obligatorio"));
        var ex=new MethodArgumentNotValidException(null,binding);
        assertEquals("El nombre es obligatorio",handler.handleValidationExceptions(ex).get("nombre"));
    }
    @Test void documentacionIdentificaLaApi() {
        var api=new OpenApiConfig().customOpenAPI();
        assertEquals("RMSTORE - API Backend",api.getInfo().getTitle());
        assertEquals("1.0",api.getInfo().getVersion());
    }
    @Test void arranqueDelegaArgumentosASpringBoot() {
        try(var spring=mockStatic(org.springframework.boot.SpringApplication.class)) {
            String[] args={"--server.port=0"};
            RmstoreBackendApplication.main(args);
            spring.verify(()->org.springframework.boot.SpringApplication.run(RmstoreBackendApplication.class,args));
        }
    }
}
