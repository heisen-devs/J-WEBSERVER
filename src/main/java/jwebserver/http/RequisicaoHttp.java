package jwebserver.http;

import java.util.Collections;
import java.util.Locale;
import java.util.Map;

/** Requisição HTTP já interpretada. Imutável: só leitura via getters. */
public final class RequisicaoHttp {

    private final String metodo;
    private final String alvo;      // exatamente como o cliente enviou (com query string)
    private final String caminho;   // alvo sem query string/fragmento, AINDA codificado (cru)
    private final String versao;
    private final Map<String, String> cabecalhos;
    private final byte[] corpo;

    RequisicaoHttp(String metodo, String alvo, String caminho, String versao,
                   Map<String, String> cabecalhos, byte[] corpo) {
        this.metodo = metodo;
        this.alvo = alvo;
        this.caminho = caminho;
        this.versao = versao;
        this.cabecalhos = Collections.unmodifiableMap(cabecalhos);
        this.corpo = corpo;
    }

    public String getMetodo() { return metodo; }
    public String getAlvo() { return alvo; }
    public String getCaminho() { return caminho; }
    public String getVersao() { return versao; }
    public byte[] getCorpo() { return corpo.clone(); }

    /** Nomes de cabeçalho são guardados em minúsculas (HTTP não diferencia maiúsculas). */
    public String getCabecalho(String nome) {
        return cabecalhos.get(nome.toLowerCase(Locale.ROOT));
    }

    public Map<String, String> getCabecalhos() { return cabecalhos; }
}
