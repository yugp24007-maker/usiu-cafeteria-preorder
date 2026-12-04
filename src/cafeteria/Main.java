package cafeteria;

import cafeteria.dao.DBConnection;
import cafeteria.dao.SchemaInitializer;
import cafeteria.ui.LoginFrame;
import cafeteria.ui.Theme;
import java.awt.EventQueue;
import javax.swing.JOptionPane;

/**
 * USIU-Africa Cafeteria Pre-Order System.
 * Start here: sets the look and feel, makes sure the database exists, then shows the login window.
 */
public class Main {

    /**
     * @param args the command line arguments
     */
    public static void main(String[] args) {
        Theme.install(); // Nimbus look and feel with our colours

        /* Create and display the form */
        EventQueue.invokeLater(() -> {
            try {
                SchemaInitializer.init(); // creates cafeteria_db and the demo data the first time
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(null,
                        "The program could not connect to the database.\n\n"
                        + "1. Open the XAMPP Control Panel and start MySQL.\n"
                        + "2. Make sure the MySQL JDBC driver is added to the project (Libraries).\n"
                        + "3. Check the user and password in DBConnection.java (XAMPP default: root, no password).\n\n"
                        + "Details: " + ex.getMessage(),
                        "Cafeteria - database problem", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
            Runtime.getRuntime().addShutdownHook(new Thread(() -> DBConnection.getInstance().close()));
            new LoginFrame().setVisible(true);
        });
    }
}
