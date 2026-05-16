package com.projects.expense.dto;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SettlementResponse {
    private Long groupId;
    private String groupName;
    private List<SettlementTransaction> transactions;
    private String source; // "CACHE" or "COMPUTED"
    private String message;
}
