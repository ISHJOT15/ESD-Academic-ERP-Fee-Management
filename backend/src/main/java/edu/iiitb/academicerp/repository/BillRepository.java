package edu.iiitb.academicerp.repository;

import edu.iiitb.academicerp.entity.Bill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BillRepository extends JpaRepository<Bill, Long> {

    List<Bill> findAllByOrderByBillDateDescIdDesc();
}
