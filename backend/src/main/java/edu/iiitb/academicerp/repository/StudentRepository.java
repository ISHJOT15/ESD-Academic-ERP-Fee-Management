package edu.iiitb.academicerp.repository;

import edu.iiitb.academicerp.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {

    @Query("SELECT s FROM Student s JOIN FETCH s.domain WHERE LOWER(s.email) = LOWER(:email)")
    Optional<Student> findByEmailIgnoreCaseWithDomain(@Param("email") String email);

    @Query("SELECT s FROM Student s JOIN FETCH s.domain ORDER BY s.rollNumber ASC")
    List<Student> findAllWithDomainOrderByRollNumberAsc();

    @Query("SELECT s FROM Student s JOIN FETCH s.domain WHERE s.domain.domainId = :domainId ORDER BY s.rollNumber ASC")
    List<Student> findByDomainIdWithDomain(@Param("domainId") Long domainId);

    @Query("SELECT s FROM Student s JOIN FETCH s.domain WHERE s.studentId = :studentId")
    Optional<Student> findByIdWithDomain(@Param("studentId") Long studentId);

    long countByDomain_DomainId(Long domainId);
}
