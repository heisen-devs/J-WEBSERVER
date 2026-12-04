package jwebserver.seguranca;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Set;

/**
 * Security & Auth: garante que o servidor só entregue arquivos DENTRO da pasta permitida.
 * Toda a lógica fica em métodos private; só os dois pontos de entrada são públicos.
 */
public class SegurancaArquivos {

    private static final Set<String> EXTENSOES_PERMITIDAS = Set.of(
            "html", "htm", "css", "js", "txt", "svg", "png", "jpg", "jpeg", "gif", "webp", "ico");

    /**
     * Contrato com o Network Engine. O caminho chega CRU (ainda codificado, ex.: "%2e%2e/");
     * a decodificação e a normalização acontecem aqui dentro.
     *
     * @throws AcessoNegadoException se o caminho for proibido
     */
    public void caminhoPermitido(String caminhoSolicitado, String diretorioBase)
            throws AcessoNegadoException {
        validarEResolver(caminhoSolicitado, diretorioBase);
    }

    /** Devolve o Path real do arquivo (já validado) para o servidor poder lê-lo. */
    public Path resolverCaminho(String caminhoSolicitado, String diretorioBase)
            throws AcessoNegadoException {
        return validarEResolver(caminhoSolicitado, diretorioBase);
    }

    private Path validarEResolver(String caminhoSolicitado, String diretorioBase)
            throws AcessoNegadoException {

        if (caminhoSolicitado == null || caminhoSolicitado.isBlank() || diretorioBase == null) {
            throw new AcessoNegadoException("Caminho vazio");
        }

        String decodificado;
        try {
            // '+' em caminho é um '+' literal (só vira espaço em formulários)
            decodificado = URLDecoder.decode(caminhoSolicitado.replace("+", "%2B"), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            throw new AcessoNegadoException("Codificação inválida: " + caminhoSolicitado);
        }

        if (decodificado.indexOf('\0') >= 0 || decodificado.indexOf('\\') >= 0) {
            throw new AcessoNegadoException("Caracter proibido no caminho: " + caminhoSolicitado);
        }

        for (String segmento : decodificado.split("/")) {
            if (segmento.equals("..")) {
                throw new AcessoNegadoException("Tentativa de path traversal: " + caminhoSolicitado);
            }
            if (segmento.startsWith(".")) {
                throw new AcessoNegadoException("Acesso a arquivo oculto: " + caminhoSolicitado);
            }
        }

        if (!EXTENSOES_PERMITIDAS.contains(extensao(decodificado))) {
            throw new AcessoNegadoException("Tipo de arquivo não permitido: " + caminhoSolicitado);
        }

        try {
            Path base = Paths.get(diretorioBase).toAbsolutePath().normalize();
            Path alvo = base.resolve(decodificado.replaceFirst("^/+", "")).normalize();

            if (!alvo.startsWith(base)) {
                throw new AcessoNegadoException("Fora da pasta permitida: " + caminhoSolicitado);
            }
            if (Files.exists(alvo)) {
                // toRealPath segue links simbólicos: impede um link dentro de www apontando para fora
                Path real = alvo.toRealPath();
                if (!real.startsWith(base.toRealPath())) {
                    throw new AcessoNegadoException("Link simbólico para fora da pasta: " + caminhoSolicitado);
                }
                return real;
            }
            return alvo; // não existe: passa na segurança e o servidor responde 404
        } catch (InvalidPathException | IOException e) {
            throw new AcessoNegadoException("Caminho inválido: " + caminhoSolicitado);
        }
    }

    private String extensao(String caminho) {
        String nome = caminho.substring(caminho.lastIndexOf('/') + 1);
        int ponto = nome.lastIndexOf('.');
        return ponto < 0 ? "" : nome.substring(ponto + 1).toLowerCase(Locale.ROOT);
    }
}
