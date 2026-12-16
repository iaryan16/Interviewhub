package com.interviewhub.dto.admin;

import java.util.List;

public record UserDirectoryResponse(List<UserSummary> users, int page, int size,
                                    long totalElements, int totalPages) {}
