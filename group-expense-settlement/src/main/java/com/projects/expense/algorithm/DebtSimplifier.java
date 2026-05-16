package com.projects.expense.algorithm;

import com.projects.expense.dto.SettlementTransaction;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * Graph-based Debt Simplification Algorithm
 *
 * Problem: Given N people with various debts, find the minimum number of
 * transactions to settle all balances.
 *
 * Approach:
 * 1. Compute net balance per person across all expenses
 *    - Positive balance = person is owed money (creditor)
 *    - Negative balance = person owes money (debtor)
 *
 * 2. Use two heaps:
 *    - Max-heap of creditors (sorted by most-owed first)
 *    - Min-heap of debtors (sorted by most-owes first)
 *
 * 3. Greedily match: largest creditor settles with largest debtor
 *    - If creditor.balance > debtor.balance: debtor fully paid off, creditor still owed
 *    - If creditor.balance < debtor.balance: creditor fully paid, debtor still owes remainder
 *    - If equal: both fully settled in one transaction
 *
 * This minimizes total transactions from O(n²) naive pairs to O(n).
 */
@Component
public class DebtSimplifier {

    public List<SettlementTransaction> simplify(Map<String, BigDecimal> balances) {
        List<SettlementTransaction> transactions = new ArrayList<>();

        // Max-heap: creditor with highest positive balance first
        PriorityQueue<Map.Entry<String, BigDecimal>> creditors = new PriorityQueue<>(
                (a, b) -> b.getValue().compareTo(a.getValue())
        );

        // Min-heap: debtor with most negative balance first
        PriorityQueue<Map.Entry<String, BigDecimal>> debtors = new PriorityQueue<>(
                Comparator.comparing(Map.Entry::getValue)
        );

        for (Map.Entry<String, BigDecimal> entry : balances.entrySet()) {
            BigDecimal balance = entry.getValue().setScale(2, RoundingMode.HALF_UP);
            if (balance.compareTo(BigDecimal.ZERO) > 0) {
                creditors.offer(Map.entry(entry.getKey(), balance));
            } else if (balance.compareTo(BigDecimal.ZERO) < 0) {
                debtors.offer(Map.entry(entry.getKey(), balance));
            }
            // zero balance = already settled, skip
        }

        while (!creditors.isEmpty() && !debtors.isEmpty()) {
            Map.Entry<String, BigDecimal> creditor = creditors.poll();
            Map.Entry<String, BigDecimal> debtor = debtors.poll();

            // Settlement amount = min(what creditor is owed, what debtor owes)
            BigDecimal settlement = creditor.getValue()
                    .min(debtor.getValue().negate())
                    .setScale(2, RoundingMode.HALF_UP);

            transactions.add(SettlementTransaction.builder()
                    .fromUser(debtor.getKey())
                    .toUser(creditor.getKey())
                    .amount(settlement)
                    .build());

            BigDecimal remainingCredit = creditor.getValue().subtract(settlement);
            BigDecimal remainingDebt = debtor.getValue().add(settlement);

            // Re-add to heap if not fully settled
            if (remainingCredit.compareTo(BigDecimal.ZERO) > 0) {
                creditors.offer(Map.entry(creditor.getKey(), remainingCredit));
            }
            if (remainingDebt.compareTo(BigDecimal.ZERO) < 0) {
                debtors.offer(Map.entry(debtor.getKey(), remainingDebt));
            }
        }

        return transactions;
    }
}
