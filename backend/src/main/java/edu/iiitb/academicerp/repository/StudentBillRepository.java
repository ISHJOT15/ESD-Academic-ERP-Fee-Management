package edu.iiitb.academicerp.repository;

import edu.iiitb.academicerp.entity.StudentBill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StudentBillRepository extends JpaRepository<StudentBill, Long> {

    @Query("""
            SELECT sb FROM StudentBill sb
            JOIN FETCH sb.student s
            JOIN FETCH s.domain d
            JOIN FETCH sb.bill b
            ORDER BY sb.id DESC
            """)
    List<StudentBill> findAllWithDetails();

    @Query("""
            SELECT sb FROM StudentBill sb
            JOIN FETCH sb.student s
            JOIN FETCH s.domain d
            JOIN FETCH sb.bill b
            WHERE sb.id = :id
            """)
    Optional<StudentBill> findByIdWithDetails(@Param("id") Long id);

    @Query("""
            SELECT sb FROM StudentBill sb
            JOIN FETCH sb.student s
            JOIN FETCH s.domain d
            JOIN FETCH sb.bill b
            WHERE s.studentId = :studentId
            ORDER BY b.deadline ASC, sb.id DESC
            """)
    List<StudentBill> findByStudentIdWithDetails(@Param("studentId") Long studentId);

    @Query("""
            SELECT sb FROM StudentBill sb
            JOIN FETCH sb.student s
            JOIN FETCH s.domain d
            JOIN FETCH sb.bill b
            WHERE b.id = :billId
            ORDER BY s.rollNumber ASC
            """)
    List<StudentBill> findByBillIdWithDetails(@Param("billId") Long billId);

    long countByBill_Id(Long billId);

    boolean existsByStudent_StudentIdAndBill_Id(Long studentId, Long billId);

    void deleteByBill_Id(Long billId);
}
