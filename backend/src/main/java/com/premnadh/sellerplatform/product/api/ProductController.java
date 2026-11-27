package com.premnadh.sellerplatform.product.api;

import com.premnadh.sellerplatform.product.api.dto.CreateProductRequest;
import com.premnadh.sellerplatform.product.api.dto.ProductResponse;
import com.premnadh.sellerplatform.product.api.dto.UpdateProductRequest;
import com.premnadh.sellerplatform.product.api.dto.UpdateProductStatusRequest;
import com.premnadh.sellerplatform.product.application.ProductService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/products")
@Tag(name = "Products", description = "Seller-scoped product catalogue operations.")
@SecurityRequirement(name = "bearerAuth")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @Operation(summary = "Create a product", description = "Creates a product owned by the authenticated seller.")
    @PostMapping
    public ResponseEntity<ProductResponse> createProduct(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateProductRequest request
    ) {
        UUID sellerId = getAuthenticatedSellerId(jwt);

        var product = productService.createProduct(
                sellerId,
                request.sku(),
                request.name(),
                request.description(),
                request.price(),
                request.currency()
        );

        return ResponseEntity
                .created(URI.create("/api/v1/products/" + product.getId()))
                .body(ProductResponse.from(product));
    }

    @Operation(summary = "List products", description = "Returns the products belonging to the authenticated seller.")
    @GetMapping
    public ResponseEntity<List<ProductResponse>> getProducts(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID sellerId = getAuthenticatedSellerId(jwt);

        List<ProductResponse> products = productService
                .getProductsBySeller(sellerId)
                .stream()
                .map(ProductResponse::from)
                .toList();

        return ResponseEntity.ok(products);
    }

    @Operation(summary = "Get a product", description = "Returns a product owned by the authenticated seller.")
    @GetMapping("/{productId}")
    public ResponseEntity<ProductResponse> getProduct(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID productId
    ) {
        UUID sellerId = getAuthenticatedSellerId(jwt);

        var product = productService.getProductById(sellerId, productId);

        return ResponseEntity.ok(ProductResponse.from(product));
    }

    @Operation(summary = "Update a product", description = "Updates the details of a seller-owned product.")
    @PutMapping("/{productId}")
    public ResponseEntity<ProductResponse> updateProduct(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID productId,
            @Valid @RequestBody UpdateProductRequest request
    ) {
        UUID sellerId = getAuthenticatedSellerId(jwt);

        var product = productService.updateProduct(
                sellerId,
                productId,
                request.name(),
                request.description(),
                request.price(),
                request.currency()
        );

        return ResponseEntity.ok(ProductResponse.from(product));
    }

    @Operation(summary = "Update product status", description = "Changes the status of a seller-owned product.")
    @PatchMapping("/{productId}/status")
    public ResponseEntity<ProductResponse> updateProductStatus(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID productId,
            @Valid @RequestBody UpdateProductStatusRequest request
    ) {
        UUID sellerId = getAuthenticatedSellerId(jwt);

        var product = productService.updateProductStatus(
                sellerId,
                productId,
                request.status()
        );

        return ResponseEntity.ok(ProductResponse.from(product));
    }

    private UUID getAuthenticatedSellerId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
