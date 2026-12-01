package cl.rmstore.products.controller;

import cl.rmstore.products.config.SecurityConfig;
import cl.rmstore.products.dto.*;
import cl.rmstore.products.service.ProductoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/productos")
@Tag(name = "Productos", description = "Productos comerciales de RMSTORE")
public class ProductoController {
    private final ProductoService service;
    public ProductoController(ProductoService service) { this.service = service; }

    @GetMapping
    @Operation(summary = "Listar productos")
    public List<ProductoResponse> listar() { return service.listar(); }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar un producto por código")
    public ProductoResponse obtener(@PathVariable String id) { return service.obtener(id); }

    @PostMapping
    @Operation(summary = "Crear un producto")
    @SecurityRequirement(name = SecurityConfig.BEARER)
    @ApiResponse(responseCode = "201", description = "Producto creado", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "401", description = "Token ausente o inválido")
    @ApiResponse(responseCode = "403", description = "El rol requiere ADMIN")
    public ResponseEntity<ProductoResponse> crear(@Valid @RequestBody ProductoRequest producto) {
        ProductoResponse creado = service.crear(producto);
        return ResponseEntity.created(URI.create("/api/productos/" + creado.id())).body(creado);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar un producto")
    @SecurityRequirement(name = SecurityConfig.BEARER)
    public ProductoResponse actualizar(@PathVariable String id, @Valid @RequestBody ProductoRequest producto) {
        return service.actualizar(id, producto);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar un producto")
    @SecurityRequirement(name = SecurityConfig.BEARER)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable String id) { service.eliminar(id); }

    @PostMapping("/descontar-stock")
    @SecurityRequirement(name = SecurityConfig.BEARER)
    @ApiResponse(responseCode = "401", description = "Token ausente o inválido")
    @Operation(summary = "Descontar existencias",
            description = "Valida todos los ítems antes de descontar stock en una transacción.")
    public List<ProductoResponse> descontarStock(@Valid @RequestBody DescuentoStockRequest request) {
        return service.descontarStock(request);
    }
}
