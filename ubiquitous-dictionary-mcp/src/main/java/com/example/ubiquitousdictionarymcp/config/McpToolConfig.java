package com.example.ubiquitousdictionarymcp.config;

import com.example.ubiquitousdictionarymcp.tool.UbiquitousDictionaryTool;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class McpToolConfig {

	@Bean
	ToolCallbackProvider ubiquitousDictionaryToolCallbacks(UbiquitousDictionaryTool tool) {
		return MethodToolCallbackProvider.builder()
			.toolObjects(tool)
			.build();
	}
}
