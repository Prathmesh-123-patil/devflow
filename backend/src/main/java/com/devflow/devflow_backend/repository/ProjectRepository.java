
package com.devflow.devflow_backend.repository;

import com.devflow.devflow_backend.entity.Organization;
import com.devflow.devflow_backend.entity.Project;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProjectRepository
        extends JpaRepository<Project, Long> {

    List<Project> findByOrganization(Organization organization);

    List<Project> findByOrganizationId(Long organizationId);

    boolean existsByNameAndOrganization(
            String name, Organization organization);
}
