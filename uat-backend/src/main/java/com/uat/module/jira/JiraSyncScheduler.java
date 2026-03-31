package com.uat.module.jira;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class JiraSyncScheduler {

    @Scheduled(fixedDelay = 300000)
    public void syncFromJira() {
        log.debug("jira scheduled sync tick");
    }
}
