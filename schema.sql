-- Execute uma vez em cada máquina:  mysql -u root -p < schema.sql
CREATE DATABASE IF NOT EXISTS jwebserver
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE jwebserver;

CREATE TABLE IF NOT EXISTS acesso_log (
  id         BIGINT        NOT NULL AUTO_INCREMENT,
  ip         VARCHAR(45)   NOT NULL,
  data_hora  DATETIME(3)   NOT NULL,
  metodo     VARCHAR(16)   NOT NULL,
  recurso    VARCHAR(1000) NOT NULL,
  status     INT           NOT NULL,
  autorizado BOOLEAN       NOT NULL DEFAULT TRUE,
  PRIMARY KEY (id),
  INDEX idx_data_hora (data_hora),
  INDEX idx_autorizado (autorizado)
) ENGINE=InnoDB;
