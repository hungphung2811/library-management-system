package lms.api.system.client;

import lms.api.config.ServiceClients;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FileGatewayConfiguration {

    @Bean
    FileGateway fileGateway(ServiceClients clients) {
        return new FileGateway(clients.createForImport(clients.urls().systemUrl()));
    }
}
