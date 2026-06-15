package com.yupi.yuaiagent.tools;

import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.ToolCallbacks;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

@Configuration
public class ToolRegistration {

    @Value("${search-api.api-key}")
    private String searchApiKey;
    @Bean
    public ToolCallback[] allTools(List<ToolCallbackProvider> mcpProviders){

        // 准备一个大集合，用来装所有的工具
        List<ToolCallback> finalToolList = new ArrayList<>();

        // 注册工具类
        ToolCallback[] localTools = ToolCallbacks.from(
                new PDFGenerationTool(),
                new ResourceDownloadTool(),
                new WebSearchTool(searchApiKey),
                new TerminalOperationTool(),
                new FileOperationTool(),
                new WebScrapingTool(),
                new TimeTool(),
                new TerminateTool(),
                new AskHuman()
        );

        finalToolList.addAll(Arrays.asList(localTools));

        // 2. 遍历提取容器中所有的 Provider 工具 (自动包含 MCP 远端工具)
        if (mcpProviders != null && !mcpProviders.isEmpty()) {
            for (ToolCallbackProvider provider : mcpProviders) {
                // 核心提取动作：调用 getToolCallbacks() 把内部的工具拿出来
                ToolCallback[] extractedTools = (ToolCallback[]) provider.getToolCallbacks();
                finalToolList.addAll(Arrays.asList(extractedTools));
            }
        }
        // 3. 将本地工具与外部工具完美合并
        return finalToolList.toArray(new ToolCallback[0]);

    }
}
