package com.projects.expense.dto;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AddExpenseRequest {
    private String description;
    private BigDecimal amount;
    private Long paidByUserId;
    private Long groupId;

    /**
     * Optional. If null or empty, the expense is split equally among all group members.
     */
    private List<Long> splitAmongUserIds;
}
