package com.uat.module.stats;

import com.uat.common.Result;
import com.uat.module.stats.dto.GlobalStatsVO;
import com.uat.module.stats.dto.ProjectStatsVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;

    @GetMapping("/projects/{projectId}")
    public Result<ProjectStatsVO> getProjectStats(@PathVariable Long projectId) {
        return Result.ok(statsService.getProjectStats(projectId));
    }

    @GetMapping("/global")
    public Result<GlobalStatsVO> getGlobalStats() {
        return Result.ok(statsService.getGlobalStats());
    }
}
