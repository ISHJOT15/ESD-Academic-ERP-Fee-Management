package edu.iiitb.academicerp.repository;

import edu.iiitb.academicerp.entity.StudentPayment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface StudentPaymentRepository extends JpaRepository<StudentPayment, Long> {

    @Query("""
            SELECT p FROM StudentPayment p
            JOIN FETCH p.bill b
            WHERE p.student.studentId = :studentId
            ORDER BY p.paymentDate DESC, p.id DESC
            """)
    List<StudentPayment> findByStudentIdWithBill(@Param("studentId") Long studentId);

    boolean existsByBill_Id(Long billId);

    boolean existsByStudent_StudentIdAndBill_Id(Long studentId, Long billId);

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0)
            FROM StudentPayment p
            WHERE p.student.studentId = :studentId AND p.bill.id = :billId
            """)
    BigDecimal sumPaidByStudentAndBill(@Param("studentId") Long studentId, @Param("billId") Long billId);

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0)
            FROM StudentPayment p
            WHERE p.bill.id = :billId
            """)
    BigDecimal sumPaidByBill(@Param("billId") Long billId);

    @Query("""
            SELECT p.student.studentId, p.bill.id, COALESCE(SUM(p.amount), 0)
            FROM StudentPayment p
            GROUP BY p.student.studentId, p.bill.id
            """)
    List<Object[]> sumPaidGroupedByStudentAndBill();
}
