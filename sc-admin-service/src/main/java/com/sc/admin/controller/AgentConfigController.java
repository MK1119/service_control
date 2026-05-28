package com.sc.admin.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sc.admin.entity.AgentConfig;
import com.sc.admin.service.AgentConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/agent-config")
@RequiredArgsConstructor
public class AgentConfigController {

    private final AgentConfigService agentConfigService;

    @GetMapping
    public ResponseEntity<Map<String, Object>> page(
            @RequestParam Long tenantId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String name) {
        IPage<AgentConfig> result = agentConfigService.pageQuery(tenantId, page, size, name);
        return ResponseEntity.ok(Map.of(
                "code", 200,
                "data", result.getRecords(),
                "total", result.getTotal()
        ));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getById(@PathVariable Long id) {
        AgentConfig config = agentConfigService.getById(id);
        if (config == null) {
            return ResponseEntity.ok(Map.of("code", 404, "message", "Agent config not found"));
        }
        return ResponseEntity.ok(Map.of("code", 200, "data", config));
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@RequestBody AgentConfig config) {
        AgentConfig created = agentConfigService.createConfig(config);
        return ResponseEntity.ok(Map.of("code", 200, "data", created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> update(@PathVariable Long id, @RequestBody AgentConfig config) {
        config.setId(id);
        AgentConfig updated = agentConfigService.updateConfig(config);
        return ResponseEntity.ok(Map.of("code", 200, "data", updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> delete(@PathVariable Long id) {
        boolean success = agentConfigService.deleteConfig(id);
        return ResponseEntity.ok(Map.of("code", success ? 200 : 500, "message", success ? "Deleted" : "Delete failed"));
    }
}
