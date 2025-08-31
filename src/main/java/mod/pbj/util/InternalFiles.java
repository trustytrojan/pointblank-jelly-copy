package mod.pbj.util;

import mod.pbj.PointBlankJelly;
import org.apache.commons.io.FileUtils;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

public final class InternalFiles {
	private InternalFiles() {}

	public static void copyModFile(String srcPath, Path root, String path) {
		URL url = PointBlankJelly.class.getResource(srcPath);
		try {
			if (url != null) {
				FileUtils.copyURLToFile(url, root.resolve(path).toFile());
			}
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	public static void copyModDirectory(Class<?> resourceClass, String srcPath, Path root, String path) {
		URL url = resourceClass.getResource(srcPath);
		try {
			if (url != null) {
				copyFolder(url.toURI(), root.resolve(path));
			}
		} catch (IOException e) {
			e.printStackTrace();
		} catch (URISyntaxException e) {
			throw new RuntimeException(e);
		}
	}

	public static void copyModDirectory(String srcPath, Path root, String path) {
		copyModDirectory(PointBlankJelly.class, srcPath, root, path);
	}

	@Nullable
	public static InputStream readModFile(String filePath) {
		URL url = PointBlankJelly.class.getResource(filePath);
		try {
			if (url != null) {
				return url.openStream();
			}
		} catch (IOException e) {
			e.printStackTrace();
		}
		return null;
	}

	public static List<Path> searchFolder(URI sourceURI, int depth) throws IOException {
		List<Path> paths = new ArrayList<>();
		// Handle JAR URIs specially
		if ("jar".equals(sourceURI.getScheme())) {
			FileSystem fs;
			try {
				fs = FileSystems.getFileSystem(sourceURI);
			} catch(ProviderNotFoundException ignored) {
				fs = FileSystems.newFileSystem(sourceURI, Collections.emptyMap());
			}
			try(var jarFs = fs) {
				Path sourcePath = jarFs.getPath("/");
				String jarPath = sourceURI.toString();
				int exclamationIndex = jarPath.lastIndexOf("!/");
				if (exclamationIndex != -1) {
					String internalPath = jarPath.substring(exclamationIndex + 2);
					if (!internalPath.isEmpty()) {
						sourcePath = jarFs.getPath(internalPath);
					}
				}

				if (Files.exists(sourcePath)) {
					try (Stream<Path> stream = Files.walk(sourcePath, depth)) {
						final Path finalSourcePath = sourcePath;
						stream.forEach(source -> {
							Path relativePath = finalSourcePath.relativize(source);
							paths.add(relativePath);
							System.out.println(relativePath);
						});
					}
				}
			}
		} else {
			// Handle regular file system URIs
			Path sourcePath = Paths.get(sourceURI);
			try (Stream<Path> stream = Files.walk(sourcePath, depth)) {
				stream.forEach(source -> {
					Path relativePath = sourcePath.relativize(source);
					paths.add(relativePath);
					System.out.println(relativePath);
				});
			}
		}
		return paths;
	}

	public static void copyFolder(URI sourceURI, Path targetPath) throws IOException {
		if (Files.isDirectory(targetPath)) {
			deleteFiles(targetPath);
		}

		// Handle JAR URIs specially
		if ("jar".equals(sourceURI.getScheme())) {
			FileSystem fs;
			try {
				fs = FileSystems.getFileSystem(sourceURI);
			} catch(ProviderNotFoundException ignored) {
				fs = FileSystems.newFileSystem(sourceURI, Collections.emptyMap());
			}
			try(var jarFs = fs) {
				Path sourcePath = jarFs.getPath("/");
				String jarPath = sourceURI.toString();
				int exclamationIndex = jarPath.lastIndexOf("!/");
				if (exclamationIndex != -1) {
					String internalPath = jarPath.substring(exclamationIndex + 2);
					if (!internalPath.isEmpty()) {
						sourcePath = jarFs.getPath(internalPath);
					}
				}

				if (Files.exists(sourcePath)) {
					try (Stream<Path> stream = Files.walk(sourcePath, Integer.MAX_VALUE)) {
						final Path finalSourcePath = sourcePath;
						stream.forEach(source -> {
							try {
								Path relativePath = finalSourcePath.relativize(source);
								Path target = targetPath.resolve(relativePath.toString());

								if (Files.isDirectory(source)) {
									Files.createDirectories(target);
								} else {
									Files.createDirectories(target.getParent());
									Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
								}
							} catch (IOException e) {
								e.printStackTrace();
							}
						});
					}
				}
			}
		} else {
			// Handle regular file system URIs
			Path sourcePath = Paths.get(sourceURI);
			try (Stream<Path> stream = Files.walk(sourcePath, Integer.MAX_VALUE)) {
				stream.forEach(source -> {
					try {
						Path relativePath = sourcePath.relativize(source);
						Path target = targetPath.resolve(relativePath.toString());

						if (Files.isDirectory(source)) {
							Files.createDirectories(target);
						} else {
							Files.createDirectories(target.getParent());
							Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
						}
					} catch (IOException e) {
						e.printStackTrace();
					}
				});
			}
		}
	}

	public static void deleteFiles(Path targetPath) throws IOException {
		Files.walkFileTree(targetPath, new SimpleFileVisitor<>() {
			@Override
			public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
				Files.delete(file);
				return FileVisitResult.CONTINUE;
			}

			@Override
			public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
				Files.delete(dir);
				return FileVisitResult.CONTINUE;
			}
		});
	}
}
