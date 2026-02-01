package org.raflab.studsluzbadesktopclient;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.http.converter.xml.MappingJackson2XmlHttpMessageConverter;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;

@Configuration
public class ClientAppConfig {

    @Bean
    public RestTemplate restTemplate(ObjectMapper objectMapper) {
        var rt = new RestTemplate(new BufferingClientHttpRequestFactory(new SimpleClientHttpRequestFactory()));

        List<HttpMessageConverter<?>> converters = new ArrayList<>(rt.getMessageConverters());

        // 1) Ukloni XML converter
        converters.removeIf(c -> c instanceof MappingJackson2XmlHttpMessageConverter);

        // 2) Nađi postojeći Jackson JSON converter i samo mu podesi ObjectMapper
        for (HttpMessageConverter<?> c : converters) {
            if (c instanceof MappingJackson2HttpMessageConverter jackson) {
                jackson.setObjectMapper(objectMapper);
                // (opciono) možeš ostaviti default supportedMediaTypes,
                // ali ako baš hoćeš striktno JSON, ovo je ok:
                // jackson.setSupportedMediaTypes(List.of(MediaType.APPLICATION_JSON));
            }
        }

        rt.setMessageConverters(converters);
        return rt;
    }


    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper om = new ObjectMapper();
        om.registerModule(new JavaTimeModule());
        return om;
    }

    @Bean
    public String baseUrl() {
        return System.getProperty("studsluzba.api", "http://localhost:8080");
    }
}
