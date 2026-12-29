package com.booknest.dto;

public record MemberLoanReportRow(
    long memberId, String memberName, long returnedCount, long lateCount, long totalFine) {}
