package cn.yanzhou.api.controller;

import cn.yanzhou.api.security.SessionAccountResolver;
import cn.yanzhou.application.command.*;
import cn.yanzhou.application.dto.*;
import cn.yanzhou.application.service.*;
import cn.yanzhou.domain.model.*;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/files")
public class AttachmentController {
  private final AttachmentService attachments;
  private final SessionAccountResolver sessions;

  public AttachmentController(AttachmentService attachments, SessionAccountResolver sessions) {
    this.attachments = attachments;
    this.sessions = sessions;
  }

  @PostMapping
  public Map<String, String> upload(HttpSession session, @RequestParam MultipartFile file)
      throws IOException {
    return Map.of(
        "file",
        attachments.upload(sessions.require(session), file.getOriginalFilename(), file.getBytes()));
  }

  @GetMapping("/{id}/{rid}")
  public ResponseEntity<byte[]> download(
      HttpSession session, @PathVariable String id, @PathVariable long rid) {
    Attachment file = attachments.download(sessions.require(session), id, rid);
    return ResponseEntity.ok()
        .contentType(MediaType.APPLICATION_OCTET_STREAM)
        .header(
            "Content-Disposition",
            ContentDisposition.attachment()
                .filename(file.filename(), StandardCharsets.UTF_8)
                .build()
                .toString())
        .body(file.bytes());
  }
}
