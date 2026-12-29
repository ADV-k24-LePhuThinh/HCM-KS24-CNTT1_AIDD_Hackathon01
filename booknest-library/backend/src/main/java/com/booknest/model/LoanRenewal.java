package com.booknest.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "loan_renewals", indexes = @Index(name = "idx_loan_renewals_loan", columnList = "loan_id,id"))
public class LoanRenewal {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "loan_id", nullable = false)
  private Loan loan;

  @Column(nullable = false)
  private LocalDate oldDueDate;

  @Column(nullable = false)
  private LocalDate newDueDate;

  @Column(nullable = false)
  private int extraDays;

  @Column(nullable = false)
  private int fine;

  @Column(nullable = false)
  private LocalDate renewedOn;

  protected LoanRenewal() {}

  public LoanRenewal(Loan loan, LocalDate oldDueDate, LocalDate newDueDate,
      int extraDays, int fine, LocalDate renewedOn) {
    this.loan = loan;
    this.oldDueDate = oldDueDate;
    this.newDueDate = newDueDate;
    this.extraDays = extraDays;
    this.fine = fine;
    this.renewedOn = renewedOn;
  }

  public Long getId() { return id; }
  public LocalDate getOldDueDate() { return oldDueDate; }
  public LocalDate getNewDueDate() { return newDueDate; }
  public int getExtraDays() { return extraDays; }
  public int getFine() { return fine; }
  public LocalDate getRenewedOn() { return renewedOn; }
}
