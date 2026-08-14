package com.taxease.repository;

import com.taxease.entity.Role;
import com.taxease.entity.User;
import com.taxease.entity.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRoleRepository extends JpaRepository<UserRole, Long> {

    List<UserRole> findByUser(User user);

    Optional<UserRole> findByUserAndRole(User user, Role role);

    void deleteByUser(User user);
}
