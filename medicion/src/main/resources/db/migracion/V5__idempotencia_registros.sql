-- El telefono genera una clave por registro: reenviar el mismo no puede crear otra fila.
-- Se permite NULL para las filas historicas y para el alta manual desde otros clientes.
ALTER TABLE registro_observacion
    ADD COLUMN uuid_cliente VARCHAR(36) NULL;

CREATE UNIQUE INDEX uq_registro_cliente ON registro_observacion (id_sesion, uuid_cliente);
