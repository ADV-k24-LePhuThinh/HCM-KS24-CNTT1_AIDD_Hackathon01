package com.booknest.dto;

import com.booknest.model.Loan;
import com.booknest.model.LoanRenewal;
import java.util.List;

public record RenewLoanResponse(Loan loan, int fine, List<LoanRenewal> history) {}
