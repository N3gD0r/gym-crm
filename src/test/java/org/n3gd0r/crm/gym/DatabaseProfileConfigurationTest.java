package org.n3gd0r.crm.gym;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.env.PropertySource;

class DatabaseProfileConfigurationTest {
    private static final List<String> PROFILES = List.of("local", "dev", "stg", "prod");

    @Test
    void eachRuntimeProfileUsesItsOwnExternalPostgresSettings() throws IOException {
        var loader = new YamlPropertySourceLoader();

        for (String profile : PROFILES) {
            PropertySource<?> properties = loader
                    .load(profile, new ClassPathResource("application-" + profile + ".yaml"))
                    .get(0);
            String prefix = "GYM_" + profile.toUpperCase() + "_DB_";

            assertThat(properties.getProperty("spring.datasource.driver-class-name"))
                    .isEqualTo("org.postgresql.Driver");
            assertThat(properties.getProperty("spring.datasource.url")).isEqualTo("${" + prefix + "URL}");
            assertThat(properties.getProperty("spring.datasource.username")).isEqualTo("${" + prefix + "USERNAME}");
            assertThat(properties.getProperty("spring.datasource.password")).isEqualTo("${" + prefix + "PASSWORD}");
        }
    }
}
