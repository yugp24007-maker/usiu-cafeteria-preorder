package cafeteria.ui;

/** A screen that can reload its data from the database. */
public interface Refreshable {

    /** Reloads and shows an error message if the database cannot be reached. */
    void load();
}
