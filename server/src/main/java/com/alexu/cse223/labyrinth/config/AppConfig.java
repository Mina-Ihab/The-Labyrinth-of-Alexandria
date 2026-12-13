package com.alexu.cse223.labyrinth.config;

import com.alexu.cse223.labyrinth.domain.model.input.MazeSource;
import com.alexu.cse223.labyrinth.domain.model.input.TextMazeLoader;
import com.alexu.cse223.labyrinth.repository.FileGameSaveStore;
import com.alexu.cse223.labyrinth.repository.GameRegistry;
import com.alexu.cse223.labyrinth.repository.GameSaveStore;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Spring configuration wiring the GoF {@link GameRegistry} Singleton into the IoC container,
 * pre-loading the built-in maze catalog on startup, and enabling CORS for the Angular SPA.
 */
@Configuration
public class AppConfig implements WebMvcConfigurer {

    /**
     * Exposes the GoF {@link GameRegistry} Singleton as a Spring-managed bean so
     * {@code GameFacade} receives it via constructor injection.
     *
     * @return the single {@link GameRegistry} instance.
     */
    @Bean
    public GameRegistry gameRegistry() {
        return GameRegistry.getInstance();
    }

    /**
     * Exposes a file-backed {@link GameSaveStore} persisting sessions under {@code ./saves}.
     *
     * @return the {@link GameSaveStore} bean.
     */
    @Bean
    public GameSaveStore gameSaveStore() {
        return new FileGameSaveStore(Path.of("saves"));
    }

    /**
     * Loads the bundled maze files ({@code maze-1} through {@code maze-7}) into {@link GameRegistry}
     * and restores any previously saved game sessions from disk when the server starts.
     *
     * @param registry  the injected {@link GameRegistry} singleton.
     * @param saveStore the injected {@link GameSaveStore}.
     * @return a {@link CommandLineRunner} executed once at startup.
     */
    @Bean
    public CommandLineRunner loadDefaultMazes(GameRegistry registry, GameSaveStore saveStore) {
        return args -> {
            MazeSource loader = new TextMazeLoader();
            registerBundledMaze(registry, loader, "maze-1", "mazes/maze-1.txt");
            registerBundledMaze(registry, loader, "maze-2", "mazes/maze-2.txt");
            registerBundledMaze(registry, loader, "maze-3", "mazes/maze-3.txt");
            registerBundledMaze(registry, loader, "maze-4", "mazes/maze-4.txt");
            registerBundledMaze(registry, loader, "maze-5", "mazes/maze-5.txt");
            registerBundledMaze(registry, loader, "maze-6", "mazes/maze-6.txt");
            registerBundledMaze(registry, loader, "maze-7", "mazes/maze-7.txt");
            saveStore.loadAll(registry);
        };
    }

    /**
     * Configures Cross-Origin Resource Sharing (CORS) so the Angular dev server
     * ({@code http://localhost:4200}) can call all {@code /api/**} endpoints.
     *
     * @param registry Spring's CORS registry.
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins("http://localhost:4200")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*");
    }

    private void registerBundledMaze(GameRegistry registry,
                                     MazeSource loader,
                                     String mazeId,
                                     String classpathLocation) throws IOException {
        ClassPathResource resource = new ClassPathResource(classpathLocation);
        if (!resource.exists()) {
            return;
        }
        // Copy classpath resource to a temp file so TextMazeLoader (which reads via NIO Path) works
        // both from exploded classes in dev and from a packaged Spring Boot JAR.
        Path tempFile = Files.createTempFile(mazeId + "-", ".txt");
        try (InputStream in = resource.getInputStream()) {
            Files.copy(in, tempFile, StandardCopyOption.REPLACE_EXISTING);
            registry.registerMaze(mazeId, loader.load(tempFile.toString()));
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }
}
