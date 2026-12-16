package com.interviewhub.service;

import com.interviewhub.dto.admin.UserDirectoryQuery;
import com.interviewhub.dto.admin.UserDirectoryResponse;
import com.interviewhub.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AdminUserService {
    private final UserRepository users;

    @Transactional(readOnly = true)
    public UserDirectoryResponse list(UserDirectoryQuery query) {
        var request = PageRequest.of(query.page(), query.size(), Sort.by("id"));
        // JPA accepts only a signed 32-bit offset, even though PageRequest uses a long.
        if (request.getOffset() > Integer.MAX_VALUE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page offset too large");
        }
        var result = query.role() == null
                ? users.findAllProjectedBy(request)
                : users.findByRole(query.role(), request);
        return new UserDirectoryResponse(result.getContent(), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }
}
