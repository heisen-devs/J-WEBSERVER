CREATE DATABASE IF NOT EXISTS jwebserver CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE jwebserver;

CREATE TABLE IF NOT EXISTS logs_acesso (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    ip_cliente  VARCHAR(45)   NOT NULL,
    data_hora   DATETIME      NOT NULL,
    recurso     VARCHAR(2048) NOT NULL,
    status_http SMALLINT      NOT NULL,
    INDEX idx_status (status_http),
    INDEX idx_data_hora (data_hora)
);

-- Tentativas de acesso não autorizadas (403), para análise de segurança
CREATE OR REPLACE VIEW vw_tentativas_nao_autorizadas AS
    SELECT id, ip_cliente, data_hora, recurso
    FROM logs_acesso
    WHERE status_http = 403;

-- Consultas úteis para o "Relatório de Banco de Dados" da apresentação:
-- SELECT * FROM logs_acesso ORDER BY data_hora DESC LIMIT 50;
-- SELECT status_http, COUNT(*) AS total FROM logs_acesso GROUP BY status_http;
-- SELECT * FROM vw_tentativas_nao_autorizadas;
