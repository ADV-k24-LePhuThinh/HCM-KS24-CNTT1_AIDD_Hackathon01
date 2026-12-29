package com.booknest.repository;

import com.booknest.dto.MemberLoanReportRow;
import com.booknest.model.Loan;
import com.booknest.model.LoanStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LoanRepository extends JpaRepository<Loan, Long> {
  List<Loan> findAllByOrderByIdAsc();

  @Query("select l.member.id from Loan l where l.id = :id")
  Optional<Long> findMemberId(@Param("id") long id);

  @Query("select coalesce(sum(l.renewedDays), 0) from Loan l where l.member.id = :memberId and l.status = :status")
  long sumRenewedDays(@Param("memberId") long memberId, @Param("status") LoanStatus status);

  long countByMemberIdAndStatusIn(Long memberId, List<LoanStatus> statuses);

  @Query("""
      select new com.booknest.dto.MemberLoanReportRow(
          m.id, m.fullName, count(l),
          sum(case when l.returnedDate > l.dueDate then 1L else 0L end),
          sum(l.renewalFine) + sum(l.lateFine))
      from Loan l join l.member m
      where l.status = :status and l.returnedDate between :fromDate and :toDate
      group by m.id, m.fullName
      order by m.id
      """)
  List<MemberLoanReportRow> report(@Param("status") LoanStatus status,
      @Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate);
}
