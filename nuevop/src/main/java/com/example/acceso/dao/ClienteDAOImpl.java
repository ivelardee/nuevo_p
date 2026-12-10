package com.example.acceso.dao;

import com.example.acceso.dto.ClienteDTO;
import com.example.acceso.model.Cliente;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

/** Implementación JDBC del DAO; usa el DataSource MySQL configurado por Spring Boot. */
@Repository("clienteJdbcDAO")
public class ClienteDAOImpl implements ClienteDAO {
    private static final String SELECT_FIELDS =
            "id, nombre, documento, celular, correo, direccion, estado";

    private final JdbcTemplate jdbc;

    private final RowMapper<Cliente> clienteMapper = (rs, rowNum) -> {
        Cliente cliente = new Cliente();
        cliente.setId(rs.getLong("id"));
        cliente.setNombre(rs.getString("nombre"));
        cliente.setDocumento(rs.getString("documento"));
        cliente.setCelular(rs.getString("celular"));
        cliente.setCorreo(rs.getString("correo"));
        cliente.setDireccion(rs.getString("direccion"));
        cliente.setEstado(rs.getInt("estado"));
        return cliente;
    };

    public ClienteDAOImpl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Cliente> listarActivos() {
        return jdbc.query("SELECT " + SELECT_FIELDS + " FROM clientes WHERE estado <> 2 ORDER BY nombre", clienteMapper);
    }

    @Override
    public Optional<Cliente> buscarPorId(Long id) {
        return jdbc.query("SELECT " + SELECT_FIELDS + " FROM clientes WHERE id = ?", clienteMapper, id)
                .stream().findFirst();
    }

    @Override
    public Long registrar(ClienteDTO datos) {
        String sql = "INSERT INTO clientes (nombre, documento, celular, correo, direccion, estado) "
                + "VALUES (?, ?, ?, ?, ?, 1)";
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, datos.getNombre());
            statement.setString(2, datos.getDocumento());
            statement.setString(3, datos.getCelular());
            statement.setString(4, datos.getCorreo());
            statement.setString(5, datos.getDireccion());
            return statement;
        }, keys);
        Number key = keys.getKey();
        if (key == null) throw new IllegalStateException("MySQL no devolvió el identificador del cliente registrado.");
        return key.longValue();
    }

    @Override
    public boolean actualizar(Long id, ClienteDTO datos) {
        String sql = "UPDATE clientes SET nombre = ?, documento = ?, celular = ?, correo = ?, direccion = ? WHERE id = ?";
        return jdbc.update(sql, datos.getNombre(), datos.getDocumento(), datos.getCelular(),
                datos.getCorreo(), datos.getDireccion(), id) == 1;
    }

    @Override
    public boolean inactivar(Long id) {
        return jdbc.update("UPDATE clientes SET estado = 2 WHERE id = ?", id) == 1;
    }
}
