package org.mekkaoui.imane.ebankservice;

import org.mekkaoui.imane.ebankservice.entities.BankAccount;
import org.mekkaoui.imane.ebankservice.services.EbankService;
import org.mekkaoui.imane.ebankservice.repository.BankAccountRepository;
import org.springframework.boot.CommandLineRunner;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.mekkaoui.imane.ebanksecurity.ApiSecurity;
import org.mekkaoui.imane.ebanksecurity.ServiceToken;
import org.springframework.context.annotation.Import;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;

@OpenAPIDefinition(security = @SecurityRequirement(name = "keycloak"))
@SecurityScheme(name = "keycloak", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
@SpringBootApplication
@Import({ApiSecurity.class, ServiceToken.class})
@EnableFeignClients
public class EbankServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EbankServiceApplication.class, args);
    }

    @Bean
    feign.RequestInterceptor serviceAuthorization(ServiceToken token) {
        return request -> request.header("Authorization", token.authorization());
    }

    @Bean
    CommandLineRunner commandLineRunner(EbankService ebankService, BankAccountRepository accounts){
        return args -> {
          if (accounts.count() != 0) return;
          for (int i=1;i<=3;i++){
              ebankService.save(BankAccount.builder()
                              .type(Math.random()>0.5?"CURRENT-ACCOUNT":"SAVING-ACCOUNT")
                              .balance(1000+Math.random()*60000)
                              .customerId(i)
                      .build());
          }
        };
    }
}
