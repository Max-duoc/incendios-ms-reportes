package cl.duoc.incendios.reportes.config;

import cl.duoc.incendios.reportes.service.NoopReportePublicador;
import cl.duoc.incendios.reportes.service.ReportePublicador;
import cl.duoc.incendios.reportes.service.SqsReportePublicador;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.SqsClientBuilder;

import java.net.URI;

@Configuration
public class SqsConfig {

    @Bean(destroyMethod = "close")
    @ConditionalOnProperty(prefix = "app.sqs", name = "enabled", havingValue = "true")
    public SqsClient sqsClient(SqsProperties props) {
        SqsClientBuilder builder = SqsClient.builder()
                .httpClientBuilder(UrlConnectionHttpClient.builder())
                .region(Region.of(props.region()))
                .credentialsProvider(DefaultCredentialsProvider.builder().build());
        if (props.endpoint() != null && !props.endpoint().isBlank()) {
            builder.endpointOverride(URI.create(props.endpoint()));
        }
        return builder.build();
    }

    @Bean
    @ConditionalOnProperty(prefix = "app.sqs", name = "enabled", havingValue = "true")
    public ReportePublicador sqsReportePublicador(SqsClient sqsClient, SqsProperties props, ObjectMapper mapper) {
        return new SqsReportePublicador(sqsClient, props.queueUrl(), mapper);
    }

    @Bean
    @ConditionalOnProperty(prefix = "app.sqs", name = "enabled", havingValue = "false")
    public ReportePublicador noopReportePublicador() {
        return new NoopReportePublicador();
    }
}
