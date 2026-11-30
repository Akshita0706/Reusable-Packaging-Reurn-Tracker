import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Console-based entry point for the Reusable Packaging Return Tracker (JAVA-P069).
 */
public class Main {
    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        DatabaseManager dbManager = new DatabaseManager();
        PackagingTrackerService service = new PackagingTrackerService(dbManager);

        System.out.println("==================================================");
        System.out.println("   REUSABLE PACKAGING RETURN TRACKER (JAVA-P069)  ");
        System.out.println("==================================================");
        System.out.println("Return Policy: " + ReturnPolicy.ALLOWED_DAYS + " days free | Late fee: "
                + ReturnPolicy.LATE_FEE_PER_DAY + "/day | Damage fee: 50% | Missing: 100%");

        boolean running = true;
        while (running) {
            printMenu();
            String choice = scanner.nextLine().trim();

            try {
                switch (choice) {
                    case "1":
                        handleRegisterCustomer(service);
                        break;
                    case "2":
                        handleRegisterItem(service);
                        break;
                    case "3":
                        handleIssuePackaging(service);
                        break;
                    case "4":
                        handleReturnPackaging(service);
                        break;
                    case "5":
                        handleViewLists(service);
                        break;
                    case "6":
                        service.printCustomerDepositReport();
                        break;
                    case "7":
                        service.printCirculationReport();
                        break;
                    case "8":
                        service.printUnreturnedAndExceptionReport(LocalDate.now());
                        break;
                    case "0":
                        running = false;
                        System.out.println("Goodbye!");
                        break;
                    default:
                        System.out.println("Invalid option. Please choose 0-8.");
                }
            } catch (PackagingException e) {
                System.out.println("[ERROR] " + e.getMessage());
            } catch (NumberFormatException e) {
                System.out.println("[ERROR] Please enter a valid number.");
            }
        }

        dbManager.close();
        scanner.close();
    }

    private static void printMenu() {
        System.out.println("\n--- MAIN MENU ---");
        System.out.println("1. Register Customer");
        System.out.println("2. Register Reusable Packaging Item");
        System.out.println("3. Issue Packaging (Customer Purchase)");
        System.out.println("4. Accept Packaging Return");
        System.out.println("5. View All Customers, Items & Active Issues");
        System.out.println("6. Report: Customer-wise Deposit Balances");
        System.out.println("7. Report: Packaging Circulation");
        System.out.println("8. Report: Unreturned, Overdue, Damaged & Missing Items");
        System.out.println("0. Exit");
        System.out.print("Enter choice: ");
    }

    private static void handleRegisterCustomer(PackagingTrackerService service) throws PackagingException {
        System.out.print("Enter Customer ID (e.g., C003): ");
        String id = scanner.nextLine();
        System.out.print("Enter Name: ");
        String name = scanner.nextLine();
        System.out.print("Enter Phone: ");
        String phone = scanner.nextLine();

        service.registerCustomer(id, name, phone);
        System.out.println("Customer registered successfully!");
    }

    private static void handleRegisterItem(PackagingTrackerService service) throws PackagingException {
        System.out.print("Enter Item ID (e.g., P005): ");
        String id = scanner.nextLine();
        System.out.print("Enter Item Name (e.g., Glass Bottle): ");
        String name = scanner.nextLine();
        System.out.print("Enter Category (Bottle / Container / Bag): ");
        String category = scanner.nextLine();
        System.out.print("Enter Refundable Deposit Amount: ");
        double deposit = Double.parseDouble(scanner.nextLine().trim());

        service.registerItem(id, name, category, deposit);
        System.out.println("Packaging item registered successfully!");
    }

    private static void handleIssuePackaging(PackagingTrackerService service) throws PackagingException {
        System.out.print("Enter Customer ID: ");
        String customerId = scanner.nextLine().trim();
        System.out.print("Enter Packaging Item IDs separated by comma (e.g., P001,P002): ");
        String rawIds = scanner.nextLine();

        List<String> itemIds = new ArrayList<>();
        for (String part : rawIds.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                itemIds.add(trimmed);
            }
        }

        LocalDate issueDate = LocalDate.now();
        List<IssueRecord> records = service.issuePackaging(customerId, itemIds, issueDate);

        double totalDeposit = records.stream().mapToDouble(IssueRecord::getDepositPaid).sum();
        System.out.println("\nPackaging Issued Successfully!");
        for (IssueRecord r : records) {
            System.out.println("  -> " + r);
        }
        System.out.printf("Total Refundable Security Deposit Collected: %.2f%n", totalDeposit);
    }

    private static void handleReturnPackaging(PackagingTrackerService service) throws PackagingException {
        List<IssueRecord> active = service.getActiveIssues();
        if (active.isEmpty()) {
            System.out.println("There are no active issued items to return.");
            return;
        }
        System.out.println("\nActive Issues:");
        active.forEach(System.out::println);

        System.out.print("\nEnter Issue ID to return (e.g., I001): ");
        String issueId = scanner.nextLine().trim();

        System.out.print("Enter Return Condition (GOOD / DAMAGED / MISSING): ");
        String condition = scanner.nextLine().trim();

        System.out.print("Enter Return Date (YYYY-MM-DD) or press Enter for today: ");
        String dateInput = scanner.nextLine().trim();
        LocalDate returnDate;
        if (dateInput.isEmpty()) {
            returnDate = LocalDate.now();
        } else {
            try {
                returnDate = LocalDate.parse(dateInput);
            } catch (DateTimeParseException e) {
                throw new PackagingException("Invalid date format. Please use YYYY-MM-DD.");
            }
        }

        IssueRecord updated = service.processReturn(issueId, condition, returnDate);
        System.out.println("\nReturn Processed Successfully!");
        System.out.printf("Deposit Paid: %.2f | Penalty Deducted: %.2f | Eligible Refund: %.2f%n",
                updated.getDepositPaid(), updated.getPenaltyAmount(), updated.getRefundAmount());
    }

    private static void handleViewLists(PackagingTrackerService service) {
        System.out.println("\n--- CUSTOMERS ---");
        service.getAllCustomers().forEach(System.out::println);

        System.out.println("\n--- PACKAGING ITEMS ---");
        service.getAllItems().forEach(System.out::println);

        System.out.println("\n--- ACTIVE ISSUES ---");
        List<IssueRecord> active = service.getActiveIssues();
        if (active.isEmpty()) {
            System.out.println("None.");
        } else {
            active.forEach(System.out::println);
        }
    }
}
