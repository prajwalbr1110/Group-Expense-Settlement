package com.projects.expense.repository;

import com.projects.expense.entity.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    /**
     * Fetches all expenses for a group along with splits and their users.
     * Single query to avoid N+1 problem.
     */
    @Query("SELECT DISTINCT e FROM Expense e " +
           "LEFT JOIN FETCH e.splits s " +
           "LEFT JOIN FETCH s.user " +
           "LEFT JOIN FETCH e.paidBy " +
           "WHERE e.group.id = :groupId")
    List<Expense> findByGroupIdWithSplits(@Param("groupId") Long groupId);
}
