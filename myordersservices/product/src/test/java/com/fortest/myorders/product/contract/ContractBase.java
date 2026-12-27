package com.fortest.myorders.product.contract;

import com.fortest.myorders.product.Product;
import com.fortest.myorders.product.ProductController;
import com.fortest.myorders.product.ProductService;
import io.restassured.module.mockmvc.RestAssuredMockMvc;
import org.junit.jupiter.api.BeforeEach;

import java.util.Optional;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Classe de base des tests générés par Spring Cloud Contract à partir de
 * src/test/resources/contracts. Elle prépare les données citées dans les contrats.
 */
public abstract class ContractBase {

    @BeforeEach
    public void setup() {
        ProductService service = mock(ProductService.class);
        when(service.getProductById(1)).thenReturn(Optional.of(Product.builder()
                .id(1)
                .name("Clavier")
                .description("Clavier AZERTY")
                .build()));
        when(service.getProductById(999)).thenReturn(Optional.empty());
        RestAssuredMockMvc.standaloneSetup(new ProductController(service));
    }
}
