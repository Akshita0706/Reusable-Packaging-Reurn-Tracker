# JAVA-P069 – Reusable Packaging Return Tracker

An easy, clean Java console application covering Topic 72 (**Reusable Packaging Return Tracker**).

## Functional Requirements Covered
1. **Register customers and reusable packaging items** with unique IDs, categories, and refundable deposit amounts.
2. **Record packaging issues during customer purchases** and calculate total refundable security deposits.
3. **Accept packaging returns**, verify active issue records, and calculate eligible deposit refunds.
4. **Track damaged, missing, and overdue packaging items** using predefined return policies:
   - Free return window: **7 days**
   - Overdue penalty: **5.0 per day late**
   - Damaged item penalty: **50% of deposit**
   - Missing item penalty: **100% of deposit** (0 refund)
5. **Generate reports**:
   - Customer-wise deposit balances
   - Packaging circulation summary (by status and category)
   - Unreturned, overdue, damaged, and missing item report

## Java Concepts Used
- **OOP**: `Customer`, `PackagingItem`, `IssueRecord`, `ReturnPolicy`, `PackagingTrackerService`
- **HashMap & ArrayList**: Fast ID lookups (`HashMap`) and ordered issue history (`ArrayList`)
- **Custom Exceptions**: `PackagingException`
- **JDBC Transactions**: `DatabaseManager` (`setAutoCommit(false)`, `commit()`, `rollback()`)
- **Streams**: Java Stream API (`filter`, `mapToDouble`, `collect(Collectors.groupingBy(...))`, `count`) for reports

## How to Compile & Run

### Option 1: Run Immediately (No external JAR needed)
`DatabaseManager` automatically runs in memory-only mode if no SQLite JDBC JAR is present:

```bash
javac src/*.java
java -cp src Main
```

### Option 2: Run with SQLite Database Persistence (JDBC Transactions)
Download `sqlite-jdbc` (e.g., `sqlite-jdbc-3.45.1.0.jar`) into a `lib/` folder and run:

```bash
javac src/*.java
java -cp "src:lib/*" Main
```
*(On Windows, use `;` instead of `:` in `-cp "src;lib/*"`.)*
