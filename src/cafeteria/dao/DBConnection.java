package cafeteria.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.TimeZone;

/**
 * Singleton pattern: the whole program shares ONE database connection.
 * This replaces the myconnection() method we wrote in class, so every form no longer
 * has to open its own connection.
 *
 * XAMPP's MySQL runs on localhost:3306 with the user "root" and an empty password.
 * Change the constants below if your setup is different.
 */
public final class DBConnection {

    public static final String HOST = "localhost";
    public static final int PORT = 3306;
    public static final String DATABASE = "cafeteria_db";
    public static final String USER = "root";
    public static final String PASSWORD = "";

    private static DBConnection instance;
    private Connection cn;

    private DBConnection() {
    }

    public static synchronized DBConnection getInstance() {
        if (instance == null) {
            instance = new DBConnection();
        }
        return instance;
    }

    private static String options() {
        // serverTimezone = this computer's own zone, so dates and times are never shifted
        return "?useSSL=false&allowPublicKeyRetrieval=true&useUnicode=true&characterEncoding=UTF-8"
                + "&serverTimezone=" + TimeZone.getDefault().getID();
    }

    /** Connection to the MySQL server itself (before our database exists). */
    static Connection openServerConnection() throws SQLException {
        return DriverManager.getConnection("jdbc:mysql://" + HOST + ":" + PORT + "/" + options(), USER, PASSWORD);
    }

    /** The shared connection to cafeteria_db. It reconnects by itself if it was dropped. */
    public synchronized Connection get() throws SQLException {
        if (cn == null || cn.isClosed() || !cn.isValid(2)) {
            cn = DriverManager.getConnection(
                    "jdbc:mysql://" + HOST + ":" + PORT + "/" + DATABASE + options(), USER, PASSWORD);
        }
        return cn;
    }

    public synchronized void close() {
        try {
            if (cn != null) {
                cn.close();
            }
        } catch (SQLException ignored) {
            // nothing useful to do while shutting down
        }
        cn = null;
    }

    /** True when an INSERT/UPDATE failed because the value already exists (error 1062). */
    public static boolean isDuplicate(SQLException ex) {
        return ex.getErrorCode() == 1062 || (ex instanceof SQLIntegrityConstraintViolationException
                && String.valueOf(ex.getMessage()).toLowerCase().contains("duplicate"));
    }

    /** True when a DELETE failed because other rows still refer to this one (error 1451). */
    public static boolean isInUse(SQLException ex) {
        return ex.getErrorCode() == 1451 || (ex instanceof SQLIntegrityConstraintViolationException
                && !isDuplicate(ex));
    }
}
