package com.xiaoyi.service;

import com.xiaoyi.entity.Note;
import com.xiaoyi.repository.NoteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NoteService {

    private final NoteRepository noteRepository;

    public List<Note> listNotes(Long userId) {
        return noteRepository.findByUserIdOrderByUpdatedAtDesc(userId);
    }

    public Note createNote(Long userId, String title, String content) {
        Note note = Note.builder()
                .userId(userId)
                .title(title != null ? title : "未命名笔记")
                .content(content)
                .build();
        return noteRepository.save(note);
    }

    public Note updateNote(Long userId, Long noteId, String title, String content) {
        Note note = noteRepository.findById(noteId)
                .orElseThrow(() -> new RuntimeException("笔记不存在"));
        if (!note.getUserId().equals(userId)) {
            throw new RuntimeException("无权操作此笔记");
        }
        if (title != null) note.setTitle(title);
        if (content != null) note.setContent(content);
        return noteRepository.save(note);
    }

    @Transactional
    public void deleteNote(Long userId, Long noteId) {
        Note note = noteRepository.findById(noteId)
                .orElseThrow(() -> new RuntimeException("笔记不存在"));
        if (!note.getUserId().equals(userId)) {
            throw new RuntimeException("无权操作此笔记");
        }
        noteRepository.delete(note);
    }
}
