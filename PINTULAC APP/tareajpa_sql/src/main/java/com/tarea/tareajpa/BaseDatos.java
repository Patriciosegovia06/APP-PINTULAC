package com.tarea.tareajpa;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.Map;
import java.util.Properties;

// Prepara PostgreSQL: crea la base, las tablas y los datos de ejemplo si faltan (con JDBC)
// y después inicia JPA, que trabaja sobre esas mismas tablas.
public final class BaseDatos {

    private static final Properties CONFIG = leerConfiguracion();

    private BaseDatos() {
    }

    private static Connection conectar(String url) throws SQLException {
        return DriverManager.getConnection(url, CONFIG.getProperty("usuario"), CONFIG.getProperty("clave"));
    }

    public static void preparar() {
        try {
            crearBase();
            crearTablasYDatos();
            Transacciones.iniciar(Map.of(
                    "jakarta.persistence.jdbc.url", CONFIG.getProperty("url"),
                    "jakarta.persistence.jdbc.user", CONFIG.getProperty("usuario"),
                    "jakarta.persistence.jdbc.password", CONFIG.getProperty("clave")));
        } catch (SQLException | RuntimeException ex) {
            throw new IllegalStateException(ex.getMessage(), ex);
        }
    }

    private static void crearTablasYDatos() throws SQLException {
        try (Connection con = conectar(CONFIG.getProperty("url"))) {
            con.setAutoCommit(false);
            try (Statement st = con.createStatement()) {
                st.execute(recurso("/tablas.sql"));
                try (ResultSet r = st.executeQuery("SELECT COUNT(*) FROM categoria")) {
                    r.next();
                    if (r.getLong(1) == 0) { // si ya hay datos no se tocan
                        st.execute(recurso("/datos.sql"));
                    }
                }
                con.commit();
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            }
        }
    }

    private static void crearBase() throws SQLException {
        String url = CONFIG.getProperty("url");
        int corte = url.lastIndexOf('/');
        String nombre = url.substring(corte + 1);
        // para crear una base hay que conectarse a otra que ya exista: "postgres"
        try (Connection con = conectar(url.substring(0, corte + 1) + "postgres");
             PreparedStatement buscar = con.prepareStatement("SELECT 1 FROM pg_database WHERE datname = ?")) {
            buscar.setString(1, nombre);
            try (ResultSet r = buscar.executeQuery()) {
                if (r.next()) {
                    return;
                }
            }
            try (Statement crear = con.createStatement()) {
                crear.executeUpdate("CREATE DATABASE \"" + nombre + "\"");
                System.out.println("Base de datos \"" + nombre + "\" creada.");
            }
        }
    }

    private static Properties leerConfiguracion() {
        Properties p = new Properties();
        try (InputStream in = BaseDatos.class.getResourceAsStream("/db.properties")) {
            p.load(in);
        } catch (IOException ex) {
            throw new IllegalStateException("No se pudo leer db.properties", ex);
        }
        return p;
    }

    private static String recurso(String ruta) {
        try (InputStream in = BaseDatos.class.getResourceAsStream(ruta)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException("No se pudo leer " + ruta, ex);
        }
    }
}
