package jwebserver.http;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * HTTP Parser: transforma os bytes do socket em um objeto RequisicaoHttp.
 * Aceita qualquer método sintaticamente válido (GET, POST, HEAD...); quem decide
 * se o método é suportado é o ClienteHandler (resposta 405).
 */
public final class HttpParser {

    private static final int MAX_LINHA = 8192;
    private static final int MAX_CABECALHOS = 100;
    private static final int MAX_CORPO = 1024 * 1024; // 1 MB

    private HttpParser() { }

    /**
     * @return a requisição, ou {@code null} se o cliente abriu a conexão e fechou sem enviar nada
     *         (navegadores fazem isso com frequência).
     */
    public static RequisicaoHttp interpretar(InputStream entrada)
            throws IOException, RequisicaoInvalidaException {

        BufferedInputStream in = new BufferedInputStream(entrada);

        String linhaInicial = lerLinha(in, true);
        if (linhaInicial == null) {
            return null;
        }

        String[] partes = linhaInicial.trim().split("\\s+");
        if (partes.length != 3) {
            throw new RequisicaoInvalidaException("Linha de requisição malformada");
        }
        String metodo = partes[0];
        String alvo = partes[1];
        String versao = partes[2];

        if (!metodo.matches("[A-Z]{1,16}")) {
            throw new RequisicaoInvalidaException("Método inválido");
        }
        if (!alvo.startsWith("/")) {
            throw new RequisicaoInvalidaException("Alvo da requisição deve começar com '/'");
        }
        if (!versao.startsWith("HTTP/")) {
            throw new RequisicaoInvalidaException("Versão HTTP inválida");
        }

        String caminho = alvo;
        int corte = caminho.indexOf('?');
        if (corte >= 0) caminho = caminho.substring(0, corte);
        corte = caminho.indexOf('#');
        if (corte >= 0) caminho = caminho.substring(0, corte);

        Map<String, String> cabecalhos = new LinkedHashMap<>();
        String linha;
        while (!(linha = lerLinha(in, false)).isEmpty()) {
            if (cabecalhos.size() >= MAX_CABECALHOS) {
                throw new RequisicaoInvalidaException("Cabeçalhos demais");
            }
            int doisPontos = linha.indexOf(':');
            if (doisPontos <= 0) {
                throw new RequisicaoInvalidaException("Cabeçalho malformado");
            }
            String nome = linha.substring(0, doisPontos).trim().toLowerCase(Locale.ROOT);
            cabecalhos.put(nome, linha.substring(doisPontos + 1).trim());
        }

        byte[] corpo = new byte[0];
        String tamanho = cabecalhos.get("content-length");
        if (tamanho != null) {
            int n;
            try {
                n = Integer.parseInt(tamanho);
            } catch (NumberFormatException e) {
                throw new RequisicaoInvalidaException("Content-Length inválido");
            }
            if (n < 0 || n > MAX_CORPO) {
                throw new RequisicaoInvalidaException("Corpo grande demais");
            }
            corpo = in.readNBytes(n);
            if (corpo.length != n) {
                throw new RequisicaoInvalidaException("Corpo incompleto");
            }
        }

        return new RequisicaoHttp(metodo, alvo, caminho, versao, cabecalhos, corpo);
    }

    /** Lê até '\n' (removendo '\r'). Retorna null só se for EOF antes de qualquer byte e permitido. */
    private static String lerLinha(InputStream in, boolean permitirEofInicial)
            throws IOException, RequisicaoInvalidaException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        int b;
        while ((b = in.read()) != -1) {
            if (b == '\n') {
                String s = buf.toString(StandardCharsets.ISO_8859_1);
                return s.endsWith("\r") ? s.substring(0, s.length() - 1) : s;
            }
            buf.write(b);
            if (buf.size() > MAX_LINHA) {
                throw new RequisicaoInvalidaException("Linha longa demais");
            }
        }
        if (buf.size() == 0 && permitirEofInicial) {
            return null;
        }
        throw new RequisicaoInvalidaException("Conexão encerrada antes do fim da requisição");
    }
}
