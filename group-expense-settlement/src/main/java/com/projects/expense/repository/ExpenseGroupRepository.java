package com.projects.expense.repository;

import com.projects.expense.entity.ExpenseGroup;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ExpenseGroupRepository extends JpaRepository<ExpenseGroup, Long> {

    @Query("SELECT eg FROM ExpenseGroup eg LEFT JOIN FETCH eg.members WHERE eg.id = :id")
    Optional<ExpenseGroup> findByIdWithMembers(@Param("id") Long id);
}
