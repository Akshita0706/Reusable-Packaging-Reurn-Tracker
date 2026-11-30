import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Core service managing customers, packaging items, issue/return workflows, and reports.
 */
public class PackagingTrackerService {
    private final Map<String, Customer> customers = new HashMap<>();
    private final Map<String, PackagingItem> items = new HashMap<>();
    private final Map<String, IssueRecord> issueMap = new HashMap<>();
    private final ArrayList<IssueRecord> issueHistory = new ArrayList<>();
    private final DatabaseManager dbManager;

    public PackagingTrackerService(DatabaseManager dbManager) {
        this.dbManager = dbManager;
        this.dbManager.loadAllData(customers, items, issueHistory, issueMap);

        // Add sample starter data if empty so reports and demos work right away
        if (customers.isEmpty() && items.isEmpty()) {
            loadSampleData();
        }
    }

    private void loadSampleData() {
        try {
            registerCustomer("C001", "Aarav Sharma", "9876543210");
            registerCustomer("C002", "Priya Verma", "9876501234");

            registerItem("P001", "Glass Milk Bottle", "Bottle", 50.0);
            registerItem("P002", "Steel Lunch Box", "Container", 120.0);
            registerItem("P003", "Canvas Tote Bag", "Bag", 40.0);
            registerItem("P004", "Glass Juice Jar", "Bottle", 60.0);

            // Create one older active issue so overdue tracking can be seen immediately
            IssueRecord overdueSample = new IssueRecord(
                    "I001", "C001", "P004",
                    LocalDate.now().minusDays(10),
                    LocalDate.now().minusDays(3),
                    60.0);
            items.get("P004").setStatus("ISSUED");
            issueHistory.add(overdueSample);
            issueMap.put(overdueSample.getIssueId(), overdueSample);
            dbManager.saveIssueTransaction(overdueSample, "ISSUED");
        } catch (PackagingException e) {
            System.out.println("Note: " + e.getMessage());
        }
    }

    // 1. Register Customer
    public void registerCustomer(String customerId, String name, String phone) throws PackagingException {
        if (customerId == null || customerId.trim().isEmpty()) {
            throw new PackagingException("Customer ID cannot be empty.");
        }
        if (customers.containsKey(customerId)) {
            throw new PackagingException("Customer ID already exists: " + customerId);
        }
        Customer customer = new Customer(customerId.trim(), name.trim(), phone.trim());
        dbManager.saveCustomer(customer);
        customers.put(customer.getCustomerId(), customer);
    }

    // 1. Register Reusable Packaging Item
    public void registerItem(String itemId, String name, String category, double depositAmount)
            throws PackagingException {
        if (itemId == null || itemId.trim().isEmpty()) {
            throw new PackagingException("Item ID cannot be empty.");
        }
        if (items.containsKey(itemId)) {
            throw new PackagingException("Packaging Item ID already exists: " + itemId);
        }
        if (depositAmount <= 0) {
            throw new PackagingException("Deposit amount must be greater than 0.");
        }
        PackagingItem item = new PackagingItem(itemId.trim(), name.trim(), category.trim(), depositAmount, "AVAILABLE");
        dbManager.saveItem(item);
        items.put(item.getItemId(), item);
    }

    // 2. Issue packaging items during a customer purchase and calculate total security deposit
    public List<IssueRecord> issuePackaging(String customerId, List<String> itemIds, LocalDate issueDate)
            throws PackagingException {
        Customer customer = customers.get(customerId);
        if (customer == null) {
            throw new PackagingException("Customer not found: " + customerId);
        }
        if (itemIds == null || itemIds.isEmpty()) {
            throw new PackagingException("No packaging items selected for issue.");
        }

        // Validate all items before making any changes
        for (String itemId : itemIds) {
            PackagingItem item = items.get(itemId);
            if (item == null) {
                throw new PackagingException("Packaging item not found: " + itemId);
            }
            if (!"AVAILABLE".equals(item.getStatus())) {
                throw new PackagingException("Item " + itemId + " is not available (Current status: " + item.getStatus() + ").");
            }
        }

        List<IssueRecord> createdRecords = new ArrayList<>();
        LocalDate dueDate = issueDate.plusDays(ReturnPolicy.ALLOWED_DAYS);

        for (String itemId : itemIds) {
            PackagingItem item = items.get(itemId);
            String issueId = generateNextIssueId();
            IssueRecord record = new IssueRecord(issueId, customerId, itemId, issueDate, dueDate, item.getDepositAmount());

            dbManager.saveIssueTransaction(record, "ISSUED");
            item.setStatus("ISSUED");
            issueHistory.add(record);
            issueMap.put(issueId, record);
            createdRecords.add(record);
        }

        return createdRecords;
    }

    private String generateNextIssueId() {
        int nextNum = issueHistory.size() + 1;
        String id = String.format("I%03d", nextNum);
        while (issueMap.containsKey(id)) {
            nextNum++;
            id = String.format("I%03d", nextNum);
        }
        return id;
    }

    // 3 & 4. Accept packaging return, verify active issue record, apply return policy, and calculate refund
    public IssueRecord processReturn(String issueId, String condition, LocalDate returnDate)
            throws PackagingException {
        IssueRecord record = issueMap.get(issueId);
        if (record == null) {
            throw new PackagingException("Issue record not found: " + issueId);
        }
        if (!"ACTIVE".equals(record.getStatus())) {
            throw new PackagingException("Issue " + issueId + " is already closed (Status: " + record.getStatus() + ").");
        }

        String normalizedCondition = condition.trim().toUpperCase();
        String newRecordStatus;
        String newItemStatus;

        if ("GOOD".equals(normalizedCondition)) {
            newRecordStatus = "RETURNED";
            newItemStatus = "AVAILABLE";
        } else if ("DAMAGED".equals(normalizedCondition)) {
            newRecordStatus = "DAMAGED";
            newItemStatus = "DAMAGED";
        } else if ("MISSING".equals(normalizedCondition)) {
            newRecordStatus = "MISSING";
            newItemStatus = "MISSING";
        } else {
            throw new PackagingException("Invalid condition. Choose GOOD, DAMAGED, or MISSING.");
        }

        double penalty = ReturnPolicy.calculatePenalty(
                record.getDepositPaid(), record.getDueDate(), returnDate, normalizedCondition);
        double refund = ReturnPolicy.calculateRefund(
                record.getDepositPaid(), record.getDueDate(), returnDate, normalizedCondition);

        record.setReturnDate(returnDate);
        record.setPenaltyAmount(penalty);
        record.setRefundAmount(refund);
        record.setStatus(newRecordStatus);

        dbManager.saveReturnTransaction(record, newItemStatus);
        items.get(record.getItemId()).setStatus(newItemStatus);

        return record;
    }

    // Helper listings
    public List<Customer> getAllCustomers() {
        return new ArrayList<>(customers.values());
    }

    public List<PackagingItem> getAllItems() {
        return new ArrayList<>(items.values());
    }

    public List<IssueRecord> getActiveIssues() {
        return issueHistory.stream()
                .filter(r -> "ACTIVE".equals(r.getStatus()))
                .collect(Collectors.toList());
    }

    // 5a. Report: Customer-wise Deposit Balances (using Java Streams)
    public void printCustomerDepositReport() {
        System.out.println("\n===== CUSTOMER-WISE DEPOSIT BALANCES =====");
        if (customers.isEmpty()) {
            System.out.println("No customers registered.");
            return;
        }

        for (Customer c : customers.values()) {
            double activeDeposit = issueHistory.stream()
                    .filter(r -> r.getCustomerId().equals(c.getCustomerId()) && "ACTIVE".equals(r.getStatus()))
                    .mapToDouble(IssueRecord::getDepositPaid)
                    .sum();

            double totalRefunded = issueHistory.stream()
                    .filter(r -> r.getCustomerId().equals(c.getCustomerId()) && !"ACTIVE".equals(r.getStatus()))
                    .mapToDouble(IssueRecord::getRefundAmount)
                    .sum();

            double totalPenalties = issueHistory.stream()
                    .filter(r -> r.getCustomerId().equals(c.getCustomerId()) && !"ACTIVE".equals(r.getStatus()))
                    .mapToDouble(IssueRecord::getPenaltyAmount)
                    .sum();

            long activeItemsCount = issueHistory.stream()
                    .filter(r -> r.getCustomerId().equals(c.getCustomerId()) && "ACTIVE".equals(r.getStatus()))
                    .count();

            System.out.printf("%s (%s) | Active Items: %d | Held Deposit: %.2f | Refunded: %.2f | Penalties: %.2f%n",
                    c.getCustomerId(), c.getName(), activeItemsCount, activeDeposit, totalRefunded, totalPenalties);
        }
    }

    // 5b. Report: Packaging Circulation Report (using Java Streams)
    public void printCirculationReport() {
        System.out.println("\n===== PACKAGING CIRCULATION REPORT =====");
        System.out.println("Total Registered Items: " + items.size());

        Map<String, Long> statusCounts = items.values().stream()
                .collect(Collectors.groupingBy(PackagingItem::getStatus, Collectors.counting()));

        System.out.println("By Status -> AVAILABLE: " + statusCounts.getOrDefault("AVAILABLE", 0L)
                + ", ISSUED: " + statusCounts.getOrDefault("ISSUED", 0L)
                + ", DAMAGED: " + statusCounts.getOrDefault("DAMAGED", 0L)
                + ", MISSING: " + statusCounts.getOrDefault("MISSING", 0L));

        Map<String, Long> categoryCounts = items.values().stream()
                .collect(Collectors.groupingBy(PackagingItem::getCategory, Collectors.counting()));

        System.out.println("By Category:");
        categoryCounts.forEach((category, count) ->
                System.out.println("  - " + category + ": " + count + " item(s)"));
    }

    // 5c. Report: Unreturned, Overdue, Damaged, and Missing Items (using Java Streams)
    public void printUnreturnedAndExceptionReport(LocalDate checkDate) {
        System.out.println("\n===== UNRETURNED & OVERDUE ITEMS REPORT (As of " + checkDate + ") =====");

        List<IssueRecord> active = issueHistory.stream()
                .filter(r -> "ACTIVE".equals(r.getStatus()))
                .collect(Collectors.toList());

        if (active.isEmpty()) {
            System.out.println("No unreturned packaging items right now.");
        } else {
            for (IssueRecord r : active) {
                long overdueDays = ReturnPolicy.getOverdueDays(r.getDueDate(), checkDate);
                String tag = overdueDays > 0 ? "OVERDUE by " + overdueDays + " day(s)" : "On Time";
                System.out.printf("%s | Customer: %s | Item: %s | Due: %s | Deposit: %.2f | %s%n",
                        r.getIssueId(), r.getCustomerId(), r.getItemId(),
                        r.getDueDate(), r.getDepositPaid(), tag);
            }
        }

        List<PackagingItem> problemItems = items.values().stream()
                .filter(i -> "DAMAGED".equals(i.getStatus()) || "MISSING".equals(i.getStatus()))
                .collect(Collectors.toList());

        System.out.println("\n--- Damaged / Missing Packaging Items ---");
        if (problemItems.isEmpty()) {
            System.out.println("None.");
        } else {
            problemItems.forEach(System.out::println);
        }
    }
}
