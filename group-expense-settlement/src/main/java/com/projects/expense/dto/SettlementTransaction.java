package com.projects.expense.dto;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SettlementTransaction {
    private String fromUser;  // person who owes
    private String toUser;    // person who is owed
    private BigDecimal amount;
}
