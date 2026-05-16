package com.projects.expense.service;

import com.projects.expense.dto.CreateGroupRequest;
import com.projects.expense.entity.ExpenseGroup;
import com.projects.expense.entity.User;
import com.projects.expense.exception.ResourceNotFoundException;
import com.projects.expense.repository.ExpenseGroupRepository;
import com.projects.expense.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class GroupService {

    private final ExpenseGroupRepository groupRepository;
    private final UserRepository userRepository;

    @Transactional
    public ExpenseGroup createGroup(CreateGroupRequest request) {
        Set<User> members = new HashSet<>();
        if (request.getMemberIds() != null) {
            for (Long memberId : request.getMemberIds()) {
                User user = userRepository.findById(memberId)
                        .orElseThrow(() -> new ResourceNotFoundException("User not found: " + memberId));
                members.add(user);
            }
        }

        ExpenseGroup group = ExpenseGroup.builder()
                .name(request.getName())
                .description(request.getDescription())
                .members(members)
                .build();

        return groupRepository.save(group);
    }

    @Transactional
    public ExpenseGroup addMember(Long groupId, Long userId) {
        ExpenseGroup group = groupRepository.findByIdWithMembers(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group not found: " + groupId));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        group.getMembers().add(user);
        return groupRepository.save(group);
    }

    @Transactional(readOnly = true)
    public ExpenseGroup getGroup(Long groupId) {
        return groupRepository.findByIdWithMembers(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group not found: " + groupId));
    }
}
