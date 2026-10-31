package pe.lachacrita.config;

import java.nio.file.Path;
import java.util.List;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import pe.lachacrita.security.CurrentUserResolver;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AppProperties props;
    private final CurrentUserResolver currentUserResolver;

    public WebConfig(AppProperties props, CurrentUserResolver currentUserResolver) {
        this.props = props;
        this.currentUserResolver = currentUserResolver;
    }

    /** Fotos subidas y de los datos demo: el navegador las pide a /api/media/** (Next.js quita el /api). */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = Path.of(props.mediaDir()).toAbsolutePath().toUri().toString();
        registry.addResourceHandler("/media/**").addResourceLocations(location);
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(currentUserResolver);
    }
}
