CREATE TABLE lote_adopcion (
    id BIGINT NOT NULL AUTO_INCREMENT,
    lote_historico_id BIGINT NOT NULL,
    lote_operacion_id BIGINT NOT NULL,
    cantidad INT NOT NULL,
    usuario_id BIGINT NOT NULL,
    fecha TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_adopcion_historico_destino (lote_historico_id, lote_operacion_id),
    CONSTRAINT fk_adopcion_historico FOREIGN KEY (lote_historico_id) REFERENCES lote_stock(id),
    CONSTRAINT fk_adopcion_operacion FOREIGN KEY (lote_operacion_id) REFERENCES lote_stock_operacion(id),
    CONSTRAINT fk_adopcion_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id)
) ENGINE=InnoDB;
