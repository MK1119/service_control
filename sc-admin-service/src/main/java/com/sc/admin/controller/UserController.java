package com.sc.admin.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sc.admin.entity.SysUser;
import com.sc.admin.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping
    public ResponseEntity<Map<String, Object>> page(
            @RequestParam Long tenantId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword) {
        IPage<SysUser> result = userService.pageQuery(tenantId, page, size, keyword);
        return ResponseEntity.ok(Map.of(
                "code", 200,
                "data", result.getRecords(),
                "total", result.getTotal()
        ));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getById(@PathVariable Long id) {
        SysUser user = userService.getById(id);
        if (user == null) {
            return ResponseEntity.ok(Map.of("code", 404, "message", "User not found"));
        }
        return ResponseEntity.ok(Map.of("code", 200, "data", user));
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@RequestBody SysUser user) {
        SysUser created = userService.createUser(user);
        return ResponseEntity.ok(Map.of("code", 200, "data", created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> update(@PathVariable Long id, @RequestBody SysUser user) {
        user.setId(id);
        SysUser updated = userService.updateUser(user);
        return ResponseEntity.ok(Map.of("code", 200, "data", updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> delete(@PathVariable Long id) {
        boolean success = userService.deleteUser(id);
        return ResponseEntity.ok(Map.of("code", success ? 200 : 500, "message", success ? "Deleted" : "Delete failed"));
    }

    @PostMapping("/{userId}/roles")
    public ResponseEntity<Map<String, Object>> assignRoles(
            @PathVariable Long userId,
            @RequestBody List<Long> roleIds) {
        userService.assignRoles(userId, roleIds);
        return ResponseEntity.ok(Map.of("code", 200, "message", "Roles assigned"));
    }

    @GetMapping("/{userId}/roles")
    public ResponseEntity<Map<String, Object>> getUserRoles(@PathVariable Long userId) {
        List<Long> roleIds = userService.getUserRoleIds(userId);
        return ResponseEntity.ok(Map.of("code", 200, "data", roleIds));
    }
}
