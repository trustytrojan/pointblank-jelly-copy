package mod.pbj;

import mod.pbj.util.InternalFiles;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.*;
import java.util.Collections;
import java.util.stream.Stream;

public final class JarManager {
    public static String writeConfig(Path configPath) {
        try {
            Files.createDirectories(configPath.getParent());
            var f = Files.createFile(configPath);
            Files.writeString(f, "true");
        } catch (IOException ignored) {}
        return "true";
    }

    public static void init() {
        //Create default pack
        //Replace with System.getProperty("user.dir") if issues arise
        File rootDirectory = new File("");
        var configPath = rootDirectory.toPath()
                .resolve("pointblank")
                .resolve("overwrite.config");

        boolean allowBasePackOverwrite = false;
        try {
            allowBasePackOverwrite = Boolean.parseBoolean(
                    Files.exists(configPath) ? Files.readString(configPath).trim() : writeConfig(configPath)
            );
        } catch (IOException ignored) {}

        if (allowBasePackOverwrite) {
            try {
                InternalFiles.copyFolder(
                        PointBlankJelly.class.getResource("/base_pack").toURI(),
                        rootDirectory.toPath().resolve("pointblank").resolve("base_pack"));
                PointBlankJelly.LOGGER.info("Writing base_pack...");
            } catch (IOException | URISyntaxException e) {
                throw new RuntimeException(e);
            }
        }

        try {
            searchForJars(rootDirectory.toPath().resolve("mods"));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static FileSystem getJarFileSystem(URI uri) {
        try {
            return FileSystems.newFileSystem(uri, Collections.emptyMap());
        } catch (FileSystemAlreadyExistsException | IOException e) {
            if(e instanceof FileSystemAlreadyExistsException) {
                return FileSystems.getFileSystem(uri);
            }
        }
        return FileSystems.getFileSystem(uri);
    }

    private static void searchForJars(Path path) throws IOException {
        //Replace with System.getProperty("user.dir") if issues arise
        File rootDirectory = new File("");
        try (Stream<Path> stream = Files.list(path)) {
            stream.forEach(
                    p -> {
                        System.out.println(p);
                        if (p.toString().endsWith(".jar")) {
                            PointBlankJelly.LOGGER.info("Found jar: {}", p.getFileName());
                            boolean isContentPack = false;
                            try {
                                final URI jarUri = URI.create("jar:" + p.toUri());
                                final FileSystem fs = getJarFileSystem(jarUri);
                                Path dir = fs.getPath("/");
                                for (Path entry : Files.newDirectoryStream(dir)) {
                                    if (entry.getFileName().endsWith("ext.json")) {
                                        isContentPack = true;
                                        String folderName = p.getFileName().toString().replace(".jar", "");
                                        PointBlankJelly.LOGGER.info("Found ext.json in jar: {}, loading as content pack", p.getFileName());
                                        Path contentDir = rootDirectory.toPath().resolve("pointblank").resolve(folderName);
                                        if(Files.notExists(contentDir)) {
                                            Files.createDirectories(contentDir);
                                            InternalFiles.copyFolder(jarUri, contentDir);
                                        } else PointBlankJelly.LOGGER.info("Content pack already exists, skipping: {}", folderName);
                                    }
                                }
                            } catch (IOException e) {
                                PointBlankJelly.LOGGER.error("Error reading jar file: {}", p.getFileName(), e);
                            }
                        }
                    }
            );
        }
    }
}
