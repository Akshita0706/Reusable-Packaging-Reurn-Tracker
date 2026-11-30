import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Predefined return rules for calculating penalties and eligible deposit refunds.
 */
public class ReturnPolicy {
    public static final int ALLOWED_DAYS = 7;
    public static final double LATE_FEE_PER_DAY = 5.0;
    public static final double DAMAGE_FEE_PERCENT = 0.50; // 50% of deposit

    /**
     * Calculates the total penalty for a returned, damaged, or missing item.
     */
    public static double calculatePenalty(double deposit, LocalDate dueDate,
                                          LocalDate returnDate, String condition) {
        if ("MISSING".equalsIgnoreCase(condition)) {
            return deposit; // Full deposit forfeited for missing item
        }

        double penalty = 0.0;

        if ("DAMAGED".equalsIgnoreCase(condition)) {
            penalty += deposit * DAMAGE_FEE_PERCENT;
        }

        if (returnDate.isAfter(dueDate)) {
            long daysLate = ChronoUnit.DAYS.between(dueDate, returnDate);
            penalty += daysLate * LATE_FEE_PER_DAY;
        }

        // Penalty cannot exceed the deposit paid
        return Math.min(penalty, deposit);
    }

    /**
     * Calculates the eligible refund after deducting applicable penalties.
     */
    public static double calculateRefund(double deposit, LocalDate dueDate,
                                         LocalDate returnDate, String condition) {
        double penalty = calculatePenalty(deposit, dueDate, returnDate, condition);
        return Math.max(0.0, deposit - penalty);
    }

    public static long getOverdueDays(LocalDate dueDate, LocalDate checkDate) {
        if (checkDate.isAfter(dueDate)) {
            return ChronoUnit.DAYS.between(dueDate, checkDate);
        }
        return 0;
    }
}
