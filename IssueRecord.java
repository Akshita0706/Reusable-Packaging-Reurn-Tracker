import java.time.LocalDate;

/**
 * Tracks a single packaging issue during a customer purchase and its return details.
 */
public class IssueRecord {
    private String issueId;
    private String customerId;
    private String itemId;
    private LocalDate issueDate;
    private LocalDate dueDate;
    private LocalDate returnDate;
    private double depositPaid;
    private double refundAmount;
    private double penaltyAmount;
    private String status; // ACTIVE, RETURNED, DAMAGED, MISSING

    public IssueRecord(String issueId, String customerId, String itemId,
                       LocalDate issueDate, LocalDate dueDate, double depositPaid) {
        this.issueId = issueId;
        this.customerId = customerId;
        this.itemId = itemId;
        this.issueDate = issueDate;
        this.dueDate = dueDate;
        this.depositPaid = depositPaid;
        this.refundAmount = 0.0;
        this.penaltyAmount = 0.0;
        this.status = "ACTIVE";
    }

    public String getIssueId() {
        return issueId;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getItemId() {
        return itemId;
    }

    public LocalDate getIssueDate() {
        return issueDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public LocalDate getReturnDate() {
        return returnDate;
    }

    public void setReturnDate(LocalDate returnDate) {
        this.returnDate = returnDate;
    }

    public double getDepositPaid() {
        return depositPaid;
    }

    public double getRefundAmount() {
        return refundAmount;
    }

    public void setRefundAmount(double refundAmount) {
        this.refundAmount = refundAmount;
    }

    public double getPenaltyAmount() {
        return penaltyAmount;
    }

    public void setPenaltyAmount(double penaltyAmount) {
        this.penaltyAmount = penaltyAmount;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean isOverdue(LocalDate checkDate) {
        return "ACTIVE".equals(status) && checkDate.isAfter(dueDate);
    }

    @Override
    public String toString() {
        return String.format("%s | Customer: %s | Item: %s | Issued: %s | Due: %s | Deposit: %.2f | Status: %s",
                issueId, customerId, itemId, issueDate, dueDate, depositPaid, status);
    }
}
