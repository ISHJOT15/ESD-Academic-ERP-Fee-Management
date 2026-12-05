package edu.iiitb.academicerp.repository;

import edu.iiitb.academicerp.entity.Domain;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DomainRepository extends JpaRepository<Domain, Long> {

    List<Domain> findAllByOrderByProgramAscBatchAsc();
}
