package com.yupi.yuaiagent.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.util.Scanner;

public class AskHuman {
    @Tool(description = "Use this tool to ask human for help.")
    public String askHuman(@ToolParam(description = "The question you want to ask human.", required = true)
                               String inquire){

        // 当大模型决定调用此工具时，会执行这里的逻辑
        System.out.println("\n[AI 需要您的介入 / AI asks for help]");
        System.out.println("AI 的问题 (inquire): " + inquire);
        System.out.print("请输入您的回答: ");

        Scanner scanner = new Scanner(System.in);

        String humanResponse = scanner.nextLine();
        System.out.println("[已将您的回答返回给 AI]");
        return humanResponse;

    }

}
