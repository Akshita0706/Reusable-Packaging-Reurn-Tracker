import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Handles SQLite database persistence using JDBC and explicit transactions.
 * If the JDBC driver JAR is not on the classpath, the app runs in memory mode.
 */
public class DatabaseManager {
    private static final String DB_URL = "jdbc:sqlite:packaging_tracker.db";
    private Connection connection;
    private boolean enabled = false;

    public DatabaseManager() {
        try {
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection(DB_URL);
            createTables();
            enabled = true;
            System.out.println("[DB] Connected to SQLite database (JDBC transactions enabled).");
        } catch (ClassNotFoundException e) {
            System.out.println("[DB] SQLite JDBC driver not found. Running in memory-only mode.");
        } catch (SQLException e) {
            System.out.println("[DB] Could not connect to database: " + e.getMessage());
            System.out.println("[DB] Running in memory-only mode.");
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    private void createTables() throws SQLException {
        String createCustomers = "CREATE TABLE IF NOT EXISTS customers ("
                + "customer_id TEXT PRIMARY KEY, "
                + "name TEXT NOT NULL, "
                + "phone TEXT NOT NULL)";

        String createItems = "CREATE TABLE IF NOT EXISTS packaging_items ("
                + "item_id TEXT PRIMARY KEY, "
                + "name TEXT NOT NULL, "
                + "category TEXT NOT NULL, "
                + "deposit_amount REAL NOT NULL, "
                + "status TEXT NOT NULL)";

        String createIssues = "CREATE TABLE IF NOT EXISTS issue_records ("
                + "issue_id TEXT PRIMARY KEY, "
                + "customer_id TEXT NOT NULL, "
                + "item_id TEXT NOT NULL, "
                + "issue_date TEXT NOT NULL, "
                + "due_date TEXT NOT NULL, "
                + "return_date TEXT, "
                + "deposit_paid REAL NOT NULL, "
                + "refund_amount REAL NOT NULL, "
                + "penalty_amount REAL NOT NULL, "
                + "status TEXT NOT NULL)";

        try (Statement stmt = connection.createStatement()) {
            stmt.execute(createCustomers);
            stmt.execute(createItems);
            stmt.execute(createIssues);
        }
    }

    public void loadAllData(Map<String, Customer> customers,
                            Map<String, PackagingItem> items,
                            List<IssueRecord> issueList,
                            Map<String, IssueRecord> issueMap) {
        if (!enabled) {
            return;
        }
        try (Statement stmt = connection.createStatement()) {
            try (ResultSet rs = stmt.executeQuery("SELECT * FROM customers")) {
                while (rs.next()) {
                    Customer c = new Customer(
                            rs.getString("customer_id"),
                            rs.getString("name"),
                            rs.getString("phone"));
                    customers.put(c.getCustomerId(), c);
                }
            }
            try (ResultSet rs = stmt.executeQuery("SELECT * FROM packaging_items")) {
                while (rs.next()) {
                    PackagingItem item = new PackagingItem(
                            rs.getString("item_id"),
                            rs.getString("name"),
                            rs.getString("category"),
                            rs.getDouble("deposit_amount"),
                            rs.getString("status"));
                    items.put(item.getItemId(), item);
                }
            }
            try (ResultSet rs = stmt.executeQuery("SELECT * FROM issue_records")) {
                while (rs.next()) {
                    IssueRecord record = new IssueRecord(
                            rs.getString("issue_id"),
                            rs.getString("customer_id"),
                            rs.getString("item_id"),
                            LocalDate.parse(rs.getString("issue_date")),
                            LocalDate.parse(rs.getString("due_date")),
                            rs.getDouble("deposit_paid"));
                    String retDate = rs.getString("return_date");
                    if (retDate != null && !retDate.isEmpty()) {
                        record.setReturnDate(LocalDate.parse(retDate));
                    }
                    record.setRefundAmount(rs.getDouble("refund_amount"));
                    record.setPenaltyAmount(rs.getDouble("penalty_amount"));
                    record.setStatus(rs.getString("status"));
                    issueList.add(record);
                    issueMap.put(record.getIssueId(), record);
                }
            }
        } catch (SQLException e) {
            System.out.println("[DB] Failed to load saved data: " + e.getMessage());
        }
    }

    public void saveCustomer(Customer customer) throws PackagingException {
        if (!enabled) {
            return;
        }
        String sql = "INSERT INTO customers (customer_id, name, phone) VALUES (?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, customer.getCustomerId());
            ps.setString(2, customer.getName());
            ps.setString(3, customer.getPhone());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PackagingException("Database error saving customer: " + e.getMessage());
        }
    }

    public void saveItem(PackagingItem item) throws PackagingException {
        if (!enabled) {
            return;
        }
        String sql = "INSERT INTO packaging_items (item_id, name, category, deposit_amount, status) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, item.getItemId());
            ps.setString(2, item.getName());
            ps.setString(3, item.getCategory());
            ps.setDouble(4, item.getDepositAmount());
            ps.setString(5, item.getStatus());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PackagingException("Database error saving packaging item: " + e.getMessage());
        }
    }

    /**
     * JDBC Transaction: inserts issue record AND updates item status together.
     * Rolls back if either step fails.
     */
    public void saveIssueTransaction(IssueRecord record, String newItemStatus) throws PackagingException {
        if (!enabled) {
            return;
        }
        String insertIssue = "INSERT INTO issue_records "
                + "(issue_id, customer_id, item_id, issue_date, due_date, return_date, deposit_paid, refund_amount, penalty_amount, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        String updateItem = "UPDATE packaging_items SET status = ? WHERE item_id = ?";

        try {
            connection.setAutoCommit(false);

            try (PreparedStatement psIssue = connection.prepareStatement(insertIssue);
                 PreparedStatement psItem = connection.prepareStatement(updateItem)) {

                psIssue.setString(1, record.getIssueId());
                psIssue.setString(2, record.getCustomerId());
                psIssue.setString(3, record.getItemId());
                psIssue.setString(4, record.getIssueDate().toString());
                psIssue.setString(5, record.getDueDate().toString());
                psIssue.setString(6, null);
                psIssue.setDouble(7, record.getDepositPaid());
                psIssue.setDouble(8, record.getRefundAmount());
                psIssue.setDouble(9, record.getPenaltyAmount());
                psIssue.setString(10, record.getStatus());
                psIssue.executeUpdate();

                psItem.setString(1, newItemStatus);
                psItem.setString(2, record.getItemId());
                psItem.executeUpdate();

                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw new PackagingException("Transaction rolled back during issue: " + e.getMessage());
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new PackagingException("Database transaction error: " + e.getMessage());
        }
    }

    /**
     * JDBC Transaction: updates issue record AND packaging item status together on return.
     * Rolls back if either step fails.
     */
    public void saveReturnTransaction(IssueRecord record, String newItemStatus) throws PackagingException {
        if (!enabled) {
            return;
        }
        String updateIssue = "UPDATE issue_records SET return_date = ?, refund_amount = ?, penalty_amount = ?, status = ? WHERE issue_id = ?";
        String updateItem = "UPDATE packaging_items SET status = ? WHERE item_id = ?";

        try {
            connection.setAutoCommit(false);

            try (PreparedStatement psIssue = connection.prepareStatement(updateIssue);
                 PreparedStatement psItem = connection.prepareStatement(updateItem)) {

                psIssue.setString(1, record.getReturnDate().toString());
                psIssue.setDouble(2, record.getRefundAmount());
                psIssue.setDouble(3, record.getPenaltyAmount());
                psIssue.setString(4, record.getStatus());
                psIssue.setString(5, record.getIssueId());
                psIssue.executeUpdate();

                psItem.setString(1, newItemStatus);
                psItem.setString(2, record.getItemId());
                psItem.executeUpdate();

                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw new PackagingException("Transaction rolled back during return: " + e.getMessage());
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new PackagingException("Database transaction error: " + e.getMessage());
        }
    }

    public void close() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException ignored) {
            }
        }
    }
}
