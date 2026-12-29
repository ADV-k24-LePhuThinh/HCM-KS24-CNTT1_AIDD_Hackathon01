package com.booknest.controller;

import com.booknest.dto.CreateLoanRequest;
import com.booknest.dto.MemberLoanReportRow;
import com.booknest.dto.RenewLoanResponse;
import com.booknest.exception.ApiException;
import com.booknest.model.Loan;
import com.booknest.model.LoanRenewal;
import com.booknest.service.LoanService;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/loans")
public class LoanController {
  private final LoanService loanService;

  public LoanController(LoanService loanService) {
    this.loanService = loanService;
  }

  @GetMapping
  public Map<String, List<Loan>> listLoans(
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String keyword,
      @RequestParam(required = false) String memberId) {
    return Map.of("loans", loanService.listLoans(status, keyword, memberId));
  }

  @PostMapping
  public ResponseEntity<Map<String, Loan>> createLoan(@RequestBody CreateLoanRequest request) {
    Loan created = loanService.createLoan(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("loan", created));
  }

  @PostMapping("/{id}/pickup")
  public Map<String, Loan> pickUp(@PathVariable String id) {
    return Map.of("loan", loanService.pickUp(LoanService.positiveId(id, "id")));
  }

  @PostMapping("/{id}/renew")
  public RenewLoanResponse renew(@PathVariable String id, @RequestBody(required = false) JsonNode body) {
    JsonNode days = body == null ? null : body.get("extraDays");
    if (days == null || !days.isIntegralNumber() || !days.canConvertToInt()
        || days.intValue() < 1 || days.intValue() > 7) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "extraDays must be a JSON integer from 1 to 7");
    }
    return loanService.renew(LoanService.positiveId(id, "id"), days.intValue());
  }

  @GetMapping("/{id}/renewals")
  public Map<String, List<LoanRenewal>> renewals(@PathVariable String id) {
    return Map.of("history", loanService.getRenewals(LoanService.positiveId(id, "id")));
  }

  @PostMapping("/{id}/return")
  public Map<String, Loan> returnLoan(@PathVariable String id, @RequestBody(required = false) JsonNode body) {
    if (body != null && !body.isObject()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Return payload must be a JSON object");
    }
    JsonNode condition = body == null ? null : body.get("condition");
    String value = condition == null ? "GOOD" : condition.textValue();
    if (!"GOOD".equals(value) && !"MINOR_DAMAGE".equals(value)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "condition must be GOOD or MINOR_DAMAGE");
    }
    return Map.of("loan", loanService.returnLoan(LoanService.positiveId(id, "id"), "MINOR_DAMAGE".equals(value)));
  }

  @GetMapping("/report")
  public Map<String, List<MemberLoanReportRow>> report(
      @RequestParam(required = false) String from, @RequestParam(required = false) String to) {
    return Map.of("rows", loanService.report(from, to));
  }
}
