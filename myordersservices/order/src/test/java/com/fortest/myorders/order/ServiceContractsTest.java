package com.fortest.myorders.order;

import com.fortest.myorders.order.client.CustomerClient;
import com.fortest.myorders.order.client.ProductClient;
import com.fortest.myorders.order.dto.CustomerDTO;
import com.fortest.myorders.order.dto.ProductDTO;
import feign.FeignException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.contract.stubrunner.junit.StubRunnerExtension;
import org.springframework.cloud.contract.stubrunner.spring.StubRunnerProperties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Côté consommateur : les clients Feign appellent des stubs générés à partir des contrats
 * de product-service et customer-service. Les stubs viennent du dépôt Maven local (~/.m2),
 * il faut donc lancer "mvn clean install" depuis la racine au moins une fois.
 */
@SpringBootTest
@DisplayName("Contrats : order-service consomme product-service et customer-service")
class ServiceContractsTest {

    @RegisterExtension
    static final StubRunnerExtension STUBS = new StubRunnerExtension()
            .stubsMode(StubRunnerProperties.StubsMode.LOCAL)
            .downloadStub("com.fortest.myorders.product", "product", "1.0-SNAPSHOT", "stubs").withPort(18081)
            .downloadStub("com.fortest.myorders.costumer", "customer", "1.0-SNAPSHOT", "stubs").withPort(18082);

    @Autowired
    private ProductClient productClient;
    @Autowired
    private CustomerClient customerClient;

    @Test
    @DisplayName("produit existant : tous les champs sont lus")
    void readsProduct() {
        ProductDTO product = productClient.getProductById(1);

        assertThat(product.getId()).isEqualTo(1);
        assertThat(product.getName()).isEqualTo("Clavier");
        assertThat(product.getDescription()).isEqualTo("Clavier AZERTY");
    }

    @Test
    @DisplayName("client existant : tous les champs sont lus")
    void readsCustomer() {
        CustomerDTO customer = customerClient.getCustomerById(1);

        assertThat(customer.getId()).isEqualTo(1);
        assertThat(customer.getFirstName()).isEqualTo("Sara");
        assertThat(customer.getLastName()).isEqualTo("Alami");
        assertThat(customer.getEmail()).isEqualTo("sara@example.com");
    }

    @Test
    @DisplayName("id inconnu : Feign lève NotFound")
    void unknownIds() {
        assertThatThrownBy(() -> productClient.getProductById(999)).isInstanceOf(FeignException.NotFound.class);
        assertThatThrownBy(() -> customerClient.getCustomerById(999)).isInstanceOf(FeignException.NotFound.class);
    }
}
