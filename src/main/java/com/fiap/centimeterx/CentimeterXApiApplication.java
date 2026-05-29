package com.fiap.centimeterx;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Ponto de entrada da API Centimeter-X.
 *
 * Plataforma SOA (Global Solution FIAP 2026.1, tema Space Connect) que entrega
 * correção de posicionamento GNSS de precisão centimétrica para equipamentos de
 * campo, combinando produtos GNSS de estações IGS reais com dados de clima
 * espacial da NASA. Expõe a mesma regra de negócio via API REST e Web Service SOAP.
 */
@SpringBootApplication
@EnableScheduling
public class CentimeterXApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(CentimeterXApiApplication.class, args);
    }
}
