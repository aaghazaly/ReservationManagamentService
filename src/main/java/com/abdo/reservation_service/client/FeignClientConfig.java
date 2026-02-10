package com.abdo.reservation_service.client;



import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.Logger;
import feign.Request;
import feign.Retryer;
import feign.codec.Decoder;
import feign.codec.Encoder;
import feign.codec.ErrorDecoder;
import feign.optionals.OptionalDecoder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.http.HttpMessageConverters;
import org.springframework.cloud.openfeign.support.ResponseEntityDecoder;
import org.springframework.cloud.openfeign.support.SpringDecoder;
import org.springframework.cloud.openfeign.support.SpringEncoder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;

import java.util.concurrent.TimeUnit;


import feign.jackson.JacksonEncoder; // Import this


@Configuration
@Slf4j
public class FeignClientConfig {

    @Value("${external.api.payment.timeout:8000}")
    private int timeout;




    @Bean
    public Decoder feignDecoder() {
        // 1. Create a clean ObjectMapper (no default typing)
        ObjectMapper objectMapper = new ObjectMapper();

        // 2. Configure it to ignore unknown properties (prevents errors if API adds new fields)
        objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

        // 3. Create a converter using this mapper
        MappingJackson2HttpMessageConverter jacksonConverter = new MappingJackson2HttpMessageConverter(objectMapper);

        // 4. Return the standard Feign Decoder chain
        return new OptionalDecoder(
                new ResponseEntityDecoder(
                        new SpringDecoder(() -> new HttpMessageConverters(jacksonConverter))
                )
        );
    }







    @Bean
    public Request.Options requestOptions() {
        return new Request.Options(
                5000, TimeUnit.MILLISECONDS,  // Connect timeout
                timeout, TimeUnit.MILLISECONDS, // Read timeout
                true  // Follow redirects
        );
    }

    @Bean
    public Logger.Level feignLoggerLevel() {
        return Logger.Level.FULL;
    }

    @Bean
    public Retryer retryer() {
        // Retry configuration: 100ms initial interval, 1s max interval, 3 max attempts
        return new Retryer.Default(100, 1000, 3);
    }

    @Bean
    public ErrorDecoder errorDecoder() {
        return new FeignErrorDecoder();
    }

    @Slf4j
    public static class FeignErrorDecoder implements ErrorDecoder {
        private final ErrorDecoder defaultErrorDecoder = new Default();

        @Override
        public Exception decode(String methodKey, feign.Response response) {
            log.error("Feign client error: method={}, status={}, reason={}",
                    methodKey, response.status(), response.reason());

            return switch (response.status()) {
                case 400 -> new RuntimeException("Bad Request: " + response.reason());
                case 404 -> new RuntimeException("Not Found: " + response.reason());
                case 500 -> new RuntimeException("Internal Server Error: " + response.reason());
                case 503 -> new RuntimeException("Service Unavailable: " + response.reason());
                default -> defaultErrorDecoder.decode(methodKey, response);
            };
        }
    }

    @Bean
    public Encoder feignEncoder() {
        ObjectMapper objectMapper = new ObjectMapper();
        // Ensure @JsonProperty annotations are respected
        objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        return new JacksonEncoder(objectMapper);
    }


//// for Request Body
//    @Bean
//    public Encoder feignEncoder() {
//        // Create a clean ObjectMapper (same as decoder)
//        ObjectMapper objectMapper = new ObjectMapper();
//
//        // Ensure it ignores unknown properties (good practice)
//        objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
//
//        // Create the converter
//        MappingJackson2HttpMessageConverter jacksonConverter = new MappingJackson2HttpMessageConverter(objectMapper);
//
//        // Return SpringEncoder using this clean converter
//        return new SpringEncoder(() -> new HttpMessageConverters(jacksonConverter));
//    }






}