package com.hejingbo.library.controller;

import com.hejingbo.library.aop.LogOperation;
import com.hejingbo.library.common.ApiResponse;
import com.hejingbo.library.common.PageResult;
import com.hejingbo.library.dto.AttachmentView;
import com.hejingbo.library.dto.BookRequest;
import com.hejingbo.library.dto.BookView;
import com.hejingbo.library.service.BookService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/books")
@RequiredArgsConstructor
public class BookController {

    private final BookService bookService;

    @GetMapping
    public ApiResponse<PageResult<BookView>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Boolean available,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(bookService.search(keyword, type, status, available, page, size));
    }

    @GetMapping("/types")
    public ApiResponse<List<String>> types() {
        return ApiResponse.ok(bookService.types());
    }

    @GetMapping("/{id}")
    public ApiResponse<BookView> detail(@PathVariable String id) {
        return ApiResponse.ok(bookService.detail(id));
    }

    @PostMapping
    @LogOperation("新增图书")
    public ApiResponse<BookView> create(@Valid @RequestBody BookRequest request) {
        return ApiResponse.ok("图书已新增", bookService.create(request));
    }

    @PutMapping("/{id}")
    @LogOperation("编辑图书")
    public ApiResponse<BookView> update(@PathVariable String id, @Valid @RequestBody BookRequest request) {
        return ApiResponse.ok("图书已更新", bookService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @LogOperation("删除图书")
    public ApiResponse<Void> delete(@PathVariable String id) {
        bookService.delete(id);
        return ApiResponse.ok();
    }

    @GetMapping("/{id}/attachments")
    public ApiResponse<List<AttachmentView>> attachments(@PathVariable String id) {
        return ApiResponse.ok(bookService.attachments(id));
    }

    @PostMapping("/{id}/cover")
    @LogOperation("上传图书封面")
    public ApiResponse<BookView> uploadCover(@PathVariable String id, @RequestParam("file") MultipartFile file) {
        return ApiResponse.ok("封面已上传", bookService.uploadCover(id, file));
    }

    @PostMapping("/{id}/attachments")
    @LogOperation("上传图书相关图片")
    public ApiResponse<List<AttachmentView>> uploadAttachments(
            @PathVariable String id, @RequestParam("files") List<MultipartFile> files) {
        return ApiResponse.ok("图片已上传", bookService.uploadAttachments(id, files));
    }

    @DeleteMapping("/{id}/attachments/{attachmentId}")
    @LogOperation("删除图书图片")
    public ApiResponse<Void> deleteAttachment(@PathVariable String id, @PathVariable String attachmentId) {
        bookService.deleteAttachment(id, attachmentId);
        return ApiResponse.ok();
    }
}
