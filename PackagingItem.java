/**
 * Represents a reusable packaging item with a unique ID, category, and deposit amount.
 */
public class PackagingItem {
    private String itemId;
    private String name;
    private String category;
    private double depositAmount;
    private String status; // AVAILABLE, ISSUED, DAMAGED, MISSING

    public PackagingItem(String itemId, String name, String category, double depositAmount, String status) {
        this.itemId = itemId;
        this.name = name;
        this.category = category;
        this.depositAmount = depositAmount;
        this.status = status;
    }

    public String getItemId() {
        return itemId;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public double getDepositAmount() {
        return depositAmount;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    @Override
    public String toString() {
        return String.format("%s | %s (%s) | Deposit: %.2f | Status: %s",
                itemId, name, category, depositAmount, status);
    }
}
