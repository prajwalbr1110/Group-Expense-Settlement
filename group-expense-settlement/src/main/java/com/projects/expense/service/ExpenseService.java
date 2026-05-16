package com.projects.expense.service;

import com.projects.expense.dto.AddExpenseRequest;
import com.projects.expense.dto.ExpenseResponse;
import com.projects.expense.entity.*;
import com.projects.expense.exception.ResourceNotFoundException;
import com.projects.expense.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final ExpenseGroupRepository groupRepository;
    private final UserRepository userRepository;
    private final ExpenseSplitRepository splitRepository;
    private final StringRedisTemplate stringRedisTemplate;

    /**
     * Adds a new expense and invalidates the settlement cache for the group.
     *
     * Why lazy invalidation instead of eager update:
     * Recalculating settlements on every expense addition would cause write amplification —
     * especially in groups with many concurrent expense additions.
     * Instead, we just invalidate cache here and let SettlementService recompute on next read.
     */
    @Transactional
    public ExpenseResponse addExpense(AddExpenseRequest request) {
        ExpenseGroup group = groupRepository.findByIdWithMembers(request.getGroupId())
                .orElseThrow(() -> new ResourceNotFoundException("Group not found: " + request.getGroupId()));

        User paidBy = userRepository.findById(request.getPaidByUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + request.getPaidByUserId()));

        // Determine who to split among
        Set<User> splitAmong;
        if (request.getSplitAmongUserIds() == null || request.getSplitAmongUserIds().isEmpty()) {
            splitAmong = group.getMembers();
        } else {
            splitAmong = request.getSplitAmongUserIds().stream()
                    .map(id -> userRepository.findById(id)
                            .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id)))
                    .collect(Collectors.toSet());
        }

        if (splitAmong.isEmpty()) {
            throw new IllegalArgumentException("Cannot split expense — group has no members.");
        }

        Expense expense = Expense.builder()
                .description(request.getDescription())
                .amount(request.getAmount())
                .paidBy(paidBy)
                .group(group)
                .createdAt(LocalDateTime.now())
                .build();
        expense = expenseRepository.save(expense);

        // Equal split among participants
        BigDecimal shareAmount = request.getAmount()
                .divide(BigDecimal.valueOf(splitAmong.size()), 2, RoundingMode.HALF_UP);

        List<ExpenseSplit> splits = new ArrayList<>();
        for (User user : splitAmong) {
            splits.add(ExpenseSplit.builder()
                    .expense(expense)
                    .user(user)
                    .shareAmount(shareAmount)
                    .build());
        }
        splitRepository.saveAll(splits);

        // Invalidate settlement cache — next GET /settlements will recompute
        String cacheKey = "settlement:group:" + request.getGroupId();
        stringRedisTemplate.delete(cacheKey);
        log.info("Settlement cache invalidated for group {} after new expense added", request.getGroupId());

        return buildExpenseResponse(expense, splits);
    }

    @Transactional(readOnly = true)
    public List<ExpenseResponse> getGroupExpenses(Long groupId) {
        List<Expense> expenses = expenseRepository.findByGroupIdWithSplits(groupId);
        return expenses.stream()
                .map(e -> buildExpenseResponse(e, e.getSplits()))
                .collect(Collectors.toList());
    }

    private ExpenseResponse buildExpenseResponse(Expense expense, List<ExpenseSplit> splits) {
        List<ExpenseResponse.SplitDetail> splitDetails = splits.stream()
                .map(s -> ExpenseResponse.SplitDetail.builder()
                        .username(s.getUser().getUsername())
                        .shareAmount(s.getShareAmount())
                        .build())
                .collect(Collectors.toList());

        return ExpenseResponse.builder()
                .id(expense.getId())
                .description(expense.getDescription())
                .amount(expense.getAmount())
                .paidBy(expense.getPaidBy().getUsername())
                .createdAt(expense.getCreatedAt())
                .splits(splitDetails)
                .build();
    }
}
