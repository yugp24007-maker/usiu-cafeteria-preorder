package cafeteria.model;

import cafeteria.util.PasswordUtil;

/**
 * Parent class of everyone who logs in. Customer, KitchenStaff, Cashier and Admin
 * inherit these login attributes and add only what is specific to them (inheritance).
 * Attributes are private and reached through getters and setters (encapsulation).
 */
public abstract class User {

    private int userId;
    private String name;
    private String email;
    private String passwordHash;
    private String salt;
    private boolean active = true;
    private boolean loggedIn;

    /** Each subclass says which role it represents (polymorphism). */
    public abstract Role getRole();

    /** Checks the password against the stored hash. Deactivated accounts cannot log in. */
    public boolean login(String plainPassword) {
        loggedIn = active && PasswordUtil.verify(plainPassword, salt, passwordHash);
        return loggedIn;
    }

    public void logout() {
        loggedIn = false;
    }

    public boolean isLoggedIn() {
        return loggedIn;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getSalt() {
        return salt;
    }

    public void setSalt(String salt) {
        this.salt = salt;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public String toString() {
        return name;
    }
}
