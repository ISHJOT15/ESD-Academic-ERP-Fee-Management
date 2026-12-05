package edu.iiitb.academicerp.repository;

import edu.iiitb.academicerp.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    @Query("SELECT e FROM Employee e JOIN FETCH e.department WHERE LOWER(e.email) = LOWER(:email)")
    Optional<Employee> findByEmailIgnoreCaseWithDepartment(@Param("email") String email);
}
