package jwebserver.rede;

/** Permite que a interface (JavaFX ou console) acompanhe o servidor sem o servidor conhecer a interface. */
public interface OuvinteServidor {
    void aoReceberLog(String linha);
    void aoMudarConexoes(int conectados);
    void aoMudarStatus(boolean ligado);
}
