package com.sbibank.enterprise.repository;

import com.sbibank.enterprise.model.Employee;
import com.sbibank.enterprise.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    Optional<Employee> findByUser(User user);
    Optional<Employee> findByEmployeeCode(String employeeCode);
    Optional<Employee> findByUserUsername(String username);
}
