package com.projects.expense.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.projects.expense.algorithm.DebtSimplifier;
import com.projects.expense.dto.SettlementResponse;
import com.projects.expense.dto.SettlementTransaction;
import com.projects.expense.entity.Expense;
import com.projects.expense.entity.ExpenseGroup;
import com.projects.expense.entity.ExpenseSplit;
import com.projects.expense.exception.ResourceNotFoundException;
import com.projects.expense.repository.ExpenseGroupRepository;
import com.projects.expense.repository.ExpenseRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class SettlementService {

    private static final String SETTLEMENT_CACHE_PREFIX = "settlement:group:";

    private final ExpenseGroupRepository groupRepository;
    private final ExpenseRepository expenseRepository;
    private final DebtSimplifier debtSimplifier;
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    /**
     * Returns the minimal set of transactions to settle all group debts.
     *
     * Lazy computation strategy:
     * - Settlements are NOT pre-computed on expense creation
     * - Computed only when this endpoint is called (on-demand)
     * - Result is cached in Redis; cache is invalidated only when a new expense is added
     *
     * This avoids re-running the algorithm on every write — especially important
     * when multiple users are concurrently adding expenses to the same group.
     */
    @Transactional(readOnly = true)
    public SettlementResponse getSettlements(Long groupId) {
        ExpenseGroup group = groupRepository.findByIdWithMembers(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group not found: " + groupId));

        String cacheKey = SETTLEMENT_CACHE_PREFIX + groupId;

        // Check Redis first
        String cachedJson = stringRedisTemplate.opsForValue().get(cacheKey);
        if (cachedJson != null) {
            try {
                List<SettlementTransaction> cachedTransactions = objectMapper.readValue(
                        cachedJson, new TypeReference<List<SettlementTransaction>>() {}
                );
                log.info("Settlement CACHE HIT for group {}", groupId);
                return SettlementResponse.builder()
                        .groupId(groupId)
                        .groupName(group.getName())
                        .transactions(cachedTransactions)
                        .source("CACHE")
                        .message("Served from cache")
                        .build();
            } catch (Exception e) {
                log.warn("Failed to deserialize cached settlements for group {}. Recomputing.", groupId);
                stringRedisTemplate.delete(cacheKey);
            }
        }

        log.info("Settlement CACHE MISS for group {} — computing now", groupId);

        // Compute from DB
        List<Expense> expenses = expenseRepository.findByGroupIdWithSplits(groupId);
        Map<String, BigDecimal> balances = computeBalances(expenses);
        List<SettlementTransaction> transactions = debtSimplifier.simplify(balances);

        // Store in Redis
        try {
            String json = objectMapper.writeValueAsString(transactions);
            stringRedisTemplate.opsForValue().set(cacheKey, json);
            log.info("Settlement cached for group {}", groupId);
        } catch (Exception e) {
            log.warn("Failed to cache settlements for group {}: {}", groupId, e.getMessage());
        }

        return SettlementResponse.builder()
                .groupId(groupId)
                .groupName(group.getName())
                .transactions(transactions)
                .source("COMPUTED")
                .message(transactions.isEmpty() ? "All settled up!" : "Computed fresh from expenses")
                .build();
    }

    /**
     * Computes net balance for each user across all group expenses.
     *
     * For each expense:
     *   - The payer gains credit equal to everyone else's share
     *   - Each participant loses their share amount
     *
     * Positive balance = user is owed money (creditor)
     * Negative balance = user owes money (debtor)
     */
    private Map<String, BigDecimal> computeBalances(List<Expense> expenses) {
        Map<String, BigDecimal> balances = new HashMap<>();

        for (Expense expense : expenses) {
            String payerName = expense.getPaidBy().getUsername();

            for (ExpenseSplit split : expense.getSplits()) {
                String participantName = split.getUser().getUsername();
                BigDecimal share = split.getShareAmount();

                if (participantName.equals(payerName)) {
                    // Payer's own share creates no debt
                    continue;
                }

                // Payer is owed this share amount by participant
                balances.merge(payerName, share, BigDecimal::add);

                // Participant owes this share to payer
                balances.merge(participantName, share.negate(), BigDecimal::add);
            }
        }

        return balances;
    }
}
