package com.projects.expense.controller;

import com.projects.expense.dto.AddExpenseRequest;
import com.projects.expense.dto.ExpenseResponse;
import com.projects.expense.dto.SettlementResponse;
import com.projects.expense.service.ExpenseService;
import com.projects.expense.service.SettlementService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/expenses")
@RequiredArgsConstructor
public class ExpenseController {

    private final ExpenseService expenseService;
    private final SettlementService settlementService;

    @PostMapping
    public ResponseEntity<ExpenseResponse> addExpense(@RequestBody AddExpenseRequest request) {
        return ResponseEntity.ok(expenseService.addExpense(request));
    }

    @GetMapping("/group/{groupId}")
    public ResponseEntity<List<ExpenseResponse>> getGroupExpenses(@PathVariable Long groupId) {
        return ResponseEntity.ok(expenseService.getGroupExpenses(groupId));
    }

    @GetMapping("/group/{groupId}/settlements")
    public ResponseEntity<SettlementResponse> getSettlements(@PathVariable Long groupId) {
        return ResponseEntity.ok(settlementService.getSettlements(groupId));
    }
}
