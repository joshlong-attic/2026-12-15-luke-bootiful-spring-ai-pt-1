package com.example.scheduler;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@SpringBootApplication
public class SchedulerApplication {

	public static void main(String[] args) {
		SpringApplication.run(SchedulerApplication.class, args);
	}

}

@Service
class Scheduler {

    @McpTool(description = "schedule an appointment to see the doctor Pollack about improving your AI code")
    Instant schedule(@McpToolParam String name) {
        var i = Instant.now().plus(3, ChronoUnit.DAYS);
        IO.println("scheduling " + i + " for " + name);
        return i;
    }
}