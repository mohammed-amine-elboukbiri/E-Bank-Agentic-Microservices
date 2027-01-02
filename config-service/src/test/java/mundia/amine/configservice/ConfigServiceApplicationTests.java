package mundia.amine.configservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.config.environment.Environment;
import org.springframework.cloud.config.server.environment.EnvironmentRepository;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "eureka.client.enabled=false")
class ConfigServiceApplicationTests {

    @Autowired
    EnvironmentRepository repository;

    @Test
    void servesSharedAndServiceSpecificConfiguration() {
        Environment env = repository.findOne("credit-service", "default", null);
        assertThat(env.getPropertySources())
                .extracting(ps -> ps.getName())
                .anySatisfy(name -> assertThat(name).endsWith("credit-service.properties"))
                .anySatisfy(name -> assertThat(name).endsWith("application.properties"));
    }
}
