package com.xiaoyi.controller;

import com.xiaoyi.dto.ApiResponse;
import com.xiaoyi.entity.Note;
import com.xiaoyi.service.NoteService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notes")
@RequiredArgsConstructor
public class NoteController {

    private final NoteService noteService;

    private Long getUserId(HttpServletRequest request) {
        return (Long) request.getAttribute("userId");
    }

    @GetMapping
    public ApiResponse<List<Note>> list(HttpServletRequest request) {
        return ApiResponse.success(noteService.listNotes(getUserId(request)));
    }

    @PostMapping
    public ApiResponse<Note> create(HttpServletRequest request, @RequestBody Map<String, String> body) {
        Note note = noteService.createNote(getUserId(request),
                body.get("title"), body.get("content"));
        return ApiResponse.success(note);
    }

    @PutMapping("/{id}")
    public ApiResponse<Note> update(HttpServletRequest request,
                                     @PathVariable Long id,
                                     @RequestBody Map<String, String> body) {
        Note note = noteService.updateNote(getUserId(request), id,
                body.get("title"), body.get("content"));
        return ApiResponse.success(note);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(HttpServletRequest request, @PathVariable Long id) {
        noteService.deleteNote(getUserId(request), id);
        return ApiResponse.success(null);
    }
}
