package org.example.msaccountreservation.config.jackson;

import com.fasterxml.jackson.databind.Module;
import com.fasterxml.jackson.databind.module.SimpleModule;
import org.example.msaccountreservation.dto.UpdateClientRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JacksonConfig {

    @Bean
    public Module updateClientRequestModule() {
        SimpleModule module = new SimpleModule();
        module.addDeserializer(UpdateClientRequest.class, new UpdateClientRequestDeserializer());
        return module;
    }
}
