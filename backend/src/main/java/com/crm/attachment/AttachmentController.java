package com.crm.attachment;
import com.crm.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.*;
import java.nio.charset.StandardCharsets;
@RestController @RequiredArgsConstructor @RequestMapping("/api/attachments")
public class AttachmentController {
 private final AttachmentService service;
 @GetMapping public ApiResponse<?> list(@RequestParam String type,@RequestParam Long targetId){return ApiResponse.ok(service.list(type,targetId));}
 @PostMapping(consumes=MediaType.MULTIPART_FORM_DATA_VALUE) public ApiResponse<?> upload(@RequestParam String type,@RequestParam Long targetId,@RequestParam MultipartFile file,@RequestParam(required=false) String remark,@RequestParam String requestKey){return ApiResponse.ok(service.upload(type,targetId,file,remark,requestKey));}
 @GetMapping("/{id}/events") public ApiResponse<?> events(@PathVariable Long id){return ApiResponse.ok(service.events(id));}
 @GetMapping("/{id}/content") public ResponseEntity<byte[]> content(@PathVariable Long id,@RequestParam(defaultValue="false") boolean preview){var file=service.content(id,preview);return ResponseEntity.ok().contentType(MediaType.parseMediaType(file.media())).contentLength(file.bytes().length).cacheControl(CacheControl.noStore()).header("X-Content-Type-Options","nosniff").header("Content-Disposition",ContentDisposition.attachment().filename(file.name(),StandardCharsets.UTF_8).build().toString()).body(file.bytes());}
 @PostMapping("/{id}/remove") public ApiResponse<?> remove(@PathVariable Long id,@RequestBody AttachmentService.Note r){service.change(id,r.reason(),false);return ApiResponse.ok(null);}
 @PostMapping("/{id}/restore") public ApiResponse<?> restore(@PathVariable Long id,@RequestBody AttachmentService.Note r){service.change(id,r.reason(),true);return ApiResponse.ok(null);}
}
