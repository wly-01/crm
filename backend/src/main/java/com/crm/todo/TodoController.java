package com.crm.todo;
import com.crm.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
@RestController @RequiredArgsConstructor @RequestMapping("/api/todos")
public class TodoController {
 private final TodoService service;
 @GetMapping public ApiResponse<?> list(){return ApiResponse.ok(service.list());}
}
