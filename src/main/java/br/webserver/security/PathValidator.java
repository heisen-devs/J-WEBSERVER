package br.webserver.security;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

/**
 * Garante que o servidor só enxergue arquivos dentro da pasta raiz (www/).
 * <p>
 * Recebe o caminho BRUTO da URL, decodifica (%xx), normaliza e confere com startsWith(raiz).
 * Bloqueia: ../, %2e%2e, %2f codificado, byte nulo (%00), barra invertida e caracteres de controle.
 * NÃO verifica se o arquivo existe (o 404 é decidido pelo ClientHandler).
 */
public class PathValidator {

    private static final String INDEX = "index.html";

    private final Path root;

    public PathValidator(Path rootDir) {
        this.root = rootDir.toAbsolutePath().normalize();
    }

    public Path resolve(String rawPath) throws AccessDeniedException {
        if (rawPath == null) {
            throw new AccessDeniedException("Caminho nulo");
        }

        String decoded;
        try {
            // "+" em caminho é um "+" literal (só vira espaço em query string).
            decoded = URLDecoder.decode(rawPath.replace("+", "%2B"), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            throw new AccessDeniedException("Codificação inválida no caminho");
        }

        for (int i = 0; i < decoded.length(); i++) {
            if (decoded.charAt(i) < 0x20) { // inclui o byte nulo
                throw new AccessDeniedException("Caractere de controle no caminho");
            }
        }

        decoded = decoded.replace('\\', '/');

        String relative = decoded;
        while (relative.startsWith("/")) {
            relative = relative.substring(1);
        }
        if (relative.isEmpty() || relative.endsWith("/")) {
            relative = relative + INDEX;
        }

        Path candidate;
        try {
            candidate = root.resolve(relative).normalize();
        } catch (InvalidPathException e) {
            throw new AccessDeniedException("Caminho inválido");
        }

        if (!candidate.startsWith(root)) {
            throw new AccessDeniedException("Caminho fora da pasta permitida");
        }

        try {
            if (Files.isDirectory(candidate)) {
                candidate = candidate.resolve(INDEX);
            }
            // Defesa extra contra links simbólicos que apontem para fora da raiz.
            if (Files.exists(candidate) && !candidate.toRealPath().startsWith(root.toRealPath())) {
                throw new AccessDeniedException("Link simbólico aponta para fora da pasta permitida");
            }
        } catch (IOException e) {
            throw new AccessDeniedException("Não foi possível validar o caminho");
        }

        return candidate;
    }
}
