package tickets.stage7;

import java.util.Map;

import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.core.env.MapPropertySource;

/**
 * Puts the two "spoilers" of stage 7 ({@link BrokenApi} and {@link BrokenSql}) into every
 * application that is started for a test. They do nothing until a check switches a broken version
 * on. Registered in src/test/resources/META-INF/spring.factories, so your own test classes need no
 * extra line for it.
 */
public final class CourseCheckInitializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    @Override
    public void initialize(ConfigurableApplicationContext context) {
        context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("course-check", Map.of(
                "spring.jpa.properties.hibernate.session_factory.statement_inspector", BrokenSql.class.getName())));
        if (context instanceof GenericApplicationContext generic) {
            generic.registerBean("courseCheckBrokenApi", BrokenApi.class, BrokenApi::new);
        }
    }
}
