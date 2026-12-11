
package com.devflow.devflow_backend.repository;

import com.devflow.devflow_backend.entity.Organization;
import com.devflow.devflow_backend.entity.User;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrganizationRepository
        extends JpaRepository<Organization, Long> {

    List<Organization> findByCreatedBy(User createdBy);
}
