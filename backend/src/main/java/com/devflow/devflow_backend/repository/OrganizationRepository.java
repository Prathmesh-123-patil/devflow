package com.devflow.devflow_backend.repository;

import com.devflow.devflow_backend.entity.Organization;
import com.devflow.devflow_backend.entity.User;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OrganizationRepository
        extends JpaRepository<Organization, Long> {

    List<Organization> findByCreatedBy(User createdBy);

    @Query("""
            SELECT DISTINCT o
            FROM Organization o
            LEFT JOIN OrganizationMember m ON m.organization = o
            WHERE o.createdBy = :user OR m.user = :user
            """)
    List<Organization> findAllAccessibleByUser(@Param("user") User user);
}
