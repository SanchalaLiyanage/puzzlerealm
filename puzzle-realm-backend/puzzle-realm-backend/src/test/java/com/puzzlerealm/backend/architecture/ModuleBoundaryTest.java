package com.puzzlerealm.backend.architecture;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Executable architecture rules (low coupling): the build fails if someone reintroduces a
 * game -> fishrescue dependency or lets a controller talk to a repository directly.
 */
class ModuleBoundaryTest {
    private static final Path ROOT = Path.of("src/main/java/com/puzzlerealm/backend");

    private static List<Path> javaFiles(String subPath) throws IOException {
        try (Stream<Path> walk = Files.walk(ROOT.resolve(subPath))) {
            return walk.filter(p -> p.toString().endsWith(".java")).collect(Collectors.toList());
        }
    }

    @Test
    void gameModuleDoesNotDependOnFishRescue() throws IOException {
        for (Path file : javaFiles("game")) {
            String source = Files.readString(file);
            assertTrue(!source.contains("com.puzzlerealm.backend.fishrescue"),
                    file + " must not import fishrescue");
        }
    }

    @Test
    void eventModuleDoesNotDependOnFeatureModules() throws IOException {
        for (Path file : javaFiles("event")) {
            String source = Files.readString(file);
            for (String feature : List.of("game", "fishrescue", "auth", "rewards", "leaderboard",
                    "statistics", "oceanquest")) {
                assertTrue(!source.contains("com.puzzlerealm.backend." + feature + "."),
                        file + " must not import " + feature + " (events are a shared contract)");
            }
        }
    }

    @Test
    void controllersNeverImportRepositories() throws IOException {
        try (Stream<Path> modules = Files.list(ROOT)) {
            for (Path module : modules.filter(Files::isDirectory).collect(Collectors.toList())) {
                Path controllers = module.resolve("controller");
                if (!Files.isDirectory(controllers))
                    continue;
                for (Path file : javaFiles(ROOT.relativize(controllers).toString())) {
                    String source = Files.readString(file);
                    assertTrue(!source.contains(".repository."),
                            file + " must go through a service, not a repository");
                }
            }
        }
    }
}
