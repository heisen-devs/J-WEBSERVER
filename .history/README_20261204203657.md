J-WebServer
Servidor web de arquivos estáticos escrito do zero em Java, sem frameworks. Recebe requisições de navegadores, interpreta HTTP, disponibiliza arquivos HTML/CSS/imagens da pasta www/, bloqueia tentativas de acesso fora dessa pasta e registra os acessos em um banco MySQL por meio de JDBC, utilizando o padrão DAO.

1. Tecnologias utilizadas
- Java 17
- Maven
- MySQL 8
- JDBC
- JavaFX

2. Funcionalidades
- Recebimento e interpretação de requisições HTTP.
- Atendimento de múltiplas conexões simultâneas com threads.
- Entrega de arquivos estáticos HTML, CSS e imagens.
- Identificação do tipo de arquivo por MIME Type.
- Validação dos caminhos solicitados para impedir acesso fora da pasta www/.
- Registro dos acessos e das tentativas não autorizadas no MySQL.
- Continuidade da entrega de arquivos mesmo quando o banco de dados está indisponível.
- Interface gráfica JavaFX para iniciar, parar e acompanhar o servidor.

3. Estrutura do projeto
Os arquivos Java estão organizados em src/main/java/br/webserver/:
Pacote	Conteúdo
network	WebServer, ClientHandler
http	HttpParser, MimeTypes, BadRequestException
security	PathValidator, AccessDeniedException
dao	LogDao, MySqlLogDao
model	HttpRequest, HttpResponse, LogAcesso
ui	MonitorApp (interface JavaFX)
raiz	Main, AppConfig

A pasta www/ contém os arquivos estáticos disponibilizados pelo servidor.

4. Fluxo de funcionamento
O navegador envia uma requisição ao servidor. O WebServer aceita a conexão e encaminha seu processamento para um ClientHandler.

O fluxo principal é:

Navegador → WebServer → ClientHandler → HttpParser → PathValidator → HttpResponse → Navegador.

Ao final do processamento, o ClientHandler utiliza o LogDao para registrar o acesso, inclusive quando ocorre uma resposta de erro. A implementação MySqlLogDao realiza a gravação no MySQL.

5. Organização dos módulos e integrantes
Network Engine (Giovana)
Utiliza ServerSocket para receber conexões em uma thread própria e ExecutorService com um pool fixo de 20 threads para atender os clientes. Cada conexão recebe um timeout de 5 segundos (setSoTimeout(5000)).

O ClientHandler coordena o processamento da requisição e registra o status final em um único ponto. Os erros de uma conexão são tratados sem encerrar intencionalmente o servidor.

Principais operações do servidor: start(), stop(), isRunning() e getActiveConnections().
HTTP Parser (Gabriella)
HttpParser.parse(InputStream) lê a linha da requisição e os cabeçalhos, armazenando os nomes dos cabeçalhos em letras minúsculas. Remove a query string sem decodificar o caminho e não fecha o InputStream.

Uma requisição vazia ou malformada gera BadRequestException, que resulta em resposta HTTP 400.

MimeTypes.of identifica tipos como HTML, CSS, JavaScript, PNG, JPG/JPEG, GIF, ICO e TXT. Para extensões não reconhecidas, utiliza application/octet-stream.

HttpResponse monta a resposta HTTP, incluindo status, Content-Type, Content-Length e páginas de erro.
Database Logger (Ademar)
MySqlLogDao implementa o acesso ao banco MySQL usando JDBC, PreparedStatement e try-with-resources, abrindo uma conexão por chamada.

O método registrar trata falhas de gravação e informa o problema no System.err, sem interromper a entrega do arquivo.

A tabela acesso_log contém os campos: id, ip, data_hora, metodo, recurso, status, autorizado.
Security & Auth (Matheus)
PathValidator.resolve(rawPath) decodifica e normaliza o caminho solicitado e verifica se o resultado permanece dentro da pasta raiz permitida.

Também trata caminhos com barras codificadas, sequências de travessia de diretório, caracteres de controle e links simbólicos que apontem para fora da pasta permitida. A barra invertida é tratada como separador de caminho; se a normalização resultar em um caminho externo, o acesso é bloqueado.

Quando o caminho não é permitido, é lançada AccessDeniedException, que resulta em resposta HTTP 403 e registro com autorizado = false.
6. Interface gráfica JavaFX
O projeto possui uma interface gráfica implementada em MonitorApp, que permite:
- Iniciar e parar o servidor pelos botões Iniciar e Parar.
- Visualizar se o servidor está ligado ou desligado.
- Acompanhar a quantidade de conexões ativas.
- Consultar os registros recentes no Log Viewer.
A interface é opcional: o servidor também pode ser executado pelo terminal, sem abrir a janela JavaFX.
Manual de instalação, execução e testes
7. Requisitos
Para executar o projeto, é necessário ter instalado:
- JDK 17 ou superior.
- Maven 3.8 ou superior.
- MySQL 8.
8. Como baixar o projeto
Clone o repositório:
git clone URL_DO_REPOSITORIO
Entre na pasta do projeto:
cd j-webserver
9. Configuração do banco de dados
Na pasta principal do projeto, execute o arquivo schema.sql:
mysql -u root -p < schema.sql
O comando solicitará a senha do usuário MySQL local. O script cria o banco jwebserver e a tabela acesso_log, caso ainda não existam.
Configuração da conexão com o MySQL
O projeto utiliza o arquivo config.properties para guardar as configurações locais de conexão. Esse arquivo não é enviado ao GitHub, pois pode conter credenciais.

Cada pessoa que baixar o projeto deverá criar seu próprio arquivo:
1. Faça uma cópia de config.properties.example.
2. Renomeie a cópia para config.properties.
3. Abra o novo arquivo e preencha os dados da sua própria instalação do MySQL.
O arquivo de exemplo contém estas propriedades:
db.url=jdbc:mysql://localhost:3306/jwebserver?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Fortaleza
db.user=root
db.password=SUA_SENHA_AQUI
server.port=8080
server.root=www
Altere db.user e db.password conforme o usuário e a senha do MySQL do seu computador. Se necessário, ajuste também a URL de conexão. Mantenha os nomes das propriedades.

Importante: cada pessoa deve utilizar suas próprias credenciais. Não coloque sua senha pessoal no GitHub nem compartilhe seu config.properties. Envie apenas o arquivo config.properties.example, que contém o modelo sem a senha real.
10. Executando o servidor pelo terminal
Na pasta principal do projeto, execute:
mvn compile exec:java
Quando iniciar corretamente, o terminal exibirá uma mensagem indicando que o servidor está disponível em:
http://localhost:8080
Para utilizar outra porta, execute:
mvn compile exec:java -Dexec.args="9090"
Nesse caso, acesse o servidor pela porta 9090:
http://localhost:9090
11. Acessando o site estático
Com o servidor em execução, abra o navegador e acesse:
http://localhost:8080/
Os arquivos HTML, CSS e imagens são disponibilizados a partir da pasta www/.
12. Executando a interface gráfica JavaFX
Na pasta principal do projeto, execute:
mvn javafx:run
O Maven iniciará a aplicação JavaFX e abrirá a janela J-WebServer - Monitor.

O servidor começa desligado. Para iniciá-lo, clique no botão Iniciar. Para encerrá-lo, clique em Parar.

A janela mostra o estado do servidor, a quantidade de conexões ativas e os registros recentes consultados no banco de dados.

Importante: não tente iniciar ao mesmo tempo duas instâncias do servidor na mesma porta. Se iniciar o servidor pelo terminal com mvn compile exec:java, não clique em Iniciar no monitor para iniciar outra instância na mesma porta. Para testar o controle pela interface, execute mvn javafx:run e use o botão Iniciar nela.
13. Roteiro de demonstração e testes manuais
Com o servidor ligado, abra outro terminal para executar os comandos abaixo.
Teste 1 — Página inicial
curl -i http://localhost:8080/
Resultado esperado: 200 OK.
Teste 2 — Arquivo HTML e CSS
curl -i http://localhost:8080/sobre.html
curl -I http://localhost:8080/css/estilo.css
Resultado esperado: 200 OK para os arquivos existentes.
Teste 3 — Tentativa de acesso fora da pasta permitida
O navegador pode normalizar caminhos como ../. Por isso, utilize o terminal:
curl -i --path-as-is "http://localhost:8080/../pom.xml"
Resultado esperado: 403 Forbidden.

Também é possível testar barras codificadas:
curl -i "http://localhost:8080/..%2f..%2fetc/passwd"
Resultado esperado: 403 Forbidden.
Teste 4 — Arquivo inexistente
curl -i http://localhost:8080/nao-existe
Resultado esperado: 404 Not Found.
Teste 5 — Método HTTP não permitido
curl -i -X POST http://localhost:8080/
Resultado esperado: 405 Method Not Allowed.
Teste 6 — Múltiplas conexões simultâneas
No Git Bash, execute:
for i in {1..20}; do
  curl -s -o /dev/null -w "Cliente $i: HTTP %{http_code}\n" http://localhost:8080/ &
done
wait
Resultado esperado: respostas 200 dos 20 clientes.
14. Conferindo os registros no MySQL
Depois de realizar os testes, acesse o MySQL:
mysql -u root -p
Selecione o banco:
USE jwebserver;
Consulte os últimos registros:
SELECT id, ip, data_hora, metodo, recurso, status, autorizado
FROM acesso_log
ORDER BY id DESC
LIMIT 20;
Consulte a quantidade de registros por código de resposta:
SELECT status, COUNT(*) AS total
FROM acesso_log
GROUP BY status;
Consulte as tentativas não autorizadas:
SELECT *
FROM acesso_log
WHERE autorizado = FALSE;
15. Teste de funcionamento sem o MySQL
O servidor deve continuar entregando arquivos mesmo quando o banco de dados estiver indisponível.

Para verificar:
1. Inicie o servidor.
2. Pare temporariamente o serviço MySQL.
3. Faça uma requisição:
curl -i http://localhost:8080/
Resultado esperado: 200 OK, mesmo com o MySQL desligado.

Depois do teste, inicie novamente o serviço MySQL.
16. Testes automatizados
Para executar os testes automatizados disponíveis no projeto, utilize:
mvn test
Os testes verificam funcionalidades como interpretação de requisições HTTP, identificação de tipos de arquivos, validação de caminhos e funcionamento do servidor.

Os testes automatizados não precisam de uma conexão ativa com o MySQL: o teste de integração utiliza um DAO em memória.
17. Encerrando a execução
- Se estiver executando pelo terminal, pressione CTRL + C.
- Se estiver utilizando a interface JavaFX, clique em Parar ou feche a janela do monitor.
18. Observações finais
- A porta padrão do servidor é 8080.
- O banco de dados deve estar configurado para registrar os acessos.
- Cada pessoa deve configurar suas próprias credenciais no config.properties.
- O arquivo config.properties não deve ser compartilhado.
- O servidor pode ser executado pelo terminal sem a interface JavaFX.