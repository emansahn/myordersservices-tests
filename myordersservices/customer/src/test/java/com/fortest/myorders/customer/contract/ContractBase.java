package com.fortest.myorders.customer.contract;

import com.fortest.myorders.customer.Customer;
import com.fortest.myorders.customer.CustomerController;
import com.fortest.myorders.customer.CustomerService;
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
        CustomerService service = mock(CustomerService.class);
        when(service.getCustomerById(1)).thenReturn(Optional.of(Customer.builder()
                .id(1)
                .firstName("Sara")
                .lastName("Alami")
                .email("sara@example.com")
                .build()));
        when(service.getCustomerById(999)).thenReturn(Optional.empty());
        RestAssuredMockMvc.standaloneSetup(new CustomerController(service));
    }
}
