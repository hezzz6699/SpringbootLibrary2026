package com.hejingbo.library.service;

import com.hejingbo.library.common.PageResult;
import com.hejingbo.library.dto.OperationLogView;
import com.hejingbo.library.entity.OperationLog;
import com.hejingbo.library.repository.OperationLogRepository;
import com.hejingbo.library.repository.OperationLogSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OperationLogService {

    private final OperationLogRepository operationLogRepository;

    @Transactional(readOnly = true)
    public PageResult<OperationLogView> search(String keyword, Boolean success, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        Page<OperationLog> result = operationLogRepository.findAll(
                OperationLogSpecifications.filter(keyword, success),
                PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createTime"))
        );
        return PageResult.of(result.map(OperationLogView::from));
    }
}
