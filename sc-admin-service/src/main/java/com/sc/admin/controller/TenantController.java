package com.sc.admin.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sc.admin.entity.Tenant;
import com.sc.admin.service.TenantService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/tenant")
@RequiredArgsConstructor
public class TenantController {

    private final TenantService tenantService;

    @GetMapping
    public ResponseEntity<Map<String, Object>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String name) {
        IPage<Tenant> result = tenantService.pageQuery(page, size, name);
        return ResponseEntity.ok(Map.of(
                "code", 200,
                "data", result.getRecords(),
                "total", result.getTotal()
        ));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getById(@PathVariable Long id) {
        Tenant tenant = tenantService.getById(id);
        if (tenant == null) {
            return ResponseEntity.ok(Map.of("code", 404, "message", "Tenant not found"));
        }
        return ResponseEntity.ok(Map.of("code", 200, "data", tenant));
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@RequestBody Tenant tenant) {
        Tenant created = tenantService.createTenant(tenant);
        return ResponseEntity.ok(Map.of("code", 200, "data", created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> update(@PathVariable Long id, @RequestBody Tenant tenant) {
        tenant.setId(id);
        Tenant updated = tenantService.updateTenant(tenant);
        return ResponseEntity.ok(Map.of("code", 200, "data", updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> delete(@PathVariable Long id) {
        boolean success = tenantService.deleteTenant(id);
        return ResponseEntity.ok(Map.of("code", success ? 200 : 500, "message", success ? "Deleted" : "Delete failed"));
    }
}
