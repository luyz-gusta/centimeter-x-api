package com.fiap.centimeterx.config.soap;

import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.ws.config.annotation.EnableWs;
import org.springframework.ws.config.annotation.WsConfigurerAdapter;
import org.springframework.ws.transport.http.MessageDispatcherServlet;
import org.springframework.ws.wsdl.wsdl11.DefaultWsdl11Definition;
import org.springframework.ws.wsdl.wsdl11.Wsdl11Definition;
import org.springframework.xml.xsd.SimpleXsdSchema;
import org.springframework.xml.xsd.XsdSchema;

/**
 * Configuração do Web Service SOAP (Spring-WS, contract-first).
 *
 * Registra o {@link MessageDispatcherServlet} em {@code /ws/*} (independente do
 * prefixo REST {@code /api/v1}) e publica o WSDL gerado a partir do XSD em
 * {@code http://localhost:8080/ws/centimeter.wsdl} (o nome do bean "centimeter"
 * define o nome do WSDL).
 */
@EnableWs
@Configuration
public class SoapWebServiceConfig extends WsConfigurerAdapter {

    public static final String NAMESPACE = "http://centimeterx.fiap.com/soap";

    @Bean
    public ServletRegistrationBean<MessageDispatcherServlet> messageDispatcherServlet(ApplicationContext context) {
        MessageDispatcherServlet servlet = new MessageDispatcherServlet();
        servlet.setApplicationContext(context);
        servlet.setTransformWsdlLocations(true);
        return new ServletRegistrationBean<>(servlet, "/ws/*");
    }

    @Bean(name = "centimeter")
    public Wsdl11Definition centimeterWsdl(XsdSchema centimeterSchema) {
        DefaultWsdl11Definition wsdl = new DefaultWsdl11Definition();
        wsdl.setPortTypeName("CentimeterPort");
        wsdl.setLocationUri("/ws");
        wsdl.setTargetNamespace(NAMESPACE);
        wsdl.setSchema(centimeterSchema);
        return wsdl;
    }

    @Bean
    public XsdSchema centimeterSchema() {
        return new SimpleXsdSchema(new ClassPathResource("xsd/centimeter.xsd"));
    }
}
