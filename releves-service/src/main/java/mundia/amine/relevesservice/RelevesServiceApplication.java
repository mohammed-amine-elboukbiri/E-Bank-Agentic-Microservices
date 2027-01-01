package mundia.amine.relevesservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class RelevesServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(RelevesServiceApplication.class, args);
    }
}
