package com.booknest.service;

import com.booknest.dto.CreateLoanRequest;
import com.booknest.dto.MemberLoanReportRow;
import com.booknest.dto.RenewLoanResponse;
import com.booknest.exception.ApiException;
import com.booknest.model.Book;
import com.booknest.model.Loan;
import com.booknest.model.LoanStatus;
import com.booknest.model.LoanRenewal;
import com.booknest.model.Member;
import com.booknest.repository.BookRepository;
import com.booknest.repository.LoanRepository;
import com.booknest.repository.LoanRenewalRepository;
import com.booknest.repository.MemberRepository;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LoanService {
  public static final int LOAN_DAYS = 14;
  public static final int MAX_ACTIVE_LOANS = 3;
  private static final List<LoanStatus> ACTIVE_STATUSES = List.of(LoanStatus.RESERVED, LoanStatus.BORROWED);

  private final LoanRepository loanRepository;
  private final BookRepository bookRepository;
  private final MemberRepository memberRepository;
  private final LoanRenewalRepository renewalRepository;
  private final String configuredToday;

  public LoanService(
      LoanRepository loanRepository,
      BookRepository bookRepository,
      MemberRepository memberRepository,
      LoanRenewalRepository renewalRepository,
      @Value("${booknest.today:2026-12-22}") String configuredToday) {
    this.loanRepository = loanRepository;
    this.bookRepository = bookRepository;
    this.memberRepository = memberRepository;
    this.renewalRepository = renewalRepository;
    this.configuredToday = configuredToday;
  }

  public LocalDate getToday() {
    return LocalDate.parse(configuredToday);
  }

  public LocalDate parseStrictDate(String rawDate, String fieldName) {
    if (rawDate == null || !rawDate.matches("^\\d{4}-\\d{2}-\\d{2}$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must be a valid YYYY-MM-DD date");
    }
    try {
      return LocalDate.parse(rawDate);
    } catch (DateTimeParseException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " is not a valid calendar date");
    }
  }

  public List<Book> listBooks() {
    return bookRepository.findAllByOrderByIdAsc();
  }

  public List<Member> listMembers() {
    return memberRepository.findAllByOrderByIdAsc();
  }

  public List<Loan> listLoans(String statusFilter, String keywordFilter, String memberFilter) {
    LoanStatus status = null;
    if (statusFilter != null && !statusFilter.isEmpty()) {
      try {
        status = LoanStatus.valueOf(statusFilter);
      } catch (IllegalArgumentException ex) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status filter");
      }
    }

    Long memberId = memberFilter == null ? null : positiveId(memberFilter, "memberId");
    if (memberId != null && !memberRepository.existsById(memberId)) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Member not found");
    }
    LoanStatus targetStatus = status;
    String keyword = keywordFilter == null ? "" : keywordFilter.strip().toLowerCase(Locale.ROOT);
    return loanRepository.findAllByOrderByIdAsc().stream()
        .filter(loan -> targetStatus == null || loan.getStatus() == targetStatus)
        .filter(loan -> memberId == null || memberId.equals(loan.getMember().getId()))
        .filter(loan -> loan.getBook().getTitle().toLowerCase(Locale.ROOT).contains(keyword))
        .toList();
  }

  public static long positiveId(String value, String fieldName) {
    if (value.matches("[0-9]+")) {
      try {
        long id = Long.parseLong(value);
        if (id > 0) return id;
      } catch (NumberFormatException ignored) {
        // Outside the database ID range.
      }
    }
    throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must be a positive integer");
  }

  @Transactional(isolation = Isolation.READ_COMMITTED)
  public Loan pickUp(long id) {
    Loan loan = lockMemberAndLoadLoan(id);
    requireStatus(loan, LoanStatus.RESERVED);
    LocalDate today = getToday();
    LocalDate appointment = loan.getBorrowDate();
    if (today.isBefore(appointment) || today.isAfter(appointment.plusDays(2))) {
      throw new ApiException(HttpStatus.CONFLICT, "Pickup is outside the 3-day hold period");
    }
    loan.setStatus(LoanStatus.BORROWED);
    return loan;
  }

  private Loan lockMemberAndLoadLoan(long id) {
    long memberId = loanRepository.findMemberId(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Loan not found"));
    lockMember(memberId);
    return findLoan(id);
  }

  private Loan findLoan(long id) {
    return loanRepository.findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Loan not found"));
  }

  private Member lockMember(long id) {
    return memberRepository.findByIdForUpdate(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Member not found"));
  }

  private void requireStatus(Loan loan, LoanStatus required) {
    if (loan.getStatus() != required) {
      throw new ApiException(HttpStatus.CONFLICT, "Loan must be " + required);
    }
  }

  @Transactional(isolation = Isolation.READ_COMMITTED)
  public Loan createLoan(CreateLoanRequest request) {
    if (request == null || request.getMemberId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "memberId is required");
    }
    if (request.getBookId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "bookId is required");
    }
    LocalDate borrowDate = parseStrictDate(request.getBorrowDate(), "borrowDate");
    if (borrowDate.isBefore(getToday())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "borrowDate cannot be in the past");
    }
    Member member = lockMember(request.getMemberId());
    Book book = bookRepository.findById(request.getBookId())
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Book not found"));
    if (loanRepository.countByMemberIdAndStatusIn(member.getId(), ACTIVE_STATUSES) >= MAX_ACTIVE_LOANS) {
      throw new ApiException(HttpStatus.CONFLICT, "A member holds at most 3 loans (RESERVED or BORROWED)");
    }

    Loan loan = new Loan();
    loan.setBook(book);
    loan.setMember(member);
    loan.setBorrowDate(borrowDate);
    loan.setDueDate(borrowDate.plusDays(LOAN_DAYS));
    loan.setStatus(LoanStatus.RESERVED);
    return loanRepository.save(loan);
  }

  @Transactional(isolation = Isolation.READ_COMMITTED)
  public RenewLoanResponse renew(long id, int extraDays) {
    Loan loan = lockMemberAndLoadLoan(id);
    requireStatus(loan, LoanStatus.BORROWED);
    LocalDate today = getToday();
    LocalDate oldDueDate = loan.getDueDate();
    long lateDays = lateDays(oldDueDate, today);
    if (lateDays > 5) {
      throw new ApiException(HttpStatus.CONFLICT, "Loan is more than 5 days overdue");
    }
    if (loan.getRenewalCount() >= 2) {
      throw new ApiException(HttpStatus.CONFLICT, "Loan has already been renewed twice");
    }
    long renewedDays = renewalDaysForMember(loan);
    if (renewedDays + extraDays > 10) {
      throw new ApiException(HttpStatus.CONFLICT, "Member renewal limit is 10 days across borrowed loans");
    }

    int fine = lateFine(loan.getBook(), lateDays);
    LocalDate newDueDate = (lateDays > 0 ? today : oldDueDate).plusDays(extraDays);
    loan.setDueDate(newDueDate);
    loan.setRenewalCount(loan.getRenewalCount() + 1);
    loan.setRenewedDays(loan.getRenewedDays() + extraDays);
    loan.setRenewalFine(loan.getRenewalFine() + fine);
    renewalRepository.save(new LoanRenewal(loan, oldDueDate, newDueDate, extraDays, fine, today));
    return new RenewLoanResponse(loan, fine, renewalRepository.findByLoanIdOrderByIdAsc(id));
  }

  public List<LoanRenewal> getRenewals(long id) {
    if (!loanRepository.existsById(id)) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Loan not found");
    }
    return renewalRepository.findByLoanIdOrderByIdAsc(id);
  }

  private long renewalDaysForMember(Loan loan) {
    return loanRepository.sumRenewedDays(loan.getMember().getId(), LoanStatus.BORROWED);
  }

  private static long lateDays(LocalDate dueDate, LocalDate today) {
    return Math.max(0, ChronoUnit.DAYS.between(dueDate, today));
  }

  private static int lateFine(Book book, long lateDays) {
    long dailyUnits = Math.min(3, lateDays) + 2 * Math.max(0, lateDays - 3);
    return (int) Math.min(dailyUnits * book.getDailyFine(), book.getPrice());
  }

  @Transactional(isolation = Isolation.READ_COMMITTED)
  public Loan returnLoan(long id, boolean minorDamage) {
    Loan loan = lockMemberAndLoadLoan(id);
    requireStatus(loan, LoanStatus.BORROWED);
    LocalDate today = getToday();
    long days = lateDays(loan.getDueDate(), today);
    Member member = loan.getMember();
    int pointsBefore = member.getPoints();
    int pointsAfter = pointsBefore;
    if (days >= 4) {
      pointsAfter = Math.max(0, pointsBefore - 10);
    } else if (days == 0 && !minorDamage) {
      pointsAfter = Math.addExact(pointsBefore, 10);
    }
    member.setPoints(pointsAfter);
    loan.setLateFine(lateFine(loan.getBook(), days));
    loan.setDamageFee(minorDamage ? loan.getBook().getPrice() / 10 : 0);
    loan.setPointsChange(pointsAfter - pointsBefore);
    loan.setReturnCondition(minorDamage ? "MINOR_DAMAGE" : "GOOD");
    loan.setReturnedDate(today);
    loan.setStatus(LoanStatus.RETURNED);
    return loan;
  }

  public List<MemberLoanReportRow> report(String rawFrom, String rawTo) {
    LocalDate from = parseStrictDate(rawFrom, "from");
    LocalDate to = parseStrictDate(rawTo, "to");
    if (from.isAfter(to)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "from must be on or before to");
    }
    return loanRepository.report(LoanStatus.RETURNED, from, to);
  }
}
