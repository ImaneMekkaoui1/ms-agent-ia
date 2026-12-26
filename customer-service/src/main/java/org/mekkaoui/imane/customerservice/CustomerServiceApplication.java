package org.mekkaoui.imane.customerservice;

import org.mekkaoui.imane.customerservice.entities.Customer;
import org.mekkaoui.imane.customerservice.service.CustomerService;
import org.mekkaoui.imane.customerservice.reposistory.CustomerRepository;
import org.springframework.boot.CommandLineRunner;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.mekkaoui.imane.ebanksecurity.ApiSecurity;
import org.springframework.context.annotation.Import;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.util.List;

@OpenAPIDefinition(security = @SecurityRequirement(name = "keycloak"))
@SecurityScheme(name = "keycloak", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
@SpringBootApplication
@Import({ApiSecurity.class})
public class CustomerServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CustomerServiceApplication.class, args);
    }

    @Bean
    CommandLineRunner commandLineRunner(CustomerService customerService, CustomerRepository customers){
        return args ->{
            if (customers.count() != 0) return;
            List<String> names = List.of("Salma","Yassine","Nora");
            names.forEach(name->{
                customerService.saveCustomer(Customer.builder()
                        .name(name)
                        .email(name+"@example.test")
                        .build());
            });
        };
    }
}
